# Build instructions
GitHub Actions builds a debug APK on pushes to main or feature branches and on pull requests.
1. Open the repository Actions tab.
2. Select the Android CI run.
3. Download the black-halo-gaming-debug artifact after a successful build.
This is a debug APK for device testing, not a Play Store release. Never commit private signing keys.
Local requirements: JDK 17, Android SDK Platform 35, Gradle 8.9. Run gradle assembleDebug.
The initial game list contains launchable apps, not verified games. Profiles are informational. FPS, GPU load and thermal readings are not fabricated.