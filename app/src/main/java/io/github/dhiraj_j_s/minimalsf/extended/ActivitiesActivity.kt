package io.github.dhiraj_j_s.minimalsf.extended

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Process
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

/**
 * Every activity (screen) of one app, public ones first; tapping one opens it, holding one adds it to
 * MinimalSF's all apps under a name of your choice. Android lets any app open
 * a public activity. Private ones are passed to Shizuku or root mode, and in practice need root.
 */
class ActivitiesActivity : Activity() {

    private class Item(val label: String, val name: String, val component: String, val open: Boolean)

    private lateinit var pkg: String
    private lateinit var count: TextView
    private var all: List<Item>? = null
    private var shown: List<Item> = emptyList()
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pkg = intent.getStringExtra("package") ?: ""
        if (!Actions.validPackage(pkg)) { finish(); return }

        count = text(12f, MainActivity.GREY).apply { setPadding(dp(20), dp(4), dp(20), dp(12)) }
        val search = EditText(this).apply {
            hint = "search activities"; setHintTextColor(MainActivity.GREY); setTextColor(Color.WHITE)
            textSize = 14f; typeface = MainActivity.MONO; isSingleLine = true; background = null
            setPadding(dp(20), dp(14), dp(20), dp(14))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable) { query = s.toString().trim(); filter() }
                override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
            })
        }
        val list = ListView(this).apply {
            divider = ColorDrawable(MainActivity.DIVIDER); dividerHeight = dp(1)
            isFastScrollEnabled = true
            adapter = this@ActivitiesActivity.adapter
            setOnItemClickListener { _, _, i, _ -> open(shown[i]) }
            setOnItemLongClickListener { _, _, i, _ -> addToLauncher(shown[i]); true }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            fitsSystemWindows = true // keeps clear of the status bar, navigation bar and keyboard
            isFocusableInTouchMode = true // so the keyboard doesn't open by itself
            addView(text(20f, Color.WHITE).apply { text = intent.getStringExtra("label") ?: pkg; setPadding(dp(20), dp(20), dp(20), 0) })
            addView(count)
            addView(line()); addView(search); addView(line())
            addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        })

        filter()
        // Reading hundreds of names takes a moment in big apps
        thread {
            val items = load()
            runOnUiThread { all = items; filter() }
        }
    }

    private fun load(): List<Item> {
        val found = try { packageManager.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES).activities } catch (_: Exception) { null }
        return found.orEmpty().map { a ->
            Item(a.loadLabel(packageManager).toString().ifBlank { a.name.substringAfterLast('.') }, a.name.removePrefix(pkg), "$pkg/${a.name}", canOpen(a))
        }.sortedWith(compareBy({ !it.open }, { it.label.lowercase() }, { it.name }))
    }

    private fun canOpen(a: ActivityInfo) = a.exported &&
        (a.permission == null || checkSelfPermission(a.permission) == PackageManager.PERMISSION_GRANTED)

    private fun filter() {
        val items = all
        shown = items.orEmpty().filter { it.label.contains(query, true) || it.component.contains(query, true) }
        count.text = when {
            items == null -> "loading…"
            items.isEmpty() -> "no activities found"
            else -> "${shown.size} activities · hold one to add it to all apps"
        }
        adapter.notifyDataSetChanged()
    }

    private fun open(item: Item) {
        if (item.open) {
            val intent = Intent().setClassName(pkg, item.component.substringAfter('/')).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { startActivity(intent) } catch (_: Exception) { toast("couldn't open it") }
            return
        }
        val backend = Shell.backend(this) ?: return toast("private - needs root")
        val argv = Actions.argv(Actions.OPEN_ACTIVITY, pkg, item.component, Process.myUid() / 100_000) ?: return toast("couldn't open it")
        backend.run(argv) { code, out ->
            // `am start` reports problems in its output but can still exit with 0
            if (code != 0 || out.contains("Error") || out.contains("Exception"))
                toast(if (Shell.canClearCache(this)) "couldn't open it" else "private - needs root")
        }
    }

    /** MinimalSF asks for the name and keeps it. */
    private fun addToLauncher(item: Item) {
        try {
            startActivity(Intent().setClassName(MainActivity.LAUNCHER, "com.minimal.launcher.AddActivityActivity")
                .putExtra("component", item.component).putExtra("label", item.label))
        } catch (_: Exception) { toast("update MinimalSF to add activities") }
    }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(i: Int) = shown[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View {
            val row = old as? LinearLayout ?: LinearLayout(parent.context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20), dp(12), dp(20), dp(12))
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(text(14f, MainActivity.TEXT)); addView(text(11f, MainActivity.GREY))
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(text(11f, MainActivity.GREY).apply { text = "private"; setPadding(dp(12), 0, 0, 0) })
            }
            val item = shown[i]
            val names = row.getChildAt(0) as LinearLayout
            (names.getChildAt(0) as TextView).apply { text = item.label; setTextColor(if (item.open) Color.WHITE else MainActivity.GREY) }
            (names.getChildAt(1) as TextView).text = item.name
            row.getChildAt(1).visibility = if (item.open) View.GONE else View.VISIBLE
            return row
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
    private fun text(sp: Float, color: Int) = TextView(this).apply { textSize = sp; setTextColor(color); typeface = MainActivity.MONO }
    private fun line() = View(this).apply {
        setBackgroundColor(MainActivity.DIVIDER)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
    }
}
