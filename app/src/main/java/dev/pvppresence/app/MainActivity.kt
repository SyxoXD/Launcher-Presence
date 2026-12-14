package dev.pvppresence.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var crash: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val refresh = object : Runnable {
        override fun run() {
            status.text = describe()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()

        CrashInfo.install(applicationContext)
        DiscordBridge.setEngineActivity(this)   // before start, so the SDK has it from the beginning
        DiscordBridge.start(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "PvP Presence"
            textSize = 24f
            gravity = Gravity.START
        })
        root.addView(TextView(this).apply {
            text = "Receives your status from the PvP Presence mod on this phone and shows it on Discord. " +
                "In the mod's settings (/pvppresence) turn on \"Send status\"."
            setPadding(0, pad / 2, 0, pad)
        })

        status = TextView(this).apply { textSize = 15f }
        root.addView(status)

        root.addView(Button(this).apply {
            text = "Start relay"
            setOnClickListener { startRelay() }
        })
        root.addView(Button(this).apply {
            text = "Stop relay"
            setOnClickListener {
                startService(Intent(this@MainActivity, RelayService::class.java).setAction(RelayService.ACTION_STOP))
            }
        })
        root.addView(Button(this).apply {
            text = "Log in with Discord"
            setOnClickListener { DiscordBridge.login() }
        })
        root.addView(Button(this).apply {
            text = "Log out"
            setOnClickListener { DiscordBridge.logout() }
        })

        root.addView(TextView(this).apply {
            text = "\nLast problem (send this if something breaks):"
            setPadding(0, pad / 2, 0, 0)
        })
        crash = TextView(this).apply {
            textSize = 12f
            text = CrashInfo.lastReport(this@MainActivity).ifEmpty { "none" }
        }
        root.addView(crash)
        root.addView(Button(this).apply {
            text = "Clear"
            setOnClickListener {
                CrashInfo.clear(this@MainActivity)
                crash.text = "cleared (older exits may still appear after a restart)"
            }
        })

        setContentView(ScrollView(this).apply { addView(root) })

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun startRelay() {
        val i = Intent(this, RelayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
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

    private fun describe(): String {
        val sb = StringBuilder()
        sb.append("Discord: ").append(DiscordBridge.describe()).append('\n')
        sb.append("Relay: ").append(if (Status.serverRunning) "running" else "stopped").append('\n')
        Status.error?.let { sb.append("Error: ").append(it).append('\n') }
        val d = Status.lastData
        if (d == null) {
            sb.append("Game status: none yet")
        } else {
            val ago = (System.currentTimeMillis() - Status.lastReceivedMs) / 1000
            sb.append("Launcher: ").append(d.launcherName).append('\n')
            sb.append("Game status: ").append(d.state)
            if (d.server.isNotEmpty()) sb.append(" @ ").append(d.server)
            sb.append("  (").append(ago).append("s ago)")
        }
        return sb.toString()
    }
}
