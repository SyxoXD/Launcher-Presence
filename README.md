# PvP Presence

A small Android app that shows what you're doing in Minecraft on Discord. It works with **any** launcher
(Pojav, Zalith, Amethyst...) because the game and this app talk to each other over `127.0.0.1` on your phone.

```
Minecraft + PvP Presence mod  --(localhost, this phone only)-->  PvP Presence app  -->  Discord
```

## Status
- v0.1: the game -> app link works and the app shows what it receives (**test mode**).
- Publishing to Discord is **not implemented yet**. It needs the official Discord Social SDK, which cannot be
  redistributed, so it is added separately (see below).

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

## Adding the Discord part
Needs a Discord application with the Social SDK enabled and the SDK's Android package downloaded from the
Discord Developer Portal. Put its AAR in `app/libs/` (git-ignored) and implement `PresenceBackend`.

## Build
GitHub Actions builds the APK on every push. Locally: `gradle assembleDebug` (JDK 17, Android SDK 35).

## License
MIT
