package com.nex.clone.rev.engine

import android.app.Application
import android.content.Context

/**
 * Varian TANPA engine (default): build selalu berhasil, semua operasi klon nonaktif.
 * Varian dengan engine ada di app/src/engine/kotlin/.../EngineBridge.kt.
 * Kedua varian HARUS memiliki anggota yang sama.
 */
object EngineBridge {
    const val ENABLED = false
    const val NAME = "-"

    fun attachBaseContext(base: Context) {}
    fun onCreate(app: Application) {}
    fun isMainProcess(): Boolean = true

    fun isInstalled(pkg: String, userId: Int): Boolean = false
    fun install(pkg: String, userId: Int): Boolean = false
    fun uninstall(pkg: String, userId: Int): Boolean = false
    fun stop(pkg: String, userId: Int) {}
    fun launch(pkg: String, userId: Int): Boolean = false
}
