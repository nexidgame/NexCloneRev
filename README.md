# Nex Clone Rev

Clone apps berbasis **virtual container** untuk Android 11 – 16 (`com.nex.clone.rev`).
Tema putih dengan biru soft, UI dan fitur sama seperti Nex Clone (versi profil kerja).

## Engine virtual: BlackBox (dipasang otomatis oleh workflow)
Mesin kloning memakai **BlackBox** (fork [ALEX5402/NewBlackbox](https://github.com/ALEX5402/NewBlackbox), Apache-2.0).
BlackBox tidak punya koordinat JitPack/Maven; cara resminya lewat file AAR. Karena itu workflow
`.github/workflows/build.yml` otomatis:

1. mengunduh sumber BlackBox, memasang NDK 29.0.13846066, lalu membangun `Bcore` (+ `black-reflection`) menjadi AAR,
2. menaruh AAR di `app/libs/` dan mencatat dependensi eksternalnya di `app/libs/engine-deps.txt`,
3. membangun APK dengan engine aktif (targetSdk 28, umum dibutuhkan engine virtual).

Bila langkah engine gagal, build tetap berhasil **tanpa engine** (UI penuh, belum bisa mengkloning) dan ada peringatan di
ringkasan job. Opsi (variabel repo GitHub): `BLACKBOX_REPO` (fork lain), `BLACKBOX_REF` (cabang/tag/SHA agar versi terkunci),
`TARGET_SDK`, atau `ENGINE_DEPENDENCY` bila ingin engine lain lewat koordinat Maven/JitPack.
Build lokal: taruh `*.aar` BlackBox di `app/libs/` (dan dependensinya di `app/libs/engine-deps.txt`), lalu `./gradlew assembleDebug`.

### Mencocokkan API engine
Seluruh pemakaian API engine ada di satu file: `app/src/engine/kotlin/com/nex/clone/rev/engine/EngineBridge.kt`
(8 fungsi). Sebagian besar sudah dicocokkan dengan dokumentasi BlackBox; `isInstalled` dan `stopPackage` belum terverifikasi.
Jika build gagal di file itu, cocokkan dengan `BlackBoxCore.java` versi yang ter-build. Varian tanpa engine:
`app/src/noengine/kotlin/.../EngineBridge.kt` (anggota harus sama).

## Fitur
- Layar utama: kisi aplikasi klon, pencarian, tombol ＋, ilustrasi kosong.
- **Klon tanpa batas:** aplikasi yang sama bisa dikloning berkali-kali. Tiap klon memakai "user" virtual BlackBox sendiri
  (data/akun terpisah), diberi nomor otomatis ("WhatsApp 2", "WhatsApp 3", ...). Di daftar pilih aplikasi, tulisan
  "Sudah dikloning ×N" tetap tampil tetapi tombol ＋ tetap aktif. Batas praktisnya hanya penyimpanan; jumlah klon yang
  berjalan bersamaan dibatasi kolam proses engine (sekitar 50).
- Pilih aplikasi: riwayat + "Hapus catatan", daftar A–Z dengan indeks huruf, pencarian.
- Ubah nama/ikon sebelum/sesudah mengkloning.
- Menu tahan: Laporan Bug, Pintasan Desktop, Ubah nama/ikon, Perbaiki satu kunci, Hapus.
- Pusat pengguna: Manajemen pemberitahuan, Manajemen tugas, Kunci aplikasi, Ruang Privasi, Pertanyaan Umum,
  Umpan balik, Berbagi, Bahasa (Indonesia/English), Tentang Kami.
- Klon tidak muncul di peluncur ponsel (beda dengan versi profil kerja), jadi Kunci aplikasi lebih kuat.

## Batasan
- Dukungan Android 14–16 dan kompatibilitas tiap aplikasi bergantung sepenuhnya pada engine yang dipakai.
- Banyak aplikasi (perbankan, dompet digital, sebagian pesan) menolak berjalan di lingkungan virtual.
- Aplikasi dengan banyak file APK terpisah (split) bisa gagal dikloning.
- Izin kamera/mikrofon/kontak/lokasi dideklarasikan di manifest karena izin aplikasi tamu mengikuti aplikasi induk;
  tetap diminta ke pengguna saat dipakai.
- Menghapus Nex Clone Rev menghapus data semua klon.

Lisensi: MIT (kode aplikasi ini). Engine pihak ketiga memiliki lisensinya sendiri.
