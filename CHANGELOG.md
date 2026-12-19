# CHANGELOG

## v1.1.1 — 2026-12-19
- **Cinematic Trailer-Style Loading Screen:** Rebuilt `LoadingScreen` around one master timeline (3.9s): letterbox bars slide in, black fades into the darkened live 3D scene, drifting ash motes, slow camera push-in, chapter title slams in with projector flicker + crimson light sweep, film-timeline progress bar with `000%` counter and REC blink, survival tip, then a dissolve into gameplay.
- **Smoother Animations:** All infinite/entrance animations now read their values in `graphicsLayer`/`drawBehind` lambdas instead of composition (menu title breathing, REC dot, studio intro, saving chip, heartbeat icon, Game Over vignette), removing per-frame recomposition on top of the 3D viewport.
- **Tidier Main Menu:** Staggered slide-in of title and menu rows, smooth spring press nudge, fixed `SpaceBetween` layout inside the scroll container, trailer letterbox bars slide in and trailer progress bar is interpolated between HUD ticks.
- **Loading Safety:** The simulation is frozen while the loading screen is visible so the monster cannot act unseen and the wake-up fade plays after loading.

## v1.1.0 — 2026-12-18
- **Developer Branding (`jiko`):** Added skippable studio intro splash, main menu credit & watermark, trailer tag, pause signature, credits spotlight card, and ending screen footer.
- **Full Indonesian Localization:** Translated all UI strings, HUD labels, 12 missions, 13 sectors, items, 5 documents, 4 audio tapes, doors, hiding lockers, pickups, puzzles, prompts, subtitles, toasts, and accessibility descriptions into Indonesian.
- **Landscape-First Redesign:** Locked orientation to `sensorLandscape` with full immersive system bars and rebuilt the main menu, HUD, inventory, floorplan map, puzzles, pause menu, settings, controls guide, credits, documents, game over, and ending screens with zero-overlap widescreen 2-pane layouts.
- **Gameplay & Polish:** Added 180° quick-turn, contextual quick-use P3K/Baterai chips, top-center mini-compass with objective bearing & distance, stealth visibility indicator with 3-bar noise gauge, directional monster threat edge glow, active audio tape mini-player with stop control, auto-save pulse indicator, dynamic FOV, dedicated Controls Guide overlay, and settings toggles for mini-compass & film grain.
- **Bug Fixes & Optimization:** Prevented `loadSave()` from overwriting the checkpoint slot, preserved fastest `bestTimeSeconds` per ending, and eliminated per-frame particle matrix allocations in `HospitalRenderer`.
- **GitHub Actions CI (Universal APK):** Added `.github/workflows/build-apk.yml` using JDK 21, Gradle 9.3.1 (with wrapper fallback), and Android SDK 37 to run unit tests, build Universal Debug APK (and signed Universal Release APK + optional AAB when keystore secrets are configured), verify `apksigner` & bundled ABIs, emit SHA-256 checksums, and attach files to GitHub Releases on `v*` tags.

## v1.0.0 — 2026-12-18
- Initial playable native Android 3D release of **Horror Escape 3D — Ward IV**.
- Built real-time OpenGL ES 2.0 engine with per-pixel flashlight spotlight, 8 dynamic point lights, wet-floor specular sheen, fog, procedural textures, dust particles, and Compose post-processing.
- Implemented all 12 hospital sectors, 12 sequential missions, 7-state A* monster AI, hiding lockers, scripted horror events, 3 interactive puzzles, 3 endings, inventory/evidence viewer, and fog-of-war blueprint map.
- Added real-time procedural stereo 3D audio synthesizer, live 3D main menu, Watch Trailer sequence, Room checksummed saves/checkpoints, and DataStore settings.
