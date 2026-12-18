package com.example.phoneui

import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.BaseAdapter
import android.widget.EditText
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
    private var pendingPkg = ""
    private var dx0 = 0f
    private var dy0 = 0f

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

    private fun face(bold: Boolean = false): Typeface =
        Typeface.create(arrayOf("sans-serif", "sans-serif-light", "serif", "monospace")[gi("font", 0)], if (bold) Typeface.BOLD else Typeface.NORMAL)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        sp = getSharedPreferences("ui", MODE_PRIVATE)
        window.setDecorFitsSystemWindows(false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
    }

    override fun onResume() { super.onResume(); loadApps(); build() }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (panel != "home") { panel = "home"; build() }
    }

    override fun onBackPressed() { if (panel != "home") { panel = "home"; build() } }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) { dx0 = e.x; dy0 = e.y }
        if (e.action == MotionEvent.ACTION_UP && panel == "home" && dy0 - e.y > dp(140) && Math.abs(e.x - dx0) < dp(120)) {
            window.decorView.post { panel = "drawer"; build() }
        }
        return super.dispatchTouchEvent(e)
    }

    private fun loadApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    }

    private fun pins(): List<String> = (sp.getString("pins", "") ?: "").split(",").filter { it.isNotEmpty() }
    private fun togglePin(p: String) {
        val l = pins().toMutableList()
        if (!l.remove(p)) l.add(p)
        sp.edit().putString("pins", l.joinToString(",")).apply()
    }

    /* ---------- picking files ---------- */

    private fun pick(code: Int, type: String) {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type), code)
    }

    private fun copy(u: Uri, f: File) {
        contentResolver.openInputStream(u)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        super.onActivityResult(rc, res, d)
        if (res != RESULT_OK) return
        val u = d?.data ?: return
        try {
            when (rc) {
                1 -> copy(u, File(filesDir, "wallpaper.jpg"))
                3 -> copy(u, File(filesDir, "sound.dat"))
                2 -> {
                    val bm = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 }) }
                    if (bm != null) File(filesDir, "icon_$pendingPkg.png").outputStream().use {
                        Bitmap.createScaledBitmap(bm, 192, 192, true).compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
                else -> {}
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Couldn\u2019t use that file", Toast.LENGTH_LONG).show()
        }
    }

    private fun askHome() {
        try {
            val rm = getSystemService(android.app.role.RoleManager::class.java)
            if (rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)) {
                Toast.makeText(this, "Phone UI is already your home app", Toast.LENGTH_LONG).show()
                return
            }
            @Suppress("DEPRECATION")
            startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 9)
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun playSound() {
        val f = File(filesDir, "sound.dat")
        if (!gb("snd", false) || !f.exists()) return
        try {
            MediaPlayer().apply {
                setDataSource(f.path)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { it.release() }
                prepareAsync()
            }
        } catch (e: Exception) {}
    }

    private fun setLock() {
        val f = File(filesDir, "wallpaper.jpg")
        if (!f.exists()) { Toast.makeText(this, "Choose a wallpaper image first", Toast.LENGTH_LONG).show(); return }
        Thread {
            val ok = try {
                val bm = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 2 })
                WallpaperManager.getInstance(this).setBitmap(bm, null, true, WallpaperManager.FLAG_LOCK)
                true
            } catch (e: Exception) { false }
            runOnUiThread { Toast.makeText(this, if (ok) "Lock screen wallpaper set" else "Couldn\u2019t set it", Toast.LENGTH_LONG).show() }
        }.start()
    }

    /* ---------- UI blocks ---------- */

    private fun txt(s: String, sz: Float = 15f, colr: Int = inkC, bold: Boolean = false): TextView =
        TextView(this).apply { text = s; textSize = sz; setTextColor(colr); typeface = face(bold) }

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
                setPadding(dp(11), dp(7), dp(11), dp(7))
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(if (i == sel) accent else Color.TRANSPARENT) }
                setOnClickListener { f(i) }
            })
        }
    }

    private fun swatches(cs: List<Int>, sel: Int, f: (Int) -> Unit): LinearLayout = LinearLayout(this).apply {
        cs.forEachIndexed { i, k ->
            val dot = View(this@MainActivity).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(k); if (i == sel) setStroke(dp(3), inkC) }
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

    private fun pillBg(): GradientDrawable = GradientDrawable().apply { cornerRadius = dp(26).toFloat(); setColor(Color.argb(70, 255, 255, 255)) }

    private fun pill(t: String, f: () -> Unit): TextView = txt(t, 15f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(12), dp(24), dp(12))
        background = pillBg()
        setOnClickListener { f() }
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(5); rightMargin = dp(5) }
    }

    private fun fmt(b: Long): String = if (b >= 1_000_000_000L) "%.1f GB".format(b / 1e9) else "${b / 1_000_000} MB"

    /* ---------- Screens ---------- */

    private fun build() {
        val root = FrameLayout(this)
        val perf = gb("perf", false)
        val wf = File(filesDir, "wallpaper.jpg")
        var img: Bitmap? = null
        if (wf.exists() && !perf) img = BitmapFactory.decodeFile(wf.path, BitmapFactory.Options().apply { inSampleSize = 2 })
        if (img != null) {
            root.setBackgroundColor(Color.BLACK)
            root.addView(ImageView(this).apply { setImageBitmap(img); scaleType = ImageView.ScaleType.CENTER_CROP; tag = "bg" }, FrameLayout.LayoutParams(-1, -1))
            root.addView(View(this).apply { setBackgroundColor(Color.argb(70, 0, 0, 0)); tag = "bg" }, FrameLayout.LayoutParams(-1, -1))
        } else if (perf) root.setBackgroundColor(c("#10191D"))
        else root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, wps[gi("wp", 0)])

        when (panel) {
            "home" -> root.addView(homeView(), FrameLayout.LayoutParams(-1, -1))
            "drawer" -> root.addView(drawerView(), FrameLayout.LayoutParams(-1, -1))
            else -> {
                val body = if (panel == "style") stylePanel() else boostPanel()
                root.addView(ScrollView(this).apply { setBackgroundColor(bgC); clipToPadding = false; addView(body) }, FrameLayout.LayoutParams(-1, -1))
            }
        }
        root.setOnApplyWindowInsetsListener { _, ins ->
            val s = ins.getInsets(WindowInsets.Type.systemBars())
            for (i in 0 until root.childCount) {
                val ch = root.getChildAt(i)
                if (ch.tag != "bg") ch.setPadding(dp(16), s.top + dp(12), dp(16), s.bottom + dp(8))
            }
            ins
        }
        window.insetsController?.setSystemBarsAppearance(
            if ((panel == "style" || panel == "boost") && !dark) WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS else 0,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        )
        setContentView(root)
    }

    private fun pinned(): List<ResolveInfo> {
        val p = pins()
        val m = apps.filter { it.activityInfo.packageName in p }
        return if (m.isEmpty()) apps.take(12) else m
    }

    private fun homeView(): LinearLayout {
        val h = vbox()
        h.addView(TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "H:mm"
            textSize = 76f; setTextColor(Color.WHITE); typeface = face()
            setShadowLayer(8f, 0f, 2f, Color.argb(120, 0, 0, 0))
        })
        h.addView(TextClock(this).apply {
            format12Hour = "EEEE, MMMM d"; format24Hour = "EEEE, MMMM d"
            textSize = 16f; setTextColor(Color.WHITE); typeface = face()
            setPadding(0, 0, 0, dp(16))
        })
        h.addView(txt("Search apps", 15f, Color.argb(210, 255, 255, 255)).apply {
            setPadding(dp(20), dp(13), dp(20), dp(13))
            background = pillBg()
            setOnClickListener { panel = "drawer"; build() }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })
        val g = GridView(this)
        g.numColumns = gi("cols", 4)
        g.verticalSpacing = dp(20)
        g.setSelector(ColorDrawable(0))
        bind(g, pinned())
        h.addView(g, LinearLayout.LayoutParams(-1, 0, 1f))
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bar.addView(pill("Apps") { panel = "drawer"; build() })
        bar.addView(pill("Style") { panel = "style"; build() })
        bar.addView(pill("Boost") { panel = "boost"; build() })
        h.addView(bar)
        return h
    }

    private fun drawerView(): LinearLayout {
        val d = vbox()
        d.setBackgroundColor(Color.argb(215, 8, 14, 18))
        val q = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(Color.argb(150, 255, 255, 255))
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = face()
            setSingleLine(true)
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = pillBg()
        }
        val g = GridView(this)
        g.numColumns = gi("cols", 4)
        g.verticalSpacing = dp(20)
        g.setSelector(ColorDrawable(0))
        bind(g, apps)
        q.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val t = s.toString().trim().lowercase()
                bind(g, if (t.isEmpty()) apps else apps.filter { it.loadLabel(packageManager).toString().lowercase().contains(t) })
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, n: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, n: Int) {}
        })
        d.addView(q, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })
        d.addView(g, LinearLayout.LayoutParams(-1, 0, 1f))
        d.addView(LinearLayout(this).apply { gravity = Gravity.CENTER; addView(pill("Close") { panel = "home"; build() }) })
        if (!gb("perf", false) && gi("anim", 0) != 3) {
            d.alpha = 0f
            d.translationY = dp(70).toFloat()
            d.post { d.animate().alpha(1f).translationY(0f).setDuration(240).start() }
        }
        return d
    }

    private fun bind(g: GridView, list: List<ResolveInfo>) {
        g.adapter = object : BaseAdapter() {
            override fun getCount(): Int = list.size
            override fun getItem(p: Int): Any = list[p]
            override fun getItemId(p: Int): Long = p.toLong()
            override fun getView(p: Int, v: View?, par: ViewGroup?): View = tile(list[p])
        }
        g.setOnItemClickListener { _, v, p, _ -> launch(list[p], v) }
        g.setOnItemLongClickListener { _, _, p, _ -> appMenu(list[p]); true }
    }

    private fun tile(r: ResolveInfo): View {
        val pkg = r.activityInfo.packageName
        val shape = gi("shape", 1)
        val box = vbox().apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, dp(2), 0, dp(2)) }
        val iv = ImageView(this).apply {
            val cf = File(filesDir, "icon_$pkg.png")
            if (cf.exists()) setImageBitmap(BitmapFactory.decodeFile(cf.path)) else setImageDrawable(r.loadIcon(packageManager))
            setBackgroundColor(Color.argb(30, 255, 255, 255))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) {
                    val w = v.width
                    val h = v.height
                    if (shape == 0) o.setOval(0, 0, w, h)
                    else o.setRoundRect(0, 0, w, h, w * (if (shape == 1) 0.28f else 0.08f))
                }
            }
            clipToOutline = true
            elevation = if (gb("perf", false)) 0f else dp(4).toFloat()
        }
        val sz = dp(gi("size", 60))
        box.addView(iv, LinearLayout.LayoutParams(sz, sz))
        if (gb("labels", true)) {
            box.addView(txt(r.loadLabel(packageManager).toString(), gi("text", 11).toFloat(), Color.WHITE).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
                setShadowLayer(6f, 0f, 1f, Color.argb(170, 0, 0, 0))
            })
        }
        return box
    }

    private fun launch(r: ResolveInfo, v: View?) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(r.activityInfo.packageName, r.activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val a = if (gb("perf", false)) 3 else gi("anim", 0)
        val o: ActivityOptions = when (a) {
            0 -> if (v != null) ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.width, v.height) else ActivityOptions.makeBasic()
            1 -> ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
            2 -> ActivityOptions.makeCustomAnimation(this, android.R.anim.slide_in_left, android.R.anim.slide_out_right)
            else -> ActivityOptions.makeCustomAnimation(this, 0, 0)
        }
        playSound()
        startActivity(i, o.toBundle())
    }

    private fun appMenu(r: ResolveInfo) {
        val pkg = r.activityInfo.packageName
        val la = getSystemService(LauncherApps::class.java)
        var sc: List<ShortcutInfo> = emptyList()
        try {
            if (la.hasShortcutHostPermission()) {
                val q = LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
                sc = (la.getShortcuts(q, android.os.Process.myUserHandle()) ?: emptyList()).take(5)
            }
        } catch (e: Exception) {}
        val fixed = listOf("App info", "Uninstall", if (pins().contains(pkg)) "Remove from home" else "Add to home", "Change icon", "Reset icon")
        val items = sc.map { it.shortLabel?.toString() ?: it.id } + fixed
        AlertDialog.Builder(this).setTitle(r.loadLabel(packageManager))
            .setItems(items.toTypedArray()) { _, w ->
                val n = sc.size
                if (w < n) {
                    try { la.startShortcut(sc[w], null, null) } catch (e: Exception) {}
                } else {
                    when (w - n) {
                        0 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                        1 -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
                        2 -> { togglePin(pkg); build() }
                        3 -> { pendingPkg = pkg; pick(2, "image/*") }
                        4 -> { File(filesDir, "icon_$pkg.png").delete(); build() }
                        else -> {}
                    }
                }
            }.show()
    }

    private fun stylePanel(): LinearLayout {
        val l = vbox()
        l.addView(head("Style"))
        l.addView(btn("Set as default home app") { askHome() })
        l.addView(card(
            row("Theme", chips(listOf("Dark", "Light"), if (dark) 0 else 1) { pb("dark", it == 0); build() }),
            row("Accent", swatches(accents, gi("accent", 0)) { pi("accent", it); build() }),
            row("Font", chips(listOf("Normal", "Light", "Serif", "Mono"), gi("font", 0)) { pi("font", it); build() }),
            row("Open animation", chips(listOf("Zoom", "Fade", "Slide", "None"), gi("anim", 0)) { pi("anim", it); build() }),
            row("Wallpaper color", swatches(wps.map { it[1] }, gi("wp", 0)) { pi("wp", it); build() })
        ))
        l.addView(card(
            row("Icon shape", chips(listOf("Circle", "Soft", "Square"), gi("shape", 1)) { pi("shape", it); build() }),
            row("Grid columns", chips(listOf("3", "4", "5"), gi("cols", 4) - 3) { pi("cols", it + 3); build() }),
            slider("Icon size", gi("size", 60), 46, 76) { pi("size", it) },
            slider("Text size", gi("text", 11), 10, 16) { pi("text", it) },
            row("App names", sw(gb("labels", true)) { pb("labels", it); build() })
        ))
        l.addView(btn("Choose wallpaper image") { pick(1, "image/*") })
        l.addView(btn("Also set it as lock screen wallpaper", false) { setLock() })
        l.addView(btn("Remove wallpaper image", false) { File(filesDir, "wallpaper.jpg").delete(); build() })
        l.addView(card(row("Sound when opening apps", sw(gb("snd", false)) { pb("snd", it); build() })))
        l.addView(btn("Choose sound file", false) { pick(3, "audio/*") })
        l.addView(txt("Tip: long-press any app for its shortcuts, Add to home, or Change icon. Swipe up on the home screen for the app drawer.", 12f, muteC).apply { setPadding(0, dp(12), 0, dp(8)) })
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
        l.addView(txt("Performance mode turns off launcher animations, shadows and the wallpaper image, and frees background memory when switched on. Android decides which apps a launcher may stop.", 12f, muteC))
        return l
    }

    /* ---------- Memory + file cleaning ---------- */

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
        val bigs = ArrayList<File>()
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
                    else if (f.length() > 100_000_000L) bigs.add(f)
                }
            }
        }
        walk(Environment.getExternalStorageDirectory(), 0)
        val big = bigs.sortedByDescending { it.length() }.take(10).map { f ->
            Junk("Big file: ${f.name}").also { j -> j.files.add(f); j.bytes = f.length(); j.on = false }
        }
        return listOf(apk, tmp, thumb).filter { it.bytes > 0 } + big
    }

    private fun showJunk(js: List<Junk>) {
        if (js.isEmpty()) {
            Toast.makeText(this, "Nothing to clean", Toast.LENGTH_LONG).show()
            return
        }
        val total = js.fold(0L) { a, j -> a + (if (j.on) j.bytes else 0L) }
        AlertDialog.Builder(this).setTitle("Pick what to delete (${fmt(total)} pre-selected)")
            .setMultiChoiceItems(js.map { "${it.name}  ${fmt(it.bytes)}" }.toTypedArray(), BooleanArray(js.size) { js[it].on }) { _, i, on -> js[i].on = on }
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
