package com.nex.clone.rev.core

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

/** Item tampilan klon (nama + ikon yang sudah diputuskan). */
data class CloneItem(val entry: CloneEntry, val label: String, val icon: Drawable?, val missing: Boolean)

object CloneItems {

    /** Boleh dipanggil dari thread latar. [wantPrivate] memilih daftar utama atau Ruang Privasi. */
    fun load(ctx: Context, wantPrivate: Boolean): List<CloneItem> {
        val pm = ctx.packageManager
        return CloneStore.all().filter { it.priv == wantPrivate }.map { e ->
            val custom = IconUtils.loadCustom(ctx, e.iconFile)?.let { BitmapDrawable(ctx.resources, it) }
            val icon: Drawable? = custom ?: runCatching { pm.getApplicationIcon(e.pkg) }.getOrNull()
            val base = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(e.pkg, 0)).toString() }.getOrNull()
                ?: e.pkg
            // Klon ke-2 dst. diberi nomor agar bisa dibedakan: "WhatsApp 2", "WhatsApp 3", ...
            val label = e.name ?: if (e.userId > 0) "$base ${e.userId + 1}" else base
            // "missing": engine aktif tetapi klon tidak ada di kontainer (perlu Perbaiki satu kunci)
            CloneItem(e, label, icon, Engine.enabled && !Engine.isInstalled(e.pkg, e.userId))
        }
    }
}
