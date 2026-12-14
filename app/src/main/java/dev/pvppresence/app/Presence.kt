package dev.pvppresence.app

/** What the game told us. */
data class PresenceData(
    val state: String,         // "loading" | "menu" | "singleplayer" | "multiplayer"
    val server: String,        // empty unless the player chose to share it
    val sinceMs: Long,         // when this activity started (epoch ms)
    val launcher: String = "unknown",         // "pojav" | "zalith" | "amethyst" | "fcl" | "unknown"
    val launcherName: String = "Minecraft"    // display name, best guess made by the mod
) {
    /**
     * Key of the image to show. Discord only shows images that were uploaded to your application under
     * "Rich Presence > Art Assets" in the developer portal, with exactly these key names.
     */
    val assetKey: String get() = launcher
}

/** Where presence goes. */
interface PresenceBackend {
    val name: String
    fun set(p: PresenceData)
    fun clear()
}

/** Shared status shown on the main screen. */
object Status {
    @Volatile var lastData: PresenceData? = null
    @Volatile var lastReceivedMs: Long = 0L
    @Volatile var serverRunning: Boolean = false
    @Volatile var error: String? = null
}

/** Remembers what the game said; DiscordBridge sends it to Discord when connected. */
object DiscordBackend : PresenceBackend {
    override val name = "Discord"
    override fun set(p: PresenceData) {
        Status.lastData = p
        Status.lastReceivedMs = System.currentTimeMillis()
        DiscordBridge.desired = p
    }
    override fun clear() {
        Status.lastData = null
        Status.lastReceivedMs = System.currentTimeMillis()
        DiscordBridge.desired = null
    }
}

object Backends {
    @Volatile var active: PresenceBackend = DiscordBackend
}
