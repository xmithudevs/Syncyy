package com.xmithu16.syncyy.player

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Records one sing-along take and plays it back. */
class TakeRecorder(private val context: Context) {

    val file: File get() = File(context.filesDir, "takes/last_take.m4a")
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    fun start(): Boolean = runCatching {
        stopPlayback()
        file.parentFile?.mkdirs()
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        recorder = r
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioSamplingRate(44_100)
        r.setAudioEncodingBitRate(128_000)
        r.setOutputFile(file.absolutePath)
        r.prepare()
        r.start()
    }.onFailure { recorder?.release(); recorder = null }.isSuccess

    fun stop(): Boolean {
        val r = recorder ?: return false
        recorder = null
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        if (!ok) file.delete()
        return ok
    }

    fun play(onDone: () -> Unit): Boolean = runCatching {
        stopPlayback()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener { onDone() }
            prepare()
            start()
        }
    }.isSuccess

    fun stopPlayback() {
        player?.release()
        player = null
    }

    fun release() {
        stop()
        stopPlayback()
    }
}
