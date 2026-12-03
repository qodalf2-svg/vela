# Velamare

Clean-sheet Android music player built with **Kotlin**, **Jetpack Compose**, **AndroidX Media3 (ExoPlayer)**, **Ktor**, and **Coil 3**.

## Stage 1 Architecture
- **UI**: Approved Velamare Obsidian Home, Floating Glassy Wave Pill Navigation Bar, and 3 Genre-Adaptive Players (Mellow Folk, Romance, R&B).
- **Audio Engine**: `VelamarePlaybackService` (`MediaSessionService` + `ExoPlayer`) with background playback, lockscreen media controls, queue, shuffle, repeat, and live position tracking.
- **Modular Sources**:
  - `InnerTubeMusicSource` — isolated YouTube Music search & stream resolver.
  - `LocalMediaSource` — Android `MediaStore` offline device audio scanner.
  - `LrclibLyricsSource` — synced LRC lyrics provider.
- **CI/CD**: Automated APK builds & GitHub Releases publishing via `.github/workflows/build-velamare-apk.yml`.
