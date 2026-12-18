# Launcher Presence

Show what you're playing in Minecraft on your **Discord profile**, straight from your phone.

Launcher Presence works with Android launchers such as Zalith, PojavLauncher and Amethyst. The game mod and Android app communicate over `127.0.0.1` on your own device.

```
Minecraft + Launcher Presence mod --(this phone only)--> Launcher Presence app --> Discord
```

Your profile shows which launcher you're using, what you're doing (main menu, singleplayer or multiplayer), and how long you've been playing. The server address is only shown if you enable sharing in the mod.

## Install

1. Download [Launcher Presence Fabric mod 1.1.0](mod/Launcher-Presence-1.1.0.jar) and put it in your launcher's `mods` folder. It targets Fabric on Minecraft 1.21.x (the supplied build declares support through 1.21.11).
2. Download `Launcher-Presence.apk` from the [Releases](../../releases) page and install it.
3. Open the app and tap **Log in with Discord**. You only do this once.
4. Start Minecraft. Run `/pvppresence` and make sure **Send status** is on.

The app starts its relay automatically. The headline shows **Live on Discord** when everything works.

### Compatibility note

The visible mod name is now **Launcher Presence**. The existing technical mod ID (`pvppresence`), command (`/pvppresence`), configuration filename (`config/pvppresence.json`), and localhost protocol are intentionally retained so existing installations and the Android app continue to work.

The JAR in `mod/` is the supplied PvP Presence 1.1.0 binary with its displayed name, in-game screen text, and attribution updated. The original compiled mod source is not included in this repository.

## Privacy

- The mod only sends to `127.0.0.1` (your own device). Nothing goes to the internet from the game.
- The app asks Discord for permission to set your *presence* only. It does not read your messages or friends.
- The Discord login token is stored in the app's private storage on your phone. **Log out** removes it.
- When the game stops sending updates, the app clears stale presence.
- You must be 13 or older, as Discord requires.

## Troubleshooting

| What you see | What to do |
|---|---|
| "Log in to Discord" | Tap **Log in with Discord** and approve. |
| "Waiting for the game" | Open Minecraft with the Launcher Presence mod and check `/pvppresence` → **Send status** is ON. |
| Status shows but no logo | Normal until the app's image assets exist on Discord. It does not affect the status. |
| "Last problem" box appears | Tap **Copy report** and include it in an issue. |

## Project origin and credits

Launcher Presence is a fork/continuation of the now-private **PvP Presence** project by **atib**. The continuation is maintained by **Syxo**. The original project and its work remain credited to atib; Launcher Presence changes and maintenance are credited to Syxo.

## Build from source

The Android app uses Discord's **Social SDK**. Discord's terms do not allow publishing the SDK or your application ID in a repository, so the build takes them from GitHub secrets:

1. Create an application in the [Discord Developer Portal](https://discord.com/developers/applications), enable the **Social SDK**, turn on **Public Client** (OAuth2), and add the redirect `discord-YOUR_APP_ID:/authorize/callback`.
2. Put `discord_partner_sdk.aar` (from the SDK download, `lib/release/`) in a **private** repo.
3. In this repo set the variable `SDK_REPO` (`owner/private-repo`) and the secrets `SDK_REPO_TOKEN`, `DISCORD_APP_ID`, and for release signing `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
4. Push. GitHub Actions builds the APK. Without the SDK the app still builds and runs in a limited test mode.

## Notes

Unofficial. Not affiliated with Discord or Mojang. "Discord" is a trademark of Discord Inc. "Minecraft" is a trademark of Mojang AB / Microsoft. The Discord Social SDK is used under Discord's Social SDK Terms and is not part of this repository.

## License

MIT (this project's code). See [LICENSE](LICENSE).
