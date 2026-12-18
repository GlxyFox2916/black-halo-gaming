# Architecture

## Product shape
Black Halo Gaming is an independent companion application, not a replacement for ColorOS or OPPO's privileged gaming services.

## Initial application layers
- **Presentation:** Jetpack Compose screens, navigation, theme, and reusable components.
- **Game library:** Installed-game discovery using Android package visibility rules and user-granted access where required.
- **Device information:** Battery, memory, and supported system information with clear source labels.
- **Profiles:** User preferences and per-game shortcuts. Profiles initially change only settings the app is permitted to control.
- **OEM interoperability:** Optional adapters for documented Android or OPPO interfaces. Unsupported or undocumented controls remain unavailable.

## Design system
- Obsidian black and graphite surfaces.
- Metallic silver typography and dividers.
- Restrained crimson for selected states and important actions.
- Eclipse / halo motif; cinematic but legible.
- Avoid excessive glow, clutter, and fake performance gauges.
- Brand line: **Different Minds. One Vision.**

## Engineering principles
1. Prefer public Android SDK APIs.
2. Keep optional OEM integration isolated from core features.
3. Handle permission denial and unsupported metrics gracefully.
4. Do not use misleading performance claims.
5. Keep the first release small and testable on the OPPO A78 4G.
6. Add modules only when they provide a real separation of responsibility.

## Initial screens
- Home dashboard
- Game library
- Per-game profile
- Device information
- Settings and about

## Build strategy
Use a Gradle Kotlin DSL Android project and GitHub Actions for cloud builds. The Android project root must contain the Gradle settings file and wrapper. Keep machine-specific Android SDK configuration out of version control.


## Gaming toolkit (v0.4)

The toolkit adds shortcuts to Android's battery, display, Do Not Disturb, and app-details settings. These shortcuts always hand control to the user and do not silently change system settings.

The device screen reports:
- Android-visible processor count (available to the app process; not CPU frequency or utilization).
- Android thermal status when the public PowerManager API is supported.
- Battery temperature when the battery broadcast exposes it.
- Existing battery and memory information.

### Performance-control boundary

A regular third-party app runs inside Android's application sandbox. It cannot inspect another game's private process metrics, force CPU/GPU frequencies, change voltage, override thermal protection, or modify OPPO Trinity Engine internals. The app must not request root, exploit hidden interfaces, or claim that a UI preset is a hardware boost.

Future work should prioritize user-visible, supported features: game-specific launch profiles, session tools, app shortcuts, clear device diagnostics, and optional integration with documented OEM APIs if OPPO publishes them.


## Gaming session center (v0.5)

The Home dashboard includes an explicitly user-started session timer. The start timestamp and most recently completed duration are stored locally with app preferences, so an active session can be reconstructed after the app is closed and reopened. Session timing is elapsed wall-clock time; it does not claim to detect which game is foregrounded or to measure game performance.

The device screen reports Android-visible available processor count, battery temperature when exposed by the battery broadcast, Android thermal status on supported versions, total memory, and currently available system memory. These readings are labelled as device/app-visible information, not per-game CPU/GPU telemetry.


## Navigation and layout refinement (v0.6)

The five primary destinations use compact symbolic navigation marks with persistent text labels. Home, Device, Profiles, and Tools content are vertically scrollable so smaller phone screens can reach every control and diagnostic row. The Games library retains its own lazy list and search layout to avoid nesting a second scrolling container around the app list. The interface remains monochrome and uses standard Material 3 navigation components.


## App library organisation (v0.7)

The library can be filtered to show all launchable apps, downloaded apps, system apps, or user favourites. A recently launched sort option uses the locally stored launch history. Search applies within the selected filter, and the library labels system entries while continuing to describe its contents accurately as launchable apps rather than claiming every entry is a game. No new permissions or privileged package access are introduced.


## Session insights and app-level tools (v0.8)

The Home session center summarizes the five most recent completed sessions stored locally: combined duration, average duration, and longest duration. These are summaries of manually started and stopped timers, not detected foreground-game time.

Each launchable app entry offers an Android App info shortcut through the public application-details settings action. The user remains in control of reviewing permissions, storage, and other app settings. No permissions are changed automatically and no storage usage is inferred.

The app library continues to provide search, category filters, favourites, and recent-launch ordering. All session history and favourites remain local to the device.


## Stability and recovery (v0.9)

App-library discovery runs off the main thread. If discovery fails, the library presents a recoverable error state and a user-triggered retry instead of remaining on an indefinite loading indicator. App launch failures are contained; a package is added to recent-launch history only after Android accepts the launch request. These changes improve failure handling without adding permissions or background monitoring.


## Stable release baseline (v1.0.0)

Version 1.0.0 establishes the first supported feature baseline: dashboard and local session tracking, app discovery and organisation, public-API device diagnostics, informational profiles, Android settings shortcuts, and recoverable library/launch errors.

Release validation is performed on the target OPPO A78 4G after the CI build succeeds. The CI artifact is a debug APK intended for direct testing. A separately managed release-signing process is required before any production-store distribution.



## Dashboard preferences (v1.1.0)

Dashboard display preferences are stored in the existing private SharedPreferences file. Users can hide the Home device snapshot and reduce Home section spacing. The Home library snapshot counts discovered launchable apps; it does not claim that every entry is a game. No additional Android permissions or background services are introduced.


## Per-app profile preferences (v1.2.0)

Each launchable package can store one of the existing `GamingProfile` values in private SharedPreferences. The library exposes a compact cycle control per row. The selected value is a user preference label only; no system setting is changed and no performance effect is implied. Unknown or malformed stored values are ignored safely, and missing values default to Balanced.


## Dated session history (v1.3.0)

Completed manual sessions are stored as start-time and duration pairs in the existing private preferences store. The app retains up to 20 recent records and derives total, average, and longest duration from that set. Legacy duration-only entries are migrated with a zero timestamp so they remain visible as earlier sessions without inventing dates. No foreground-app monitoring, additional permission, or background service is added.


## Persistent app-library sorting (v1.4.0)

The app library supports alphabetical ascending/descending and recently launched ordering. The selected sort mode is persisted in private SharedPreferences. Favourites remain prioritised, and the selected order is applied after search and category filtering. No package management or additional permission is involved.
