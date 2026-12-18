# Horror Escape 3D — Ward IV (Android Edition)

A complete, playable first-person 3D survival horror game built natively for Android using **Kotlin**, **Jetpack Compose**, and **OpenGL ES 2.0**.

> **Platform Note:** This workspace targets native Android builds (APK/AAB via Gradle) rather than Godot 4 Windows/Linux desktop executables. All core gameplay systems, rendering, 3D environment, AI, puzzles, spatial audio, UI, and save/load mechanics from the master design are implemented natively for Android without requiring external 3D asset packs or Godot runtime binaries.

## Key Features
- **Real-Time OpenGL ES 2.0 3D Engine:** Per-pixel lighting with a dynamic handheld flashlight spotlight (wide & focused beam), up to 8 active flickering fluorescent / emergency red / tungsten point lights, wet-floor specular reflections, baked vertex corner ambient occlusion, exponential tension fog, procedural textures, floating dust particles, and Compose post-processing (film grain, vignette, heartbeat/damage pulse, chromatic edge fringe, locker vent slats).
- **12 Connected Hospital Sectors:** Patient Rooms (104 & 101), Main Hallway, Reception Lobby, Nurse Station, Emergency Dept., Operation Theater, Storage Room, Generator Room, Medical Laboratory (+ Inner Vault), Basement, Underground Tunnel, and Final Exit — connected with stealth flanking loops and observation glass windows.
- **12-Mission Campaign & 3 Endings:** Full progression from waking up in Room 104 to escaping St. Jude Memorial (`The Truth Revealed`, `Silent Witness`, and `Escaped Alone`).
- **7-State Stalking Monster AI:** `IDLE`, `PATROL`, `INVESTIGATE`, `SEARCH`, `CHASE`, `ATTACK`, and `RETURN`, driven by A* grid pathfinding, line-of-sight raycasting, flashlight/crouch visibility scaling, footstep/door hearing, locker hiding, and a synchronized jumpscare.
- **Interactive Puzzles & Evidence:** Generator Keypad (`4827`), `110 kW` Breaker Load Panel, Laboratory Reagent Synthesizer (`CRYO-4 -> SALINE-B -> NEUTRAL-9`), 5 readable documents (including Subject Zero's X-ray dossier), and 4 playable audio tapes with subtitles.
- **Procedural 3D Spatial Audio:** Real-time stereo PCM synthesizer (`AudioTrack`) with distance attenuation and directional panning for hospital ambience, electrical buzz, adaptive chase dissonance, heartbeat, monster breathing, and 18+ sound effects.
- **Cinematic Main Menu & Watch Trailer:** Live animated 3D Reception Lobby menu with `PLAY`, `CONTINUE`, `WATCH TRAILER`, `SETTINGS`, `CREDITS`, and `QUIT`.
- **Local Persistence:** Versioned, FNV-1a checksum-validated manual saves, auto-checkpoints, and unlocked endings in **Room SQLite**; persistent graphics, sensitivity, brightness, audio, and accessibility settings in **DataStore Preferences**.

## Controls
- **Left Virtual Joystick:** Move & strafe (push far forward or hold Sprint to run).
- **Right Screen Drag:** Smooth first-person camera look with inertia.
- **Action Buttons:** Toggle Flashlight, switch Wide/Focus beam, Crouch (stealth), Sprint, 180° Quick-Turn, and contextual Interact / Hide.

## Build APK Universal (GitHub Actions)
Workflow otomatis tersedia di `.github/workflows/build-apk.yml` (berjalan pada `push` ke `main`/`master`, tag `v*`, `pull_request`, atau manual lewat **Run workflow**).
- **Universal APK:** Proyek tidak membatasi `abiFilters` atau `splits.abi`, sehingga APK yang dihasilkan mendukung seluruh arsitektur (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`) dan seluruh kepadatan layar dalam satu file.
- **Tanpa Secret (Mode `auto` / `debug`):** Langsung membangun `HorrorEscape3D-v<versi>-universal-debug.apk` menggunakan `debug.keystore.base64` (atau keystore debug sementara jika tidak ada) yang siap dipasang di perangkat Android.
- **Dengan Secret Release (Opsional):** Tambahkan 3 GitHub Actions Secrets berikut (dengan `keyAlias` = `upload`) agar `HorrorEscape3D-v<versi>-universal-release.apk` bertanda tangan ikut dibangun otomatis:
  - `KEYSTORE_BASE64` — isi file `.jks` dalam format Base64.
  - `STORE_PASSWORD` — kata sandi keystore.
  - `KEY_PASSWORD` — kata sandi key `upload`.

