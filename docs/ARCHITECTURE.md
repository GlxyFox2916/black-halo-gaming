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
