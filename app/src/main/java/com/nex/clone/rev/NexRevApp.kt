package com.nex.clone.rev

import android.app.Application
import android.content.Context
import com.nex.clone.rev.core.CloneStore
import com.nex.clone.rev.engine.EngineBridge

class NexRevApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Engine virtual harus diinisialisasi di setiap proses (utama maupun proses tamu).
        EngineBridge.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        EngineBridge.onCreate(this)
        // Proses tamu (aplikasi yang dikloning) tidak membutuhkan penyimpanan UI.
        if (EngineBridge.isMainProcess()) CloneStore.init(this)
    }
}
