package com.nex.clone.rev.core

import android.os.Handler
import android.os.Looper
import com.nex.clone.rev.engine.EngineBridge

/** Fasad engine untuk UI: operasi berat berjalan di thread latar, hasil dikirim ke main thread. */
object Engine {
    val enabled: Boolean get() = EngineBridge.ENABLED
    val name: String get() = EngineBridge.NAME

    private val main = Handler(Looper.getMainLooper())

    private fun bg(work: () -> Unit) {
        Thread(work).start()
    }

    // Semua operasi memakai (pkg, userId): satu aplikasi bisa punya banyak klon dengan userId berbeda.

    fun isInstalled(pkg: String, userId: Int): Boolean =
        enabled && runCatching { EngineBridge.isInstalled(pkg, userId) }.getOrDefault(false)

    fun install(pkg: String, userId: Int, cb: (Boolean) -> Unit) {
        bg {
            val ok = enabled && runCatching { EngineBridge.install(pkg, userId) }.getOrDefault(false)
            main.post { cb(ok) }
        }
    }

    fun uninstall(pkg: String, userId: Int, cb: (Boolean) -> Unit) {
        bg {
            val ok = enabled && runCatching { EngineBridge.uninstall(pkg, userId) }.getOrDefault(false)
            main.post { cb(ok) }
        }
    }

    /** "Perbaiki satu kunci": hentikan proses, lalu pasang ulang bila klon hilang dari kontainer. */
    fun repair(pkg: String, userId: Int, cb: (Boolean) -> Unit) {
        bg {
            runCatching { EngineBridge.stop(pkg, userId) }
            val ok = enabled && (isInstalled(pkg, userId) ||
                runCatching { EngineBridge.install(pkg, userId) }.getOrDefault(false))
            main.post { cb(ok) }
        }
    }

    fun stop(entries: List<CloneEntry>, cb: (Boolean) -> Unit) {
        bg {
            entries.forEach { e -> runCatching { EngineBridge.stop(e.pkg, e.userId) } }
            main.post { cb(enabled) }
        }
    }

    /** Harus dipanggil dari main thread. */
    fun launch(pkg: String, userId: Int): Boolean =
        enabled && runCatching { EngineBridge.launch(pkg, userId) }.getOrDefault(false)
}
