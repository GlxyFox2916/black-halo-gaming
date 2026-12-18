# Black Halo Gaming

**A Black Halo Society production**  
*Different Minds. One Vision.*

Black Halo Gaming is an Android gaming companion designed around a dark, cinematic Black Halo Society identity: obsidian black, graphite, metallic silver, and white, with a restrained monochrome palette.

## Initial target device
- OPPO A78 4G (CPH2565)
- Qualcomm Snapdragon 680 / Adreno 610
- 8 GB RAM
- Android 15 / ColorOS 15
- OPPO Trinity Engine (existing OEM functionality; integration is exploratory)

## Project goals
1. A distinctive, accessible gaming dashboard.
2. A local game library and launcher.
3. Honest device and battery information using supported Android APIs.
4. User-configurable gaming profiles and shortcuts.
5. Carefully scoped interoperability with supported ColorOS features.

## Technical direction
- Native Android application using Kotlin.
- Jetpack Compose for the interface.
- Modular architecture, starting with a single installable app module and extracting modules when justified.
- GitHub Actions for reproducible cloud builds.
- Minimum Android version and dependency versions will be selected after the first build matrix is validated.

## Important boundaries
- This app will not claim to control CPU/GPU clocks, thermal policy, memory scheduling, or Trinity Engine internals unless a documented, supported interface makes that possible.
- Metrics will be labelled according to their actual source and availability; unavailable values will not be fabricated.
- The original OPPO Game Assistant and system software will remain untouched.
- No root access, bootloader unlocking, firmware replacement, or privileged system modification is required for the initial releases.
- Never commit signing keys, passwords, API tokens, or machine-specific SDK configuration.

## Development status
**Current development milestone:** v1.1.0 — dashboard customisation and app preferences.  
**Stable baseline:** v1.0.0 — first stable release.  
**Core baseline:** v0.5.0 — session timer and Android-reported device diagnostics.

See [Architecture](docs/ARCHITECTURE.md) and [Device profile](docs/DEVICE_PROFILE.md).

## License
MIT. Third-party dependencies and assets retain their own licenses; see their respective notices before redistribution.


## v1.0.0 stable release

The first stable release consolidates the core companion features:
- Home dashboard with a manually controlled session timer and local session summaries.
- Launchable-app library with search, filters, favourites, recent-launch ordering, and Android App info shortcuts.
- Device information sourced from public Android APIs.
- Informational gaming preference profiles and user-invoked Android settings shortcuts.
- Recoverable library loading errors and guarded app-launch handling.

### Release validation

- [ ] Android CI completes successfully and publishes the debug APK artifact.
- [ ] Install the APK over the previous version on the OPPO A78 4G.
- [ ] Confirm Home, Games, Device, Profiles, and Tools open.
- [ ] Confirm app search, filters, favourites, and recent-launch ordering.
- [ ] Start and stop a session; confirm its duration is saved.
- [ ] Confirm diagnostics show values or clearly report unavailable readings.
- [ ] Confirm settings shortcuts open Android settings and leave decisions to the user.

The GitHub Actions artifact is a debug build for testing, not a Play Store-signed production package.


## v1.1.0 development

- Adds a Settings destination with persistent dashboard preferences.
- Allows the user to hide the Home device snapshot.
- Adds a compact Home dashboard spacing option.
- Adds a launchable-app library snapshot to Home.
- Keeps preferences local and avoids new permissions or background services.


## v1.2.0 — per-app profile preferences

- Each launchable app row includes a compact profile selector that cycles through Balanced, Battery-conscious, and Immersive.
- Per-app selections are stored locally in the existing private SharedPreferences store and persist across restarts.
- A missing per-app selection defaults to Balanced.
- These are descriptive preferences only; they do not apply Android system settings or modify CPU/GPU behaviour.
- No new permissions or background services are introduced.


## v1.3.0 — dated session history

- Session records now retain their start timestamp and duration, with the most recent 20 completed manual sessions available for insights.
- Home shows dates and times for newly recorded sessions, plus total, average, and longest duration across the retained history.
- Existing v1.2 session-duration records are migrated and preserved; their original dates are shown as unavailable because earlier versions did not store timestamps.
- Session tracking remains user-started and local. It does not detect foreground games or claim game-specific play time.


## v1.4.0 — persistent library sorting

- Adds Name A–Z, Name Z–A, and Recently launched sorting options to the app library.
- Keeps favourites prioritised within the selected sort order.
- Remembers the selected sort preference locally across app restarts.
- Sorting is applied to the current search and category filter; it does not change installed apps or launch history.
- No additional permissions or background services are introduced.
