# Build instructions

GitHub Actions builds a debug APK on pushes to `main` or feature branches and on pull requests.

## Download a test build

1. Open the repository Actions tab.
2. Select the latest successful Android CI run for the branch you want to test.
3. Download the `black-halo-gaming-debug` artifact.
4. Extract the ZIP and install the APK on a test device.

This is a debug APK for device testing, not a Play Store release. Never commit private signing keys.

## Local build requirements

- JDK 17
- Android SDK Platform 35
- Gradle 8.9

Run `gradle assembleDebug`.

## Current limitations

- The app library lists launchable apps; it does not claim every listed app is a game.
- The app list is discovered asynchronously and cached for the current app session to keep navigation responsive.
- Gaming profiles are selectable in-app preferences only. They do not tune CPU/GPU clocks, alter ColorOS Trinity Engine, or apply system power settings.
- FPS, GPU load, and thermal readings are not fabricated.
