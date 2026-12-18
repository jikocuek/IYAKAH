package com.example.game.model

object ItemIds {
    const val FLASHLIGHT = "flashlight"
    const val BATTERY = "battery"
    const val MEDKIT = "medkit"
    const val NURSE_KEY = "nurse_key"
    const val LAB_KEYCARD = "lab_keycard"
    const val BASEMENT_KEY = "basement_key"
    const val BLACKBOX_DRIVE = "blackbox_drive"
    const val DOC_PATIENT_01 = "doc_patient_01"
    const val DOC_NURSE_LOG = "doc_nurse_log"
    const val DOC_LAB_NOTES = "doc_lab_notes"
    const val DOC_SUBJECT_ZERO = "doc_subject_zero"
    const val DOC_BASEMENT_MEMO = "doc_basement_memo"
    const val TAPE_01 = "tape_01"
    const val TAPE_02 = "tape_02"
    const val TAPE_03 = "tape_03"
    const val TAPE_04 = "tape_04"
}

object DoorIds {
    const val ROOM_104 = "door_104"
    const val ROOM_101 = "door_101"
    const val NURSE_STATION = "door_nurse"
    const val EMERGENCY = "door_er"
    const val OR_FROM_ER = "door_or_er"
    const val OR_FROM_HALL = "door_or_hall"
    const val RECEPTION_WEST = "door_rec_w"
    const val RECEPTION_TO_STORAGE = "door_rec_stor"
    const val STORAGE_NORTH = "door_stor_n"
    const val STORAGE_SOUTH = "door_stor_s"
    const val GENERATOR = "door_gen"
    const val LAB_NORTH = "door_lab_n"
    const val LAB_WEST = "door_lab_w"
    const val LAB_VAULT = "door_vault"
    const val BASEMENT = "door_basement"
    const val TUNNEL = "door_tunnel"
}

object HospitalLore {

    const val GENERATOR_KEYPAD_CODE = "4827"
    val GENERATOR_BREAKERS_KW = listOf(15, 25, 35, 45, 50)
    const val GENERATOR_TARGET_KW = 110
    val LAB_REAGENT_SOLUTION = listOf("CRYO-4", "SALINE-B", "NEUTRAL-9")

    val items: Map<String, ItemDef> = listOf(
        ItemDef(ItemIds.FLASHLIGHT, "Senter Taktis", ItemCategory.GEAR, "Senter logam berat yang ditemukan di samping Ranjang 104. Dapat diubah antara sorotan lebar dan fokus jarak jauh. Mode fokus menguras baterai lebih cepat."),
        ItemDef(ItemIds.BATTERY, "Baterai Litium", ItemCategory.CONSUMABLE, "Baterai cadangan industri dari stok darurat rumah sakit. Memulihkan 45% daya senter.", stackable = true),
        ItemDef(ItemIds.MEDKIT, "Kotak P3K Trauma", ItemCategory.CONSUMABLE, "Perban steril, bubuk pembeku darah, dan ampul antiseptik. Memulihkan 60 poin darah.", stackable = true),
        ItemDef(ItemIds.NURSE_KEY, "Kunci Pos Perawat", ItemCategory.KEY, "Kunci kuningan kusam bertanda 'BANGSAL IV — MEJA'. Membuka pintu Pos Perawat di sisi utara Lorong Utama."),
        ItemDef(ItemIds.LAB_KEYCARD, "Kartu Akses Lab", ItemCategory.KEY, "Kartu magnetik bernoda darah milik dr. H. Vance (Level 3). Membuka pintu baja Laboratorium Medis."),
        ItemDef(ItemIds.BASEMENT_KEY, "Kunci Ruang Bawah Tanah", ItemCategory.KEY, "Kunci besi berat bergerigi yang diambil dari brankas Laboratorium. Membuka akses menuju Ruang Bawah Tanah di koridor selatan."),
        ItemDef(ItemIds.BLACKBOX_DRIVE, "Drive Blackbox Lazarus", ItemCategory.QUEST, "Drive telemetri terenkripsi berwarna kuning yang menyimpan seluruh log uji coba dan rekaman Proyek Lazarus. Dapat disiarkan melalui pemancar di Pintu Darurat."),
        ItemDef(ItemIds.DOC_PATIENT_01, "Laporan Pasien #01", ItemCategory.DOCUMENT, "Catatan penerimaan pasien serta memo kode darurat dari Pos Perawat."),
        ItemDef(ItemIds.DOC_NURSE_LOG, "Catatan Sobek Kamar 101", ItemCategory.DOCUMENT, "Peringatan tulisan tangan gemetar yang terselip di dalam Kamar Pasien 101."),
        ItemDef(ItemIds.DOC_LAB_NOTES, "Lembar Sintesis Reagen", ItemCategory.DOCUMENT, "Rumus kimia bernoda yang merinci urutan pasti untuk membuka segel Brankas Lab."),
        ItemDef(ItemIds.DOC_SUBJECT_ZERO, "Berkas Proyek Lazarus", ItemCategory.DOCUMENT, "Foto rontgen rahasia dan laporan penahanan terakhir mengenai Subjek Nol."),
        ItemDef(ItemIds.DOC_BASEMENT_MEMO, "Perintah Evakuasi 09", ItemCategory.DOCUMENT, "Surat perintah penyegelan darurat yang tertempel dekat pipa pembuangan bawah tanah."),
        ItemDef(ItemIds.TAPE_01, "Kaset 01 — Malam Triase", ItemCategory.TAPE, "Kaset mikro yang tertinggal di troli Unit Gawat Darurat."),
        ItemDef(ItemIds.TAPE_02, "Kaset 02 — Catatan Operasi", ItemCategory.TAPE, "Rekaman bedah terakhir milik dr. Vance dari Ruang Operasi."),
        ItemDef(ItemIds.TAPE_03, "Kaset 03 — Kunci Gudang", ItemCategory.TAPE, "Rekaman teknisi perawatan dari dalam Gudang Logistik."),
        ItemDef(ItemIds.TAPE_04, "Kaset 04 — Tingkat Bawah", ItemCategory.TAPE, "Kaset panggilan darurat yang rusak, ditemukan di dekat pipa Ruang Bawah Tanah."),
    ).associateBy { it.id }

