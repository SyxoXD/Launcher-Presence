# PvP Presence

A small Android app that shows what you're doing in Minecraft on Discord. It works with **any** launcher
(Pojav, Zalith, Amethyst...) because the game and this app talk to each other over `127.0.0.1` on your phone.

```
Minecraft + PvP Presence mod  --(localhost, this phone only)-->  PvP Presence app  -->  Discord
```

## Status
- The game -> app link works (shown on the app's screen).
- Publishing to Discord uses Discord's official Social SDK with a normal Discord login (OAuth). It is **untested**.
  Without the SDK files the app still builds and runs in test mode.

## Use
1. Install the APK (from Releases or the Actions artifact).
2. Open the app, tap **Start**, allow notifications.
3. In Minecraft run `/pvppresence` and turn on **Send status**.
4. The app's screen shows your current status within a few seconds.

## Privacy
- Off by default in the mod. Nothing is sent unless you turn it on.
- Data only goes to `127.0.0.1` (your own phone). The server address is only included if you also turn on
  **Share server IP**.

## Launcher name and logo
The mod guesses which launcher started the game and sends an id (`pojav`, `zalith`, `amethyst`, `fcl` or `unknown`). Discord can only show images you upload yourself: in your application's page in the Developer Portal, add art assets named exactly `pojav`, `zalith`, `amethyst`, `fcl` and `unknown`.

## Enabling Discord (one-time setup)
1. Discord Developer Portal -> your application:
   - OAuth2: turn on **Public Client** and add the redirect `discord-YOUR_APP_ID:/authorize/callback`.
   - Discord Social SDK: enable it and download the SDK (this project was written against 1.11.25595).
2. Put `lib/release/discord_partner_sdk.aar` from that download into a **private** GitHub repo you own
   (Discord does not allow publishing the SDK). Never commit it to this public repo.
3. In this repo set: variable `SDK_REPO` (owner/private-repo), variable `DISCORD_APP_ID`, and secret
   `SDK_REPO_TOKEN` (a token with read access to the private repo).
4. Push. The workflow extracts the SDK, builds the native bridge, and produces the APK.
5. In the app tap **Log in with Discord**. Presence only appears while the relay is running and Discord is connected.

## Build
GitHub Actions builds the APK on every push. Locally: `gradle assembleDebug` (JDK 17, Android SDK 35).

## License
MIT
