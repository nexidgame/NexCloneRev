package com.nex.clone.rev.engine

import android.app.Application
import android.content.Context
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

/**
 * Varian DENGAN engine virtual — satu-satunya file yang menyentuh API engine.
 *
 * Engine: BlackBox (fork ALEX5402/NewBlackbox, paket top.niunaijun.blackbox), di-build oleh workflow.
 * Terverifikasi dengan dokumentasi: doAttachBaseContext + ClientConfiguration.getHostPackageName,
 * doCreate, installPackageAsUser(String, Int), uninstallPackageAsUser, launchApk, isBlackProcess.
 * Belum terverifikasi: isInstalled(String, Int) dan stopPackage(String, Int). Bila build gagal di file ini,
 * cocokkan kedua fungsi itu dengan BlackBoxCore.java versi yang ter-build.
 * Jika memakai engine lain (VirtualApp, dll.), ganti isinya dengan API engine tersebut.
 *
 * Semua pemanggilan dibungkus agar kegagalan runtime tidak menutup aplikasi, dan hasil operasi
 * dipastikan lewat isInstalled() sehingga tidak bergantung pada tipe nilai kembalian engine.
 */
object EngineBridge {
    const val ENABLED = true
    const val NAME = "BlackBox"

    // Tiap klon = satu "user" virtual BlackBox (userId) dengan data terpisah, sehingga aplikasi yang sama
    // bisa dikloning berkali-kali. userId dikelola oleh CloneStore.

    private val core: BlackBoxCore get() = BlackBoxCore.get()

    /** Dipanggil dari Application.attachBaseContext di SEMUA proses (utama & proses tamu). */
    fun attachBaseContext(base: Context) {
        core.doAttachBaseContext(base, object : ClientConfiguration() {
            override fun getHostPackageName(): String = base.packageName
        })
    }

    /** Dipanggil dari Application.onCreate di SEMUA proses. */
    fun onCreate(app: Application) {
        core.doCreate()
    }

    /** True di proses milik aplikasi (bukan proses :pN tempat aplikasi tamu berjalan). */
    fun isMainProcess(): Boolean = !core.isBlackProcess()

    fun isInstalled(pkg: String, userId: Int): Boolean = core.isInstalled(pkg, userId)

    /** Mengkloning aplikasi yang terpasang di ponsel ke dalam kontainer. */
    fun install(pkg: String, userId: Int): Boolean {
        runCatching { core.installPackageAsUser(pkg, userId) }
        return isInstalled(pkg, userId)
    }

    /** Menghapus klon beserta datanya dari kontainer. */
    fun uninstall(pkg: String, userId: Int): Boolean {
        runCatching { core.uninstallPackageAsUser(pkg, userId) }
        return !isInstalled(pkg, userId)
    }

    /** Menghentikan proses aplikasi klon. */
    fun stop(pkg: String, userId: Int) {
        runCatching { core.stopPackage(pkg, userId) }
    }

    /** Membuka aplikasi klon. */
    fun launch(pkg: String, userId: Int): Boolean = runCatching { core.launchApk(pkg, userId) }.isSuccess
}