    val documents: Map<String, DocumentDef> = listOf(
        DocumentDef(
            id = ItemIds.DOC_PATIENT_01,
            title = "LAPORAN PASIEN #01",
            subtitle = "RSU ST. JUDE MEMORIAL • BANGSAL IV • 14 OKT",
            body = """
                PASIEN: [DISENSOR — RANJANG 00]
                DOKTER PENANGGUNG JAWAB: dr. H. Vance

                Pukul 02.14, subjek mengalami pemanjangan tulang ekstrem, hilangnya seluruh refleks pupil, serta kepekaan akut terhadap cahaya neon. Tali pengikat putus sebelum efek obat bius habis.

                Saat pemutus arus padam di seluruh Bangsal IV, kunci magnetik Ruang Operasi otomatis terkunci dengan Kartu Akses Lab Level 3 milik dr. Vance masih tertinggal di dalam.

                KODE DARURAT PERAWATAN:
                Kode keypad Ruang Generator diatur ulang ke:  4 - 8 - 2 - 7
                Target beban agar relai tetap stabil: tepat 110 kW.

                JANGAN nyalakan generator kecuali kamu siap berlari. Dengungannya akan membangunkannya.
            """.trimIndent(),
        ),
        DocumentDef(
            id = ItemIds.DOC_NURSE_LOG,
            title = "CATATAN SOBEK — KAMAR 101",
            subtitle = "DITEMUKAN DI RANJANG PASIEN",
            body = """
                Jika kamu terbangun setelah listrik padam, tetaplah tenang.

                Makhluk itu berburu mengikuti sorot senter dan suara langkah berlari.
                Berjongkoklah saat melintasi persimpangan. Matikan sentermu jika mendengar napas berat yang terengah-engah.
                Loker besi tinggi berkarat di ruang-ruang samping masih bisa dikunci dari dalam—asal jangan sampai ia melihatmu masuk.

                Aku menjatuhkan kunci Pos Perawat di dekat Lobi Resepsionis saat ia menyeret sesuatu melewati kursi roda.
            """.trimIndent(),
        ),
        DocumentDef(
            id = ItemIds.DOC_LAB_NOTES,
            title = "LEMBAR SINTESIS REAGEN",
            subtitle = "PROTOKOL BIO-PENAHANAN C-4",
            body = """
                SEGEL KIMIA BRANKAS — PEMBERSIHAN DARURAT:

                Untuk membuka Brankas Penahanan Dalam tanpa memicu ledakan termal, masukkan tiga senyawa ke alat sintesis sesuai urutan ketat berikut:

                  1. CRYO-4    (turunkan suhu ruang di bawah nol)
                  2. SALINE-B  (encerkan resin reaktif)
                  3. NEUTRAL-9 (netralkan segel magnetik)

                PERINGATAN: JANGAN PERNAH memasukkan ETHER-7. Campuran akan langsung dibilas paksa.
                CATATAN: Pembukaan segel akan membunyikan alarm singkat. Segera bersembunyi atau menjauh dari koridor.
            """.trimIndent(),
        ),
        DocumentDef(
            id = ItemIds.DOC_SUBJECT_ZERO,
            title = "PROYEK LAZARUS — SUBJEK NOL",
            subtitle = "RAHASIA NEGARA • AKSES TERBATAS",
            hasXrayImage = true,
            body = """
                SPESIMEN: Subjek Nol (mantan relawan Bangsal IV #00)
                STATUS: PENAHANAN JEBOL

                Serum LX-9 dirancang untuk memicu regenerasi sel cepat pascatrauma fatal. Namun tulang dan jaringan ikat terus tumbuh tanpa sinyal penghenti dari saraf.

                Hasil rontgen terlampir menunjukkan pelebaran rongga dada tidak wajar dan pemanjangan sendi lengan dalam 36 jam setelah infus. Fotofobia memicu agresi predator; spesimen tidak dapat melihat mangsa diam dalam kegelapan total di luar jarak delapan meter.

                Arahan dewan: segel Bangsal IV, putus listrik kota, hapus seluruh arsip uji coba. Salinan cadangan dipindahkan ke terminal Blackbox di Ruang Bawah Tanah.
            """.trimIndent(),
        ),
        DocumentDef(
            id = ItemIds.DOC_BASEMENT_MEMO,
            title = "PERINTAH EVAKUASI 09",
            subtitle = "PERAWATAN TINGKAT BAWAH",
            body = """
                Pintu utama lobi telah dilas rapat dari arah jalan raya pukul 04.00.

                Hanya pintu baja barat di ujung Terowongan Bawah Tanah yang mengarah keluar pagar pembatas.
                dr. Vance menyembunyikan Drive Blackbox Lazarus yang terenkripsi tepat di Ruang Bawah Tanah sebelum kabur ke arah terowongan.

                Bawa ke pemancar Pintu Darurat jika kamu ingin dunia tahu apa yang mereka lakukan—atau kubur selamanya dan selamatkan dirimu.
            """.trimIndent(),
        ),
    ).associateBy { it.id }

