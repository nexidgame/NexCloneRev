package com.nex.clone.rev.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Satu klon. Aplikasi yang sama boleh dikloning berkali-kali: tiap klon memakai [userId] virtual
 * sendiri di engine (data terpisah). Klon lama tanpa userId dianggap userId 0 dan [id]-nya tetap = pkg.
 */
data class CloneEntry(
    val pkg: String,
    val userId: Int = 0,
    var name: String? = null,
    var iconFile: String? = null,
    var locked: Boolean = false,
    var priv: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
) {
    /** Kunci unik klon (dipakai pintasan, penyimpanan, dan penghapusan). */
    val id: String get() = if (userId == 0) pkg else "$pkg#$userId"

    fun toJson(): JSONObject = JSONObject()
        .put("pkg", pkg).put("userId", userId).put("name", name ?: JSONObject.NULL).put("iconFile", iconFile ?: JSONObject.NULL)
        .put("locked", locked).put("priv", priv).put("addedAt", addedAt)

    companion object {
        fun fromJson(o: JSONObject) = CloneEntry(
            pkg = o.getString("pkg"),
            userId = o.optInt("userId", 0),
            name = if (o.isNull("name")) null else o.optString("name"),
            iconFile = if (o.isNull("iconFile")) null else o.optString("iconFile"),
            locked = o.optBoolean("locked"),
            priv = o.optBoolean("priv"),
            addedAt = o.optLong("addedAt", System.currentTimeMillis()),
        )
    }
}

/** Penyimpanan daftar klon + riwayat penambahan (SharedPreferences, JSON). */
object CloneStore {
    private lateinit var sp: SharedPreferences

    fun init(ctx: Context) {
        if (!::sp.isInitialized) {
            sp = ctx.applicationContext.getSharedPreferences("nex_clone_store", Context.MODE_PRIVATE)
        }
    }

    @Synchronized
    fun all(): List<CloneEntry> {
        val raw = sp.getString("clones", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { CloneEntry.fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    fun get(id: String): CloneEntry? = all().firstOrNull { it.id == id }

    /** Semua klon dari satu aplikasi. */
    fun forPackage(pkg: String): List<CloneEntry> = all().filter { it.pkg == pkg }

    /** userId virtual terkecil yang belum dipakai klon lain dari aplikasi yang sama (tanpa batas jumlah). */
    fun nextUserId(pkg: String): Int {
        val used = forPackage(pkg).map { it.userId }.toSet()
        var i = 0
        while (i in used) i++
        return i
    }

    @Synchronized
    private fun write(list: List<CloneEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit { putString("clones", arr.toString()) }
    }

    fun upsert(e: CloneEntry) {
        val list = all().toMutableList()
        val i = list.indexOfFirst { it.id == e.id }
        if (i >= 0) list[i] = e else list.add(e)
        write(list)
    }

    fun remove(id: String) {
        write(all().filter { it.id != id })
    }

    // ---- riwayat "Sejarah Tambahkan Rekor" ----
    fun history(): List<String> {
        val raw = sp.getString("history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun addHistory(pkg: String) {
        val list = history().toMutableList()
        list.remove(pkg)
        list.add(0, pkg)
        val arr = JSONArray()
        list.take(12).forEach { arr.put(it) }
        sp.edit { putString("history", arr.toString()) }
    }

    fun clearHistory() {
        sp.edit { remove("history") }
    }
}
