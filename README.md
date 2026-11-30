# DompetKu

Aplikasi pencatat keuangan pribadi **100% offline-first** untuk Android berbahasa Indonesia, dibangun dengan Kotlin dan Jetpack Compose Material 3.

![Android](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4?logo=jetpackcompose&logoColor=white)

## Daftar Fitur

### Pencatatan
- **Input Cepat & Keypad Kalkulator**: Papan angka besar dengan operator `+`, `-`, `=` untuk menghitung langsung sebelum menyimpan.
- **Preset Cepat 1-Ketuk & Aturan Otomatis Lokal**: Sematkan transaksi rutin sebagai chip cepat dan buat aturan kata kunci catatan agar kategori terisi otomatis secara offline.
- **Split Transaksi & Tag**: Bagi satu transaksi ke beberapa kategori sekaligus dan kelompokkan dengan tag bebas beserta autolengkap.
- **Lampiran Foto Struk & Multi-Dompet**: Lampirkan foto struk via Android Photo Picker (dikompresi di penyimpanan privat aplikasi), kelola beberapa dompet, transfer saldo antar dompet, serta penyesuaian saldo riil (*Adjustment*).
- **Riwayat & Kalender**: Filter bulan/periode gajian, tipe, kategori, tag, pencarian catatan, tampilan kalender harian, *swipe-to-delete* dengan Urungkan (*Undo*), serta aksi massal (*Multi-Select*).
- **Statistik & Widget Beranda**: Grafik lingkaran per kategori dan grafik batang 6 bulan berbasis Compose `Canvas`, ditambah widget layar utama Jetpack Glance untuk pintasan cepat.

### Anggaran
- **Batas Anggaran Bulanan per Kategori**: Progress bar pemakaian anggaran lengkap dengan peringatan otomatis di **80%** dan **100%**.
- **Riwayat Periode**: Telusuri pemakaian anggaran mengikuti tanggal awal bulan yang dikonfigurasi (misalnya tanggal gajian).

### Tabungan
- **Target Tabungan**: Catat target tabungan dengan cincin progres `Canvas`, aksi tambah/tarik dana, dan estimasi setoran bulanan berdasarkan tenggat waktu.

### Tagihan
- **Tagihan Berulang & Pengingat**: Atur jadwal tagihan mingguan, bulanan, atau tahunan dengan pengingat notifikasi lokal via WorkManager serta aksi **Bayar sekarang** yang otomatis mencatat transaksi.

### Hutang
- **Hutang & Piutang**: Catat uang yang dipinjam atau dipinjamkan, dukung pembayaran sebagian (*partial payment*) maupun pelunasan penuh, dan tampilkan kontribusinya di kartu **Kekayaan Bersih (Net Worth)** tanpa menghitung ganda target tabungan.

### AI
- **Asisten AI Gemini (Opsional, Memerlukan Internet)**:
  - **Input Cerdas AI**: Ubah kalimat bebas menjadi draf transaksi dengan kartu konfirmasi (tidak pernah tersimpan otomatis sebelum disetujui).
  - **Scan Struk (Gemini Vision)**: Foto struk dikompresi di memori maks. `1024px` tanpa disimpan permanen ke galeri, lalu menampilkan kartu konfirmasi untuk diperiksa atau diedit.
  - **Tanya AI & Analisis Bulanan**: Obrolan interaktif dengan chip pertanyaan cepat dan ringkasan pengeluaran bulanan dalam Bahasa Indonesia tanpa rekomendasi produk keuangan.

### Keamanan
- **Kunci Aplikasi & Privasi Layar**: Kunci aplikasi dengan biometrik atau PIN perangkat (`BiometricPrompt`), sembunyikan saldo di Beranda, dan opsi **Blokir Screenshot (`FLAG_SECURE`)** agar tangkapan layar dan pratinjau *Recent Apps* terlindungi.
- **Cadangan, Pulihkan & Hapus Data**: Cadangkan otomatis/manual ke `Download/DompetKu-Backup` (maks. 5 file terbaru via MediaStore), ekspor/impor CSV lewat pemilih file sistem dengan pratinjau, hapus data per bagian, atau hapus seluruh data dengan konfirmasi `HAPUS`.

### Tampilan
- **Mode Tema & Warna Aksen**: Pilih **Ikuti sistem**, **Terang**, **Gelap**, atau **Hitam (AMOLED)**; tersedia **Dynamic Color** (khusus Android 12+), 10 warna aksen preset, serta pemilih warna kustom (*hex* `#RRGGBB` & slider RGB).
- **Personalisasi Mendalam**: Atur ukuran teks, kelengkungan sudut, kepadatan kartu, format mata uang, hari pertama dalam seminggu, tanggal awal periode bulanan, urutan & visibilitas kartu Beranda, serta kelola kategori (tambah, ubah nama/ikon/warna, hapus aman, dan urutkan) disertai **pratinjau langsung**.

## Tampilan Aplikasi

| Beranda | Tambah Transaksi | Riwayat | Statistik |
| :---: | :---: | :---: | :---: |
| ![Beranda](docs/screenshots/01-home.png) | ![Tambah Transaksi](docs/screenshots/02-add.png) | ![Riwayat](docs/screenshots/03-history.png) | ![Statistik](docs/screenshots/04-stats.png) |

| Anggaran | Tanya AI | Mode Gelap | Mode Terang |
| :---: | :---: | :---: | :---: |
| ![Anggaran](docs/screenshots/05-budget.png) | ![Tanya AI](docs/screenshots/06-ai.png) | ![Mode Gelap](docs/screenshots/07-dark.png) | ![Mode Terang](docs/screenshots/08-light.png) |

## Pengaturan & Build

### 1. Build APK melalui GitHub Actions
Repositori ini menyertakan workflow `.github/workflows/build-apk.yml` (`Build Debug APK`):
1. Lakukan *push* ke branch `main`.
2. Buka tab **Actions** di repositori GitHub Anda dan pilih eksekusi **Build Debug APK**.
3. Setelah selesai, unduh artefak **app-debug** (`app/build/outputs/apk/debug/app-debug.apk`).

Untuk build dan pengujian lokal:
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

### 2. Mengatur Gemini API Key di Pengaturan
Fitur AI bersifat **opsional** — aplikasi tetap berjalan penuh 100% secara offline tanpa API key:
1. Dapatkan API key dari Google AI Studio.
2. Di aplikasi DompetKu, selesaikan pengaturan awal atau buka tab **Pengaturan** → bagian **Asisten AI (Gemini)**.
3. Aktifkan sakelar AI, tempel API key Anda, lalu tekan **Simpan Key**. Key disimpan secara lokal di DataStore perangkat Anda.

## Catatan Privasi

Seluruh data keuangan Anda (transaksi, dompet, anggaran, target tabungan, tagihan berulang, hutang/piutang, aturan lokal, dan lampiran) **tersimpan sepenuhnya di perangkat Anda** melalui Room Database dan DataStore Preferences. Saat fitur **Tanya AI** digunakan, aplikasi hanya mengirimkan ringkasan total agregat per kategori, anggaran, dan target tabungan — **bukan catatan transaksi mentah maupun riwayat rinci Anda** — dan foto hasil **Scan Struk** hanya diproses sementara di memori tanpa disimpan.
