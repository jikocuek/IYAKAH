# PROGRESS — Horror Escape 3D (Android)

| Milestone | Status | Notes |
| --- | --- | --- |
| 1. Project structure & config | Done | Unique `applicationId`, Gradle deps pruned, adaptive launcher icon, custom typography (`Cinzel`, `Space Grotesk`, `IBM Plex Mono`). |
| 2. Player controller & camera | Done | Smooth inertia walk/sprint/crouch, head bob, sway, breathing, stamina, sliding collision, locker hiding. |
| 3. Hospital 3D environment | Done | 29x24 grid across 12+ sectors, 17 procedural textures, baked corner AO, props, decals, cracked glass, lighting. |
| 4. Flashlight & battery | Done | Real-time spotlight cone, Wide/Focus toggle, attenuation, battery drain, low-battery flicker, 7 battery pickups. |
| 5. Monster AI | Done | Articulated animated 3D creature, 7 states, A* pathfinding, LOS raycast, hearing, attack, and jumpscare. |
| 6. Inventory & interactions | Done | Contextual interact prompt, Gear/Files/Tapes inventory with inspect/use, 5 documents, 4 audio tapes, floorplan map. |
| 7. Objectives & puzzles | Done | 12 progressive missions, Keypad `4827`, Generator `110 kW`, Lab Reagent Synthesizer, 3 endings. |
| 8. Horror events & audio | Done | Non-repeating scripted scares + procedural stereo 3D `AudioTrack` synthesizer. |
| 9. Main menu & settings | Done | Live 3D Reception lobby menu, 18s real-time trailer flythrough, Credits, persistent DataStore settings. |
| 10. Save & load | Done | Room SQLite versioned + FNV-1a checksummed manual save & mission auto-checkpoints (Firebase declined by user). |
| 11. Godot Desktop CI | Skipped | Workspace is native Android Gradle (no Godot 4 engine/Windows/Linux exporters installed). |
| 12. Verification & tests | Done | Gradle compilation succeeded and `:app:testDebugUnitTest` passed (`ExampleUnitTest`, `ExampleRobolectricTest`, `HorrorEscapeSimulationTest`). Live visual rendering could not be verified here because no Android emulator or ADB is available in this environment. |
| 13. v1.1.0 Indonesian & landscape upgrade | Done | Full Indonesian localization, `sensorLandscape` + full immersive bars, `zychocuwek` branding & skippable studio intro, widescreen 2-pane UI redesign, 180° quick-turn, mini-compass, stealth/noise indicator, directional threat glow, active tape mini-player, quick-use P3K/Baterai chips, controls guide, dynamic FOV, and save/renderer fixes. |
| 14. GitHub Actions Universal APK CI | Done | Added and fixed `.github/workflows/build-apk.yml` (`checkout@v7`, `setup-java@v5` JDK 21, `setup-android@v4` with `platform-tools`, `platforms;android-37.0`, `build-tools;37.0.0` without legacy `tools`, `wrapper-validation@v6`, `setup-gradle@v6`, `upload-artifact@v7`, `download-artifact@v8`) for Universal Debug/Release APK builds, `apksigner` + ABI verification, SHA-256 checksums, and tagged GitHub Releases. |