    val tapes: Map<String, AudioTapeDef> = listOf(
        AudioTapeDef(
            id = ItemIds.TAPE_01,
            title = "KASET 01 — MALAM TRIASE",
            recordedDate = "14 OKT • 02.29",
            transcript = listOf(
                AudioTapeLine("PRW. K. ALVAREZ", "Ruang triase sudah hancur. Sesuatu melempar rak bedah di dalam gelap.", 4.2f),
                AudioTapeLine("PRW. K. ALVAREZ", "Setiap kali lampu neon berkedip, ia sudah tiga meter lebih dekat—", 4.0f),
                AudioTapeLine("STATIS", "[Derit logam keras, langkah panik tergesa, rekaman terputus]", 3.2f),
            ),
        ),
        AudioTapeDef(
            id = ItemIds.TAPE_02,
            title = "KASET 02 — CATATAN OPERASI",
            recordedDate = "14 OKT • 03.02",
            transcript = listOf(
                AudioTapeLine("DR. H. VANCE", "Serumnya tidak menyelamatkannya. Itu mengosongkannya dan mengajarinya mendengar.", 4.5f),
                AudioTapeLine("DR. H. VANCE", "Kukunci Brankas Lab di balik segel reagen. Kunci ruang bawah tanah ada di dalam.", 4.2f),
                AudioTapeLine("DR. H. VANCE", "Tuhan ampuni kami. Kacanya mulai retak—", 3.2f),
            ),
        ),
        AudioTapeDef(
            id = ItemIds.TAPE_03,
            title = "KASET 03 — KUNCI GUDANG",
            recordedDate = "14 OKT • 03.18",
            transcript = listOf(
                AudioTapeLine("TEK. M. SATO", "Kutinggalkan baterai cadangan di rak. Generator tak mau menyala kecuali total sakelar tepat seratus sepuluh kilowatt.", 5.0f),
                AudioTapeLine("TEK. M. SATO", "Aku bisa mendengarnya mencakar keypad tepat di luar pintu baja…", 3.8f),
            ),
        ),
        AudioTapeDef(
            id = ItemIds.TAPE_04,
            title = "KASET 04 — TINGKAT BAWAH",
            recordedDate = "14 OKT • 03.51",
            transcript = listOf(
                AudioTapeLine("TAK DIKENAL", "Terowongan ini berbau karat dan hujan. Satu tarikan lari lurus menuju pintu baja barat.", 4.4f),
                AudioTapeLine("TAK DIKENAL", "Jaga Blackbox itu. Jangan biarkan St. Jude menutupi semua ini.", 3.8f),
            ),
        ),
    ).associateBy { it.id }

