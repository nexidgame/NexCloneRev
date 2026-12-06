package com.nex.clone.rev

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nex.clone.rev.core.CloneStore
import com.nex.clone.rev.core.LaunchHelper

/** Trampolin tanpa tampilan: dipakai pintasan desktop, menghormati kunci aplikasi. */
class LaunchCloneActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // EXTRA_PKG: pintasan versi lama (klon pertama, id = nama paket).
        val id = intent.getStringExtra(EXTRA_ID) ?: intent.getStringExtra(EXTRA_PKG)
        if (id == null || CloneStore.get(id) == null) {
            Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        LaunchHelper.launch(this, id) { finish() }
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_PKG = "pkg"
    }
}
