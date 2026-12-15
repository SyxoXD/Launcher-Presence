package dev.pvppresence.app

import android.app.Activity
import android.content.Context
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Talks to the Discord Social SDK through the native bridge. If the SDK was not included in this build
 * (see README), everything here stays inactive and the app runs in test mode.
 *
 * All SDK calls run on one background thread.
 */
object DiscordBridge {
    @Volatile var available = false
    @Volatile var note = "Discord SDK not included in this build (test mode)"
    @Volatile var status = ""
    @Volatile var error = ""
    @Volatile var desired: PresenceData? = null

    private const val STALE_MS = 20_000L
    private var started = false
    private var sent: String? = null
    private lateinit var prefs: android.content.SharedPreferences
    private val exec = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "discord-sdk").apply { isDaemon = true } }

    private external fun nativeInit(appId: Long): Boolean
    private external fun nativeRunCallbacks()
    private external fun nativeAuthorize()
    private external fun nativeRefresh(refreshToken: String)
    private external fun nativeSetPresence(details: String, state: String, startMs: Long, imageKey: String, imageText: String)
    private external fun nativeClear()
    private external fun nativeDisconnect()
    private external fun nativeStatus(): String
    private external fun nativeLastError(): String
    private external fun nativeTakeTokens(): String?

    @Synchronized
    fun start(ctx: Context) {
        if (started) return
        started = true
        prefs = ctx.applicationContext.getSharedPreferences("presence", Context.MODE_PRIVATE)
        val id = BuildConfig.DISCORD_APP_ID.toLongOrNull() ?: 0L
        if (id == 0L) {
            note = "No Discord Application ID in this build (test mode)"
            return
        }
        try {
            System.loadLibrary("discord_partner_sdk")
            System.loadLibrary("presencebridge")
        } catch (t: Throwable) {
            note = "Discord SDK not included in this build (test mode)"
            return
        }
        available = true
        exec.execute {
            try {
                nativeInit(id)
                prefs.getString("refresh", null)?.let { nativeRefresh(it) }
            } catch (t: Throwable) {
                error = t.message ?: t.toString()
            }
        }
        exec.scheduleWithFixedDelay({ tick() }, 200, 100, TimeUnit.MILLISECONDS)
    }

    @Volatile var engineNote = "not set yet"

    /**
     * The SDK needs the visible activity to open the login. Done by reflection so the app also builds without
     * the SDK. Handles both a static method and a Kotlin "object" instance method, and records what happened.
     */
    fun setEngineActivity(a: Activity) {
        try {
            val c = Class.forName("com.discord.socialsdk.DiscordSocialSdkInit")
            val m = c.methods.firstOrNull { it.name == "setEngineActivity" }
            if (m == null) {
                engineNote = "setEngineActivity not found (methods: " +
                    c.methods.map { it.name }.distinct().take(8).joinToString() + ")"
                return
            }
            val target: Any? = if (java.lang.reflect.Modifier.isStatic(m.modifiers)) null else {
                try { c.getField("INSTANCE").get(null) } catch (_: Throwable) { c.getDeclaredConstructor().newInstance() }
            }
            m.invoke(target, a)
            engineNote = "ok"
        } catch (t: Throwable) {
            engineNote = "failed: " + (t.cause ?: t).toString()
        }
    }

    fun login() {
        if (!available) return
        if (engineNote != "ok") {      // starting the login without the activity would crash the app
            error = "Cannot start login: engine activity $engineNote"
            return
        }
        exec.execute { try { nativeAuthorize() } catch (t: Throwable) { error = t.toString() } }
    }

    fun logout() {
        prefs.edit().remove("access").remove("refresh").apply()
        if (available) exec.execute { try { nativeDisconnect() } catch (_: Throwable) {} }
        sent = null
    }

    val signedIn: Boolean get() = available && ::prefs.isInitialized && prefs.getString("refresh", null) != null

    fun describe(): String {
        if (!available) return note
        val s = status.ifEmpty { "starting" }
        val extra = if (engineNote != "ok") " [engine: $engineNote]" else ""
        return if (error.isNotEmpty()) "$s ($error)$extra" else s + extra
    }

    /** First (bold) line on the profile card: the launcher's name. */
    fun details(p: PresenceData) = p.launcherName.ifBlank { "Minecraft" }

    /** Second line: what the player is doing. */
    fun stateText(p: PresenceData) = "Minecraft · " + when (p.state) {
        "loading" -> "Starting up"
        "menu" -> "Main menu"
        "singleplayer" -> "Singleplayer"
        "multiplayer" -> if (p.server.isNotEmpty()) p.server else "Multiplayer"
        else -> "Playing"
    }

    private fun tick() {
        try {
            // The game closing (or being killed) cannot always say goodbye, so no heartbeat for a minute = game is gone.
            val last = Status.lastReceivedMs
            if (desired != null && last > 0 && System.currentTimeMillis() - last > STALE_MS) {
                Backends.active.clear()
            }
            nativeRunCallbacks()
            nativeTakeTokens()?.let { t ->
                val parts = t.split('\n')
                if (parts.size == 2) prefs.edit().putString("access", parts[0]).putString("refresh", parts[1]).apply()
            }
            status = nativeStatus()
            error = nativeLastError()
            if (status.contains("ready", ignoreCase = true)) {
                val want = desired
                val key = want?.let { "${details(it)}|${stateText(it)}|${it.sinceMs}|${it.launcher}" } ?: "none"
                if (key != sent) {
                    if (want == null) nativeClear()
                    else nativeSetPresence(details(want), stateText(want), want.sinceMs, want.assetKey, want.launcherName)
                    sent = key
                }
            } else {
                sent = null   // send again once (re)connected
            }
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
        }
    }
}
