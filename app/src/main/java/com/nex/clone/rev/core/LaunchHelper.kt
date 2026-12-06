package com.nex.clone.rev.core

import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import com.nex.clone.rev.R

/** Menjalankan aplikasi klon di kontainer (dengan kunci aplikasi bila aktif). */
object LaunchHelper {

    /** [id] = CloneEntry.id (nama paket untuk klon pertama, "paket#N" untuk klon berikutnya). */
    fun launch(a: FragmentActivity, id: String, onDone: () -> Unit = {}) {
        val entry = CloneStore.get(id)
        if (entry == null) {
            Toast.makeText(a, R.string.launch_failed, Toast.LENGTH_LONG).show()
            onDone()
            return
        }
        if (entry.locked) {
            if (!Auth.available(a)) {
                Toast.makeText(a, R.string.auth_unavailable, Toast.LENGTH_LONG).show()
                onDone()
                return
            }
            Auth.prompt(a, a.getString(R.string.auth_title), onOk = { doLaunch(a, entry, onDone) }, onFail = onDone)
        } else {
            doLaunch(a, entry, onDone)
        }
    }

    private fun doLaunch(a: FragmentActivity, entry: CloneEntry, onDone: () -> Unit) {
        when {
            !Engine.enabled -> Toast.makeText(a, R.string.engine_off_toast, Toast.LENGTH_LONG).show()
            !Engine.launch(entry.pkg, entry.userId) -> Toast.makeText(a, R.string.launch_failed, Toast.LENGTH_LONG).show()
        }
        onDone()
    }
}
