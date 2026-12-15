# PvP Presence

Show what you're playing in Minecraft on your **Discord profile**, straight from your phone.
It works with Android launchers such as Zalith, PojavLauncher and Amethyst, because the game and this app talk
to each other over `127.0.0.1` on your own device.

```
Minecraft + PvP Presence mod --(this phone only)--> PvP Presence app --> Discord
```

Your profile shows: **Minecraft on <your launcher>**, what you're doing (main menu, singleplayer, multiplayer)
and how long you've been playing. The server address is only shown if you turn that on in the mod.

## Install
1. Install the **[PvP Presence mod](https://github.com/atib7/pvppresence-mod)** (Fabric, Minecraft 1.21.x) in your launcher.
2. Download `PvP-Presence.apk` from the [Releases](../../releases) page and install it.
3. Open the app and tap **Log in with Discord**. You only do this once.
4. Start Minecraft. In the game, run `/pvppresence` and make sure **Send status** is on.

The app starts its relay by itself. The headline shows **Live on Discord** when everything works.

## Privacy
- The mod only sends to `127.0.0.1` (your own device). Nothing goes to the internet from the game.
- The app asks Discord for the permission to set your *presence* only. It does not read your messages or friends.
- The Discord login token is stored in the app's private storage on your phone. **Log out** removes it.
- When the game stops sending updates, your status is removed after about a minute.
- You must be 13 or older, as Discord requires.

## Troubleshooting
| What you see | What to do |
|---|---|
| "Log in to Discord" | Tap **Log in with Discord** and approve. |
| "Waiting for the game" | Open Minecraft with the mod and check `/pvppresence` -> **Send status** is ON. |
| Status shows but no logo | Normal until the app's image assets exist on Discord. It does not affect the status. |
| "Last problem" box appears | Tap **Copy report** and include it in an issue. |

## Build from source
The app uses Discord's **Social SDK**. Discord's terms do not allow publishing the SDK or your application ID
in a repository, so the build takes them from GitHub secrets:

1. Create an application in the [Discord Developer Portal](https://discord.com/developers/applications), enable the
   **Social SDK**, turn on **Public Client** (OAuth2) and add the redirect `discord-YOUR_APP_ID:/authorize/callback`.
2. Put `discord_partner_sdk.aar` (from the SDK download, `lib/release/`) in a **private** repo.
3. In this repo set the variable `SDK_REPO` (`owner/private-repo`) and the secrets `SDK_REPO_TOKEN`,
   `DISCORD_APP_ID`, and for release signing `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
4. Push. GitHub Actions builds the APK. Without the SDK the app still builds and runs in a limited test mode.

## Notes
Unofficial. Not affiliated with Discord or Mojang. "Discord" is a trademark of Discord Inc. "Minecraft" is a
trademark of Mojang AB / Microsoft. The Discord Social SDK is used under Discord's Social SDK Terms and is not
part of this repository.

## License
MIT (this project's code). See [LICENSE](LICENSE).