    fun buildMissions(cell: Float): List<MissionDef> = listOf(
        MissionDef(1, "Terbangun", "Pulihkan kesadaranmu di dalam Kamar Pasien 104.", 2.5f * cell, 2.5f * cell),
        MissionDef(2, "Temukan Senter", "Ambil senter taktis dari meja nakas di Kamar 104.", 3.6f * cell, 1.8f * cell),
        MissionDef(3, "Kunci Pos Perawat", "Cari Kunci Pos Perawat di Lobi Resepsionis sebelah selatan Lorong Utama.", 2.85f * cell, 11.15f * cell),
        MissionDef(4, "Laporan Pasien Pertama", "Buka Pos Perawat dan baca Laporan Pasien #01.", 14.0f * cell, 2.2f * cell),
        MissionDef(5, "Pulihkan Listrik", "Buka Ruang Generator (kode 4827) dan atur beban sakelar hingga tepat 110 kW.", 4.0f * cell, 17.5f * cell),
        MissionDef(6, "Cari Kartu Akses", "Listrik membuka Ruang Operasi. Ambil Kartu Akses Lab milik dr. Vance.", 26.0f * cell, 2.5f * cell),
        MissionDef(7, "Pecahkan Teka-teki Lab", "Masuk ke Laboratorium Medis dan jalankan Alat Sintesis Reagen.", 20.5f * cell, 11.2f * cell),
        MissionDef(8, "Hindari Monster", "Alarm menarik Subjek Nol! Sembunyi di loker atau menjauh hingga sirene reda.", 14.5f * cell, 11.5f * cell),
        MissionDef(9, "Eksperimen Rahasia", "Masuki Brankas Lab dan periksa Berkas Proyek Lazarus serta Kunci Bawah Tanah.", 25.8f * cell, 11.5f * cell),
        MissionDef(10, "Buka Bawah Tanah", "Menuju koridor selatan dan buka pintu baja Ruang Bawah Tanah.", 16.5f * cell, 17.5f * cell),
        MissionDef(11, "Cari Pintu Darurat", "Seberangi Ruang Bawah Tanah dan Terowongan menuju pintu darurat barat.", 2.5f * cell, 21.8f * cell),
        MissionDef(12, "Kabur dari Rumah Sakit", "Aktifkan terminal Pintu Darurat dan keluar dari RSU St. Jude hidup-hidup.", 1.7f * cell, 21.8f * cell),
    )

    val trailerCaptions: List<Pair<ClosedFloatingPointRange<Float>, String>> = listOf(
        0.7f..4.7f to "JIKO MEMPERSEMBAHKAN",
        5.2f..9.2f to "RSU ST. JUDE MEMORIAL — BANGSAL IV • 02:14 WIB",
        9.7f..13.8f to "LISTRIK PADAM. PINTU TERSEGEL. KAU TAK SENDIRIAN.",
        14.2f..16.6f to "JANGAN MENOLEH. TAHAN NAPASMU.",
        16.9f..21.2f to "PROYEK LAZARUS — IA SUDAH BEBAS!",
        24.1f..28.8f to "HORROR ESCAPE 3D — KABUR ATAU MATI",
    )

    val creditsEntries: List<Pair<String, String>> = listOf(
        "PENGEMBANG UTAMA" to "jiko",
        "JUDUL GAME" to "Horror Escape 3D — Bangsal IV",
        "DESAIN & KREATIF" to "jiko — Dunia, Cerita & Pengalaman Horor",
        "MESIN & RENDER 3D" to "Native Android OpenGL ES 2.0 • VBO & Shader Filmic ACES",
        "ASET 3D (CC0)" to "Kay Lousberg (kaylousberg.com) — CC0 1.0\nKayKit Furniture Bits 1.0 & Dungeon Remastered 1.0",
        "ANTARMUKA & KODE" to "Kotlin • Jetpack Compose • Surgical Cryo-Tactical UI",
        "MUSIK & BACKSOUND" to "Kevin MacLeod (incompetech.com) — CC BY 4.0\nGhost Story • Deep Noise • Unseen Horrors • The Escalation",
        "NARASI TRAILER" to "Voice-Over Indonesia — ElevenLabs (Spuds Oxley)",
        "AUDIO FOLEY & SFX (CC0)" to "Kenney (kenney.nl) — CC0 1.0\nRPG Audio • Impact Sounds • Interface & UI Audio • Sci-Fi Sounds",
        "AUDIO SPASIAL 3D" to "SoundPool SFX Asli + Sintesis PCM Stereo 3D Waktu Nyata",
        "AI & SCARE DIRECTOR" to "FSM Stealth 7-Status • Pathfinding A* • Jumpscare Dinamis",
        "PENYIMPANAN" to "Penyimpanan Lokal Terverifikasi (Manual & Auto-Checkpoint)",
        "LATAR LOKASI" to "RSU St. Jude Memorial • 12+ Sektor Terhubung",
        "TIPOGRAFI" to "Chakra Petch • Space Grotesk • JetBrains Mono",
        "VERSI" to "v1.4.0 — Edisi Realisme SFX, Properti Terbumi & Lobi Baru",
    )
}
