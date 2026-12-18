package dev.pvppresence.app

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val bg = 0xFF0F1115.toInt()
    private val card = 0xFF1A1D24.toInt()
    private val fg = 0xFFE8EAED.toInt()
    private val muted = 0xFF8B93A1.toInt()
    private val blurple = 0xFF5865F2.toInt()
    private val green = 0xFF3BA55D.toInt()
    private val yellow = 0xFFFAA61A.toInt()
    private val red = 0xFFED4245.toInt()

    private val handler = Handler(Looper.getMainLooper())

    private lateinit var dot: View
    private lateinit var headline: TextView
    private lateinit var note: TextView
    private lateinit var checkDiscord: TextView
    private lateinit var checkRelay: TextView
    private lateinit var checkGame: TextView
    private lateinit var previewTitle: TextView
    private lateinit var previewLine1: TextView
    private lateinit var previewLine2: TextView
    private lateinit var loginBtn: Button
    private lateinit var relayBtn: Button
    private lateinit var logoutBtn: Button
    private lateinit var problemCard: LinearLayout
    private lateinit var problemText: TextView

    private val refresh = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1000)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 16) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun cardView(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(card)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) }
    }

    private fun label(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = t
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun button(t: String, primary: Boolean, onClick: () -> Unit) = Button(this).apply {
        this.text = t
        isAllCaps = false
        textSize = 15f
        setTextColor(if (primary) 0xFFFFFFFF.toInt() else fg)
        background = if (primary) rounded(blurple, 12) else rounded(0xFF2A2E38.toInt(), 12)
        stateListAnimator = null
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashInfo.install(applicationContext)
        DiscordBridge.setEngineActivity(this)   // before start, so the SDK has it from the beginning
        DiscordBridge.start(this)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val sbId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBar = if (sbId > 0) resources.getDimensionPixelSize(sbId) else dp(24)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), statusBar + dp(16), dp(18), dp(28))
        }

        // ----- header -----
        root.addView(label("Launcher Presence", 28f, fg, bold = true))
        root.addView(label("Shows your Minecraft game on Discord", 14f, muted).apply { setPadding(0, dp(2), 0, dp(6)) })
        root.addView(label("Continued by Syxo · fork of the now-private PvP Presence project by atib", 11f, muted).apply { setPadding(0, dp(0), 0, dp(8)) })

        // ----- status card -----
        val status = cardView()
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(14), dp(14)).apply { rightMargin = dp(10) }
        }
        headline = label("", 20f, fg, bold = true)
        row.addView(dot)
        row.addView(headline)
        status.addView(row)
        note = label("", 13f, yellow).apply { setPadding(0, dp(6), 0, 0) }
        status.addView(note)
        root.addView(status)

        // ----- checklist -----
        val checks = cardView()
        checks.addView(label("Setup", 13f, muted, bold = true))
        checkDiscord = label("", 15f, fg).apply { setPadding(0, dp(8), 0, 0) }
        checkRelay = label("", 15f, fg).apply { setPadding(0, dp(6), 0, 0) }
        checkGame = label("", 15f, fg).apply { setPadding(0, dp(6), 0, 0) }
        checks.addView(checkDiscord)
        checks.addView(checkRelay)
        checks.addView(checkGame)
        root.addView(checks)

        // ----- preview -----
        val preview = cardView()
        preview.addView(label("What people see on your profile", 13f, muted, bold = true))
        previewTitle = label("Playing Minecraft", 15f, fg, bold = true).apply { setPadding(0, dp(10), 0, 0) }
        previewLine1 = label("", 14f, fg)
        previewLine2 = label("", 13f, muted)
        preview.addView(previewTitle)
        preview.addView(previewLine1)
        preview.addView(previewLine2)
        root.addView(preview)

        // ----- actions -----
        loginBtn = button("Log in with Discord", primary = true) { DiscordBridge.login() }
        relayBtn = button("Stop relay", primary = false) { toggleRelay() }
        logoutBtn = button("Log out of Discord", primary = false) { DiscordBridge.logout() }
        root.addView(loginBtn)
        root.addView(relayBtn)
        root.addView(logoutBtn)

        // ----- problem report (only shown when there is one) -----
        problemCard = cardView()
        problemCard.addView(label("Last problem", 13f, red, bold = true))
        problemText = label("", 11f, muted).apply { setPadding(0, dp(8), 0, 0) }
        problemCard.addView(problemText)
        problemCard.addView(button("Copy report", primary = false) {
            val cm = getSystemService(ClipboardManager::class.java)
            cm.setPrimaryClip(ClipData.newPlainText("Launcher Presence report", problemText.text))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        })
        problemCard.addView(button("Clear", primary = false) {
            CrashInfo.clear(this)
            problemCard.visibility = View.GONE
        })
        root.addView(problemCard)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(root)
        })

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        if (!Status.serverRunning) startRelay()   // no need to press anything: the relay starts with the app
    }

    private fun startRelay() {
        val i = Intent(this, RelayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
    }

    private fun toggleRelay() {
        if (Status.serverRunning) {
            startService(Intent(this, RelayService::class.java).setAction(RelayService.ACTION_STOP))
        } else {
            startRelay()
        }
    }

    override fun onResume() {
        super.onResume()
        DiscordBridge.setEngineActivity(this)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun mark(ok: Boolean, t: String, pending: Boolean = false): CharSequence =
        (if (ok) "✓  " else if (pending) "…  " else "✗  ") + t

    private fun render() {
        val available = DiscordBridge.available
        val ready = available && DiscordBridge.status.contains("ready", ignoreCase = true)
        val relay = Status.serverRunning
        val data = Status.lastData
        val gameLive = data != null && System.currentTimeMillis() - Status.lastReceivedMs < 60_000

        // headline
        val (color, title) = when {
            !available -> red to "Discord SDK missing"
            !relay -> yellow to "Relay is stopped"
            !ready && !DiscordBridge.signedIn -> yellow to "Log in to Discord"
            !ready -> yellow to "Connecting to Discord…"
            !gameLive -> yellow to "Waiting for the game"
            else -> green to "Live on Discord"
        }
        dot.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
        headline.text = title

        val err = DiscordBridge.error
        note.text = when {
            !available -> DiscordBridge.note
            err.isNotEmpty() -> err
            ready && relay && !gameLive -> "Open Minecraft with the Launcher Presence mod and turn on \"Send status\" (/pvppresence)."
            else -> ""
        }
        note.visibility = if (note.text.isEmpty()) View.GONE else View.VISIBLE

        // checklist
        checkDiscord.text = mark(ready, if (ready) "Connected to Discord" else "Connected to Discord", pending = DiscordBridge.signedIn)
        checkDiscord.setTextColor(if (ready) green else muted)
        checkRelay.text = mark(relay, "Relay running")
        checkRelay.setTextColor(if (relay) green else muted)
        checkGame.text = mark(gameLive, if (gameLive && data != null) "Game connected (${data.launcherName})" else "Game connected")
        checkGame.setTextColor(if (gameLive) green else muted)

        // preview
        if (gameLive && data != null) {
            previewTitle.text = "Minecraft"
            previewLine1.text = DiscordBridge.details(data)
            val mins = ((System.currentTimeMillis() - data.sinceMs) / 60000).coerceAtLeast(0)
            previewLine2.text = DiscordBridge.stateText(data) + "  ·  " + (if (mins < 1) "just started" else "$mins min")
        } else {
            previewTitle.text = "Nothing is shown right now"
            previewLine1.text = "Your status appears while the game is running."
            previewLine2.text = ""
        }
        previewLine2.visibility = if (previewLine2.text.isEmpty()) View.GONE else View.VISIBLE

        // buttons
        loginBtn.visibility = if (available && !DiscordBridge.signedIn) View.VISIBLE else View.GONE
        logoutBtn.visibility = if (DiscordBridge.signedIn) View.VISIBLE else View.GONE
        relayBtn.text = if (relay) "Stop relay" else "Start relay"

        // problem report
        val report = CrashInfo.lastReport(this)
        val real = report.lines().filter { !it.startsWith("Last exit: killed") && !it.startsWith("Last exit: other") }.joinToString("\n").trim()
        if (real.isEmpty()) {
            problemCard.visibility = View.GONE
        } else {
            problemCard.visibility = View.VISIBLE
            problemText.text = real
        }
    }
}
