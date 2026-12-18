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
**Current development milestone:** v0.9.0 — stability, library recovery, and launch error handling.  
**Previous milestone:** v0.8.0 — session insights and app-level library tools.  
**Core baseline:** v0.5.0 — session timer and Android-reported device diagnostics.

See [Architecture](docs/ARCHITECTURE.md) and [Device profile](docs/DEVICE_PROFILE.md).

## License
MIT. Third-party dependencies and assets retain their own licenses; see their respective notices before redistribution.
