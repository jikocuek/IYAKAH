# point.md — Catatan Diskusi IYAKAH (Horror Escape 3D)

> File ini dicatat supaya diskusi bisa dilanjutkan di akun/chat lain. Tempel isinya di chat baru bersama zip proyek.

## Konteks proyek
- Game horor survival 3D native Android (Kotlin, Jetpack Compose + OpenGL ES 2.0), nama: **Horror Escape 3D — Ward IV**, dev: **jiko**.
- Orientasi landscape, UI Bahasa Indonesia, tema warna: VoidObsidian, ClinicalBone, EmergencyCrimson, TungstenAmber.
- Sumber: `IYAKAH-main_1.zip`. Layar UI ada di `app/src/main/java/com/example/ui/screens/`.

## Permintaan user (19 Des 2026)
1. Update animasi loading game supaya langsung terasa seperti **trailer**.
2. Perbaiki tampilan UI agar lebih rapi dan bagus, tidak berantakan.
3. Animasi harus **smooth**.
4. Preferensi: catat setiap poin diskusi di `point.md`, terutama sebelum limit token.

## Yang sudah dikerjakan
- **LoadingScreen.kt** ditulis ulang, gaya trailer sinematik, durasi 3,9 detik, satu timeline master:
  - letterbox bar masuk, hitam memudar ke scene 3D yang digelapkan, debu/abu melayang
  - kamera push-in pelan, judul sektor masuk dengan flicker proyektor + sapuan cahaya crimson
  - progress bar ala film timeline + counter `000%` + kedip REC, tip bertahan hidup, lalu dissolve ke gameplay
- **MainMenuScreen.kt**:
  - animasi infinite dipindah ke `graphicsLayer` (tidak recompose tiap frame)
  - entrance berurutan untuk judul dan item menu, nudge press pakai spring
  - layout `SpaceBetween` diperbaiki dengan `heightIn(min = maxHeight)`
  - bar trailer slide-in, progress trailer dihaluskan antar tick HUD
  - studio intro pakai `graphicsLayer`
- **GameHudScreen.kt**: pulse chip saving dan detak ikon hati dibaca di fase draw.
- **EndingScreen.kt**: vignette Game Over pindah ke `drawBehind`.
- **GameSimulation.kt + GameViewModel.kt**: flag `frozenForLoading`; dunia dibekukan selama loading agar monster tidak bergerak dan efek bangun (wakeFade) tampil setelah loading.
- **CHANGELOG.md**: entri v1.1.1.

## Akar masalah animasi patah-patah (temuan)
- Nilai `rememberInfiniteTransition` / `Animatable` dibaca di komposisi (`.alpha(x)`, `fillMaxWidth(x)`, `Brush` dengan nilai animasi), jadi seluruh layar recompose tiap frame di atas GLSurfaceView yang render terus-menerus.
- HUD di-publish 20 Hz dari renderer (`hudAccumSec >= 0.05f`).

## Belum diverifikasi / catatan
- Belum bisa kompilasi atau jalan di emulator di lingkungan ini (tanpa Gradle online / Android SDK). Kode sudah direview manual, **perlu build + uji di perangkat**.
- Jika ada error kompilasi, kemungkinan di `LoadingScreen.kt` (import, `Crossfade` modifier) atau `GameHudScreen.kt` (import `scale` kini tidak terpakai, hanya warning).

## Ide lanjutan
- Hubungkan loading ke tahap load aset nyata (progress asli), bukan timeline tetap.
- Musik/stinger khusus loading di `HorrorAudioEngine`.
- Rapikan layar lain (Inventory, Map, Puzzle, Settings) dengan pola yang sama.
- Tombol "ketuk untuk lewati" pada loading untuk pemain yang sering mengulang.
