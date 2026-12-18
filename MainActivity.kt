package com.example.phoneui

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {

    private class Junk(val name: String) {
        val files = ArrayList<File>()
        var bytes = 0L
        var on = true
    }

    private lateinit var sp: SharedPreferences
    private var panel = "home"
    private var apps: List<ResolveInfo> = emptyList()

    private fun c(s: String): Int = Color.parseColor(s)
    private val accents: List<Int> by lazy { listOf("#0B8F7D", "#5B5BD6", "#D9462E", "#C2185B", "#3D5A80", "#6B7F1E").map { c(it) } }
    private val wps: List<IntArray> by lazy {
        listOf(
            intArrayOf(c("#243B55"), c("#6B5B95")), intArrayOf(c("#16302B"), c("#3E6B4F")),
            intArrayOf(c("#3A1C1C"), c("#B5523B")), intArrayOf(c("#0E171B"), c("#22343C"))
        )
    }

    private fun gi(k: String, d: Int): Int = sp.getInt(k, d)
    private fun gb(k: String, d: Boolean): Boolean = sp.getBoolean(k, d)
    private fun pi(k: String, v: Int) { sp.edit().putInt(k, v).apply() }
    private fun pb(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply() }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private val dark: Boolean get() = gb("dark", true)
    private val bgC: Int get() = c(if (dark) "#0D1519" else "#EDF1F0")
    private val surfC: Int get() = c(if (dark) "#16232A" else "#FFFFFF")
    private val inkC: Int get() = c(if (dark) "#E6EEF0" else "#16242B")
    private val muteC: Int get() = c(if (dark) "#8CA0A8" else "#65777F")
    private val accent: Int get() = accents[gi("accent", 0)]

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        sp = getSharedPreferences("ui", MODE_PRIVATE)
        window.setDecorFitsSystemWindows(false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        build()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (panel != "home") { panel = "home"; build() }
    }

    override fun onBackPressed() {
        if (panel != "home") { panel = "home"; build() }
    }

    private fun loadApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    }

    /* ---------- UI building blocks ---------- */

    private fun txt(s: String, sz: Float = 15f, colr: Int = inkC, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s
            textSize = sz
            setTextColor(colr)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun vbox(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card(vararg v: View): LinearLayout = vbox().apply {
        setPadding(dp(16), dp(6), dp(16), dp(6))
        background = GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(surfC) }
        v.forEach { addView(it) }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
    }

    private fun row(label: String, ctrl: View, w: Int = -2): LinearLayout = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(10), 0, dp(10))
        addView(txt(label), LinearLayout.LayoutParams(0, -2, 1f))
        addView(ctrl, LinearLayout.LayoutParams(w, -2))
    }

    private fun chips(o: List<String>, sel: Int, f: (Int) -> Unit): LinearLayout = LinearLayout(this).apply {
        o.forEachIndexed { i, s ->
            addView(txt(s, 13f, if (i == sel) Color.WHITE else muteC).apply {
                setPadding(dp(12), dp(7), dp(12), dp(7))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(if (i == sel) accent else Color.TRANSPARENT)
                }
                setOnClickListener { f(i) }
            })
        }
    }

    private fun swatches(cs: List<Int>, sel: Int, f: (Int) -> Unit): LinearLayout = LinearLayout(this).apply {
        cs.forEachIndexed { i, k ->
            val dot = View(this@MainActivity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(k)
                    if (i == sel) setStroke(dp(3), inkC)
                }
                setOnClickListener { f(i) }
            }
            addView(dot, LinearLayout.LayoutParams(dp(28), dp(28)).apply { leftMargin = dp(6) })
        }
    }

    private fun slider(label: String, v: Int, lo: Int, hi: Int, f: (Int) -> Unit): LinearLayout =
        row(label, SeekBar(this).apply {
            max = hi - lo
            progress = v - lo
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {}
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { f((s?.progress ?: 0) + lo); build() }
            })
        }, dp(170))

    private fun sw(on: Boolean, f: (Boolean) -> Unit): Switch = Switch(this).apply {
        isChecked = on
        setOnCheckedChangeListener { _, b -> f(b) }
    }

    private fun btn(t: String, primary: Boolean = true, f: () -> Unit): TextView =
        txt(t, 16f, if (primary) Color.WHITE else inkC, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(14))
            background = GradientDrawable().apply { cornerRadius = dp(18).toFloat(); setColor(if (primary) accent else surfC) }
            setOnClickListener { f() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }

    private fun head(t: String): TextView = txt("\u2039 $t", 26f, inkC, true).apply {
        setPadding(0, dp(8), 0, dp(14))
        setOnClickListener { panel = "home"; build() }
    }

    private fun fmt(b: Long): String = if (b >= 1_000_000_000L) "%.1f GB".format(b / 1e9) else "${b / 1_000_000} MB"

    /* ---------- Screens ---------- */

    private fun build() {
        val root = FrameLayout(this)
        root.background = if (gb("perf", false)) ColorDrawable(c("#10191D"))
        else GradientDrawable(GradientDrawable.Orientation.TL_BR, wps[gi("wp", 0)])

        root.addView(homeView(), FrameLayout.LayoutParams(-1, -1))
        if (panel != "home") {
            val body = if (panel == "style") stylePanel() else boostPanel()
            val sv = ScrollView(this).apply {
                setBackgroundColor(bgC)
                clipToPadding = false
                addView(body)
            }
            root.addView(sv, FrameLayout.LayoutParams(-1, -1))
        }
        root.setOnApplyWindowInsetsListener { _, ins ->
            val s = ins.getInsets(WindowInsets.Type.systemBars())
            for (i in 0 until root.childCount) root.getChildAt(i).setPadding(dp(16), s.top + dp(12), dp(16), s.bottom + dp(8))
            ins
        }
        window.insetsController?.setSystemBarsAppearance(
            if (panel != "home" && !dark) WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS else 0,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        )
        setContentView(root)
    }

    private fun homeView(): LinearLayout {
        val home = vbox()
        home.addView(TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "H:mm"
            textSize = 64f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        home.addView(TextClock(this).apply {
            format12Hour = "EEEE, MMMM d"; format24Hour = "EEEE, MMMM d"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(20))
        })
        val grid = GridView(this)
        grid.numColumns = gi("cols", 4)
        grid.verticalSpacing = dp(16)
        grid.setSelector(ColorDrawable(0))
        grid.adapter = object : BaseAdapter() {
            override fun getCount(): Int = apps.size
            override fun getItem(p: Int): Any = apps[p]
            override fun getItemId(p: Int): Long = p.toLong()
            override fun getView(p: Int, v: View?, g: ViewGroup?): View = tile(apps[p])
        }
        grid.setOnItemClickListener { _, _, p, _ -> launch(apps[p]) }
        grid.setOnItemLongClickListener { _, _, p, _ -> appMenu(apps[p]); true }
        home.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bar.addView(pill("Style") { panel = "style"; build() })
        bar.addView(pill("Boost") { panel = "boost"; build() })
        home.addView(bar)
        return home
    }

    private fun pill(t: String, f: () -> Unit): TextView = txt(t, 15f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(26), dp(12), dp(26), dp(12))
        background = GradientDrawable().apply { cornerRadius = dp(24).toFloat(); setColor(Color.argb(80, 255, 255, 255)) }
        setOnClickListener { f() }
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6); rightMargin = dp(6) }
    }

    private fun tile(r: ResolveInfo): View {
        val a = accent
        val shape = gi("shape", 1)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val iv = ImageView(this).apply {
            setImageDrawable(r.loadIcon(packageManager))
            setBackgroundColor(Color.argb(90, Color.red(a), Color.green(a), Color.blue(a)))
            setPadding(dp(6), dp(6), dp(6), dp(6))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) {
                    val w = v.width
                    val h = v.height
                    if (shape == 0) o.setOval(0, 0, w, h)
                    else o.setRoundRect(0, 0, w, h, w * (if (shape == 1) 0.28f else 0.08f))
                }
            }
            clipToOutline = true
        }
        val sz = dp(gi("size", 60))
        box.addView(iv, LinearLayout.LayoutParams(sz, sz))
        if (gb("labels", true)) {
            box.addView(txt(r.loadLabel(packageManager).toString(), gi("text", 12).toFloat(), Color.WHITE).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            })
        }
        return box
    }

    private fun launch(r: ResolveInfo) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(r.activityInfo.packageName, r.activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        if (gb("perf", false)) overridePendingTransition(0, 0)
    }

    private fun appMenu(r: ResolveInfo) {
        val pkg = r.activityInfo.packageName
        AlertDialog.Builder(this).setTitle(r.loadLabel(packageManager))
            .setItems(arrayOf("App info", "Uninstall")) { _, w ->
                if (w == 0) startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                else startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
            }.show()
    }

    private fun stylePanel(): LinearLayout {
        val l = vbox()
        l.addView(head("Style"))
        l.addView(card(
            row("Theme", chips(listOf("Dark", "Light"), if (dark) 0 else 1) { pb("dark", it == 0); build() }),
            row("Accent", swatches(accents, gi("accent", 0)) { pi("accent", it); build() }),
            row("Wallpaper", swatches(wps.map { it[1] }, gi("wp", 0)) { pi("wp", it); build() })
        ))
        l.addView(card(
            row("Icon shape", chips(listOf("Circle", "Soft", "Square"), gi("shape", 1)) { pi("shape", it); build() }),
            row("Grid columns", chips(listOf("3", "4", "5"), gi("cols", 4) - 3) { pi("cols", it + 3); build() }),
            slider("Icon size", gi("size", 60), 46, 76) { pi("size", it) },
            slider("Text size", gi("text", 12), 10, 16) { pi("text", it) },
            row("App names", sw(gb("labels", true)) { pb("labels", it); build() })
        ))
        l.addView(btn("Reset style", false) { sp.edit().clear().apply(); build() })
        return l
    }

    private fun boostPanel(): LinearLayout {
        val l = vbox()
        l.addView(head("Boost"))
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val st = StatFs(Environment.getDataDirectory().path)
        val sTot = st.totalBytes
        val sUsed = sTot - st.availableBytes
        l.addView(card(
            row("Storage used", txt("${fmt(sUsed)} of ${fmt(sTot)}")),
            row("Memory used", txt("${fmt(mi.totalMem - mi.availMem)} of ${fmt(mi.totalMem)}"))
        ))
        l.addView(btn("Clean & optimize files") { startClean() })
        l.addView(btn("Free up memory", false) { freeMemory() })
        l.addView(card(row("Performance mode", sw(gb("perf", false)) { pb("perf", it); if (it) freeMemory(); build() })))
        l.addView(txt("Performance mode turns off launcher animations and effects, and frees background memory when switched on. Android decides which apps it lets a launcher stop.", 12f, muteC))
        return l
    }

    /* ---------- Real memory + file cleaning ---------- */

    private fun freeMemory() {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val before = mi.availMem
        apps.forEach { am.killBackgroundProcesses(it.activityInfo.packageName) }
        Handler(Looper.getMainLooper()).postDelayed({
            val m2 = ActivityManager.MemoryInfo()
            am.getMemoryInfo(m2)
            Toast.makeText(this, "Freed ${fmt(maxOf(0L, m2.availMem - before))} of memory", Toast.LENGTH_LONG).show()
            if (panel == "boost") build()
        }, 900)
    }

    private fun startClean() {
        if (!Environment.isExternalStorageManager()) {
            AlertDialog.Builder(this).setTitle("Allow file access")
                .setMessage("To find junk files, Phone UI needs \u201CAll files access\u201D. Turn it on in the next screen, then come back and tap Clean again.")
                .setPositiveButton("Open settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
                }
                .setNegativeButton("Cancel", null).show()
            return
        }
        Toast.makeText(this, "Scanning\u2026", Toast.LENGTH_SHORT).show()
        Thread {
            val found = scan()
            runOnUiThread { showJunk(found) }
        }.start()
    }

    private fun scan(): List<Junk> {
        val apk = Junk("Leftover installers (.apk)")
        val tmp = Junk("Temp and log files")
        val thumb = Junk("Thumbnail caches")
        fun add(j: Junk, f: File) { j.files.add(f); j.bytes += f.length() }
        fun tree(j: Junk, d: File) {
            d.listFiles()?.forEach { if (it.isDirectory) tree(j, it) else add(j, it) }
        }
        fun walk(d: File, depth: Int) {
            d.listFiles()?.forEach { f ->
                if (f.isDirectory) {
                    if (depth == 0 && f.name == "Android") return@forEach
                    if (f.name == ".thumbnails") tree(thumb, f) else if (depth < 8) walk(f, depth + 1)
                } else {
                    val n = f.name.lowercase()
                    if (n.endsWith(".apk")) add(apk, f)
                    else if (n.endsWith(".tmp") || n.endsWith(".temp") || n.endsWith(".log")) add(tmp, f)
                }
            }
        }
        walk(Environment.getExternalStorageDirectory(), 0)
        return listOf(apk, tmp, thumb).filter { it.bytes > 0 }
    }

    private fun showJunk(js: List<Junk>) {
        if (js.isEmpty()) {
            Toast.makeText(this, "Nothing to clean", Toast.LENGTH_LONG).show()
            return
        }
        val total = js.fold(0L) { a, j -> a + j.bytes }
        AlertDialog.Builder(this).setTitle("Found ${fmt(total)}")
            .setMultiChoiceItems(js.map { "${it.name}  ${fmt(it.bytes)}" }.toTypedArray(), BooleanArray(js.size) { true }) { _, i, on -> js[i].on = on }
            .setPositiveButton("Delete selected") { _, _ -> doDelete(js.filter { it.on }) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun doDelete(js: List<Junk>) {
        Toast.makeText(this, "Deleting\u2026", Toast.LENGTH_SHORT).show()
        Thread {
            var freed = 0L
            js.forEach { j -> j.files.forEach { f -> val n = f.length(); if (f.delete()) freed += n } }
            runOnUiThread {
                AlertDialog.Builder(this).setTitle("Done").setMessage("Freed ${fmt(freed)}").setPositiveButton("OK", null).show()
                if (panel == "boost") build()
            }
        }.start()
    }
}
