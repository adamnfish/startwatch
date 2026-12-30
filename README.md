# Startwatch

An Android app for running several stopwatches at once, each with its own label.

- Start a stopwatch with one tap, with or without a label
- Pause, resume, lap and clear each stopwatch independently
- Save the names you use often, and start them with one tap
- See the time on every stopwatch in one notification, and pause or resume from there
- Stopwatches keep time when the app is closed and across restarts

Startwatch doesn't run in the background. It records when each stopwatch started, and works out
the time when there is something to show.

Requires Android 13 or newer.

## Install

Download the APK from the [latest release](https://github.com/adamnfish/startwatch/releases/latest)
and open it on your phone.

## Development

[mise](https://mise.jdx.dev) provides Java, and keeps the Android SDK and Gradle's caches in
`.android/` inside the project.

1. Run `mise trust && mise install`.
2. On ARM Linux only, run `mise exec -- scripts/setup-arm-linux`.
3. Read the [Android SDK licence](https://developer.android.com/studio/terms). To accept it, use
   `sdkmanager --licenses`, or copy the `licenses` folder from an SDK where you already have.
4. Run `mise run build`. The first build downloads the parts of the SDK it needs.

`mise run install-app` installs a debug build on a connected device. It has its own app ID, so it can
sit alongside the released app.

### Screenshots

CI runs `ScreenshotTest` on an emulator. It drives the app and the system's notification shade,
and uploads the results as the `screenshots` artifact of each run, for reviewing design changes.
With a device connected, `./gradlew connectedDebugAndroidTest` does the same locally. This clears
the debug app's data.

### Releases

Push a version tag to publish a signed APK to GitHub Releases:

```sh
git tag v1.2.3
git push origin v1.2.3
```

To rehearse a release without publishing, run the Release workflow by hand.
