package com.nex.clone.rev

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toBitmap
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nex.clone.rev.core.CloneItem
import com.nex.clone.rev.core.CloneItems
import com.nex.clone.rev.core.CloneStore
import com.nex.clone.rev.core.Engine
import com.nex.clone.rev.core.IconUtils
import com.nex.clone.rev.core.LaunchHelper
import com.nex.clone.rev.core.Shortcuts
import com.nex.clone.rev.core.Support
import com.nex.clone.rev.databinding.ActivityMainBinding
import com.nex.clone.rev.ui.Busy
import com.nex.clone.rev.ui.applySystemBarsPadding
import com.nex.clone.rev.ui.dp

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    private val adapter = CloneGridAdapter(
        onClick = { launchClone(it) },
        onLong = { item, anchor -> showMenu(item, anchor) },
    )

    private var all: List<CloneItem> = emptyList()
    private var query = ""
    private var searching = false

    private val reload = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.content.applySystemBarsPadding()

        b.list.layoutManager = GridLayoutManager(this, 4)
        b.list.adapter = adapter

        b.btnSearch.setOnClickListener { setSearching(true) }
        b.btnSearchBack.setOnClickListener { setSearching(false) }
        b.btnSearchClear.setOnClickListener { b.etSearch.setText("") }
        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty()
                render()
            }
        })

        b.btnMenu.setOnClickListener { startActivity(Intent(this, UserCenterActivity::class.java)) }
        b.fab.setOnClickListener {
            if (Engine.enabled) reload.launch(Intent(this, PickAppActivity::class.java)) else showEngineHowTo()
        }
        b.btnSetup.setOnClickListener { showEngineHowTo() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (searching) {
                    setSearching(false)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    // ------------------------------------------------------------------ daftar

    private fun refresh() {
        Thread {
            val items = CloneItems.load(this, false)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                all = items
                render()
            }
        }.start()
    }

    private fun render() {
        val list = if (query.isBlank()) all else all.filter { it.label.contains(query, ignoreCase = true) }
        adapter.submit(list)
        b.cardSetup.visibility = if (!Engine.enabled) View.VISIBLE else View.GONE
        b.empty.visibility = if (Engine.enabled && all.isEmpty()) View.VISIBLE else View.GONE
        b.list.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        b.dotMenu.visibility = if (!Engine.enabled) View.VISIBLE else View.GONE
    }

    private fun setSearching(on: Boolean) {
        searching = on
        b.barNormal.visibility = if (on) View.GONE else View.VISIBLE
        b.barSearch.visibility = if (on) View.VISIBLE else View.GONE
        b.tvSection.visibility = if (on) View.VISIBLE else View.GONE
        val imm = getSystemService(InputMethodManager::class.java)
        if (on) {
            b.etSearch.requestFocus()
            imm.showSoftInput(b.etSearch, InputMethodManager.SHOW_IMPLICIT)
        } else {
            b.etSearch.setText("")
            imm.hideSoftInputFromWindow(b.etSearch.windowToken, 0)
        }
    }

    private fun launchClone(item: CloneItem) {
        LaunchHelper.launch(this, item.entry.id)
    }

    private fun showEngineHowTo() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.engine_howto_title)
            .setMessage(R.string.engine_howto)
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    // ------------------------------------------------------------------ menu tahan

    private fun showMenu(item: CloneItem, anchor: View) {
        val v = layoutInflater.inflate(R.layout.popup_clone_menu, null)
        val pw = PopupWindow(v, dp(236), ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
            elevation = dp(12).toFloat()
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        val pkg = item.entry.pkg
        v.findViewById<View>(R.id.menuBug).setOnClickListener {
            pw.dismiss()
            Support.sendBugReport(this, pkg)
        }
        v.findViewById<View>(R.id.menuShortcut).setOnClickListener {
            pw.dismiss()
            pinShortcut(item)
        }
        v.findViewById<View>(R.id.menuEdit).setOnClickListener {
            pw.dismiss()
            reload.launch(
                Intent(this, EditCloneActivity::class.java)
                    .putExtra(EditCloneActivity.EXTRA_PKG, pkg)
                    .putExtra(EditCloneActivity.EXTRA_ID, item.entry.id)
                    .putExtra(EditCloneActivity.EXTRA_EDIT, true)
            )
        }
        v.findViewById<View>(R.id.menuRepair).setOnClickListener {
            pw.dismiss()
            repair(item.entry)
        }
        v.findViewById<View>(R.id.menuDelete).setOnClickListener {
            pw.dismiss()
            confirmDelete(item)
        }
        pw.showAsDropDown(anchor, dp(8), 0)
    }

    private fun pinShortcut(item: CloneItem) {
        val bmp = item.icon?.toBitmap(192, 192)
        val ok = bmp != null && Shortcuts.pin(this, item.entry.id, item.label, bmp)
        if (!ok) Toast.makeText(this, R.string.shortcut_failed, Toast.LENGTH_LONG).show()
    }

    private fun repair(e: com.nex.clone.rev.core.CloneEntry) {
        val busy = Busy.show(this, R.string.repairing)
        Engine.repair(e.pkg, e.userId) { ok ->
            busy.dismiss()
            Toast.makeText(this, if (ok) R.string.repair_done else R.string.repair_failed, Toast.LENGTH_LONG).show()
            refresh()
        }
    }

    private fun confirmDelete(item: CloneItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(item.label)
            .setMessage(R.string.delete_confirm)
            .setPositiveButton(R.string.menu_delete) { _, _ -> delete(item) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun delete(item: CloneItem) {
        val busy = Busy.show(this, R.string.deleting)
        Engine.uninstall(item.entry.pkg, item.entry.userId) { ok ->
            busy.dismiss()
            if (ok) {
                IconUtils.delete(this, item.entry.iconFile)
                CloneStore.remove(item.entry.id)
                Toast.makeText(this, R.string.delete_done, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_LONG).show()
            }
            refresh()
        }
    }
}
