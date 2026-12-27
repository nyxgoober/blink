# Blink

Shows your OpenCode session status as Discord Rich Presence from Android.

- `plugin/`: OpenCode plugin that posts status to `http://127.0.0.1:47800/state`
- `android/`: app that receives it and updates Discord
- `assets/status/`: status GIFs, loaded by Discord from a public URL

## Plugin

Copy or link `plugin/blink.ts` into your OpenCode plugins folder. OpenCode needs to run on the same phone as the app.

## Android app

1. Create an application in the Discord Developer Portal and enable the Social SDK.
2. Download the C++ SDK (1.10 or newer) and copy `discord_partner_sdk.aar` to `android/app/libs/`.
3. For local builds, add `discordAppId=...` and `gifsUrl=...` to `~/.gradle/gradle.properties`.
4. `gifsUrl` is the public raw URL of `assets/status`.
5. Open `android/` in Android Studio, then build and run.
6. Keep Discord installed and signed in, open Blink once, then use OpenCode.

## Build with GitHub Actions

1. Add a repository secret named `DISCORD_SDK_URL`: a private, direct download link to `discord_partner_sdk.aar`.
2. Go to Actions, choose **Build APK**, select **Run workflow**, and enter the app ID and GIF URL.
3. Download the `blink-apk` artifact.
