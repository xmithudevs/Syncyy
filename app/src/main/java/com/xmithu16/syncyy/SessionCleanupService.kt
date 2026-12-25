package com.xmithu16.syncyy

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.xmithu16.syncyy.data.persistence.ProjectRepository

class SessionCleanupService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        ProjectRepository(applicationContext).clearCurrentDraftSync()
        stopSelf()
    }
}
