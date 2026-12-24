package com.xmithu16.syncyy.domain

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

object WaveformExtractor {

    /**
     * Extracts a normalized amplitude envelope (0.08f..1.0f) of [targetBars] samples
     * from the audio URI using MediaExtractor + MediaCodec.
     * Falls back to a clean procedural envelope if decoding fails or is unsupported.
     */
    suspend fun extract(
        context: Context,
        uri: Uri,
        targetBars: Int = 96
    ): List<Float> = withContext(Dispatchers.IO) {
        runCatching {
            decodeWaveform(context, uri, targetBars)
        }.getOrElse {
            fallbackWaveform(uri.toString(), targetBars)
        }
    }

    private fun decodeWaveform(context: Context, uri: Uri, targetBars: Int): List<Float> {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return fallbackWaveform(uri.toString(), targetBars)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            if (durationUs <= 0L) {
                return fallbackWaveform(uri.toString(), targetBars)
            }

            val codec = MediaCodec.createDecoderByType(mime)
            val buckets = FloatArray(targetBars)
            val bucketCounts = IntArray(targetBars)

            try {
                codec.configure(format, null, null, 0)
                codec.start()

                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                // Sample across the track by seeking to ~targetBars*2 windows for speed
                val stepUs = (durationUs / (targetBars * 2).coerceAtLeast(1)).coerceAtLeast(50_000L)
                var currentSeekUs = 0L
                var iterations = 0
                val maxIterations = targetBars * 6

                while (!outputDone && iterations < maxIterations) {
                    iterations++
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(5_000)
                        if (inIdx >= 0) {
                            val inputBuffer: ByteBuffer = codec.getInputBuffer(inIdx)!!
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime
                                codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                currentSeekUs += stepUs
                                if (currentSeekUs < durationUs) {
                                    extractor.seekTo(currentSeekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                                } else {
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val shortCount = bufferInfo.size / 2
                            var sumSq = 0.0
                            val stride = (shortCount / 64).coerceAtLeast(1)
                            var sampled = 0
                            var i = 0
                            while (i < shortCount) {
                                val pos = bufferInfo.offset + i * 2
                                if (pos + 1 < outBuf.limit()) {
                                    val s = outBuf.getShort(pos).toDouble() / 32768.0
                                    sumSq += s * s
                                    sampled++
                                }
                                i += stride
                            }
                            if (sampled > 0) {
                                val rms = sqrt(sumSq / sampled).toFloat()
                                val bucket = ((bufferInfo.presentationTimeUs.toDouble() / durationUs) * targetBars)
                                    .toInt()
                                    .coerceIn(0, targetBars - 1)
                                buckets[bucket] += rms
                                bucketCounts[bucket]++
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
            }

            val raw = FloatArray(targetBars) { idx ->
                if (bucketCounts[idx] > 0) buckets[idx] / bucketCounts[idx] else 0f
            }
            val peak = raw.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
            if (raw.all { it == 0f }) {
                return fallbackWaveform(uri.toString(), targetBars)
            }
            return raw.map { v ->
                if (v == 0f) 0.14f else (0.12f + 0.88f * min(1f, v / peak))
            }
        } finally {
            runCatching { extractor.release() }
        }
    }

    fun fallbackWaveform(seedKey: String, targetBars: Int = 96): List<Float> {
        var h = seedKey.hashCode().toLong()
        return List(targetBars) { i ->
            h = (h * 6364136223846793005L + 1442695040888963407L)
            val noise = abs(((h ushr 16) % 1000L).toFloat() / 1000f)
            val arch = kotlin.math.sin(i.toDouble() / targetBars * Math.PI).toFloat()
            (0.16f + 0.54f * arch + 0.30f * noise).coerceIn(0.12f, 1.0f)
        }
    }
}
