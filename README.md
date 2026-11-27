# DompetKu

Aplikasi pencatat keuangan pribadi **100% offline-first** untuk Android dalam Bahasa Indonesia (`Rp 1.250.000`), dibangun dengan Kotlin, Jetpack Compose, Material 3, Room Database (`v2` dengan migrasi aman), WorkManager, BiometricPrompt, Jetpack Glance, dan DataStore Preferences, serta dukungan opsional **Gemini AI**.

## Fitur Utama

- **100% Offline-First**: Seluruh transaksi, dompet, kategori, anggaran, target tabungan, tagihan berulang, dan hutang/piutang tersimpan lokal di perangkat menggunakan Room Database.
- **Input Cepat & Fleksibel**:
  - Keypad numerik besar dengan **kalkulator bawaan** (mis. `12000+4500`).
  - **Preset Cepat 1-Ketuk** (*Quick Presets*), **Split Transaksi** ke beberapa kategori, serta **Tag** bebas dengan autolengkap.
  - **Aturan Kategori Otomatis (Offline)** berbasis kata kunci yang dapat diedit di Pengaturan.
  - Lampiran foto struk via Android Photo Picker (disalin & dikompresi ke penyimpanan privat aplikasi).
- **Beranda & Ringkasan Kekayaan Bersih**:
  - Kartu **Kekayaan Bersih (Net Worth)** (total semua dompet + piutang − hutang saya), total saldo, pemasukan vs pengeluaran bulan berjalan, toggle sembunyikan saldo, tagihan jatuh tempo 7 hari ke depan, hutang/piutang, serta 10 transaksi terakhir.
- **Riwayat Lengkap**: Filter bulan/tipe/kategori/tag, pencarian catatan, **tampilan Kalender** per hari, *swipe-to-delete* dengan **Urungkan (Undo)**, dan mode **Pilih Banyak (Multi-Select)** untuk hapus atau pindah dompet/kategori massal.
- **Dompet, Transfer & Penyesuaian Saldo**: Kelola dompet (Tunai, Bank, E-Wallet, atau kustom), transfer atomik antar dompet, dan penyesuaian saldo riil (*Adjustment*).
- **Anggaran & Riwayat Anggaran**: Batas anggaran per kategori dengan *progress bar*, peringatan di **80%** dan **100%**, serta penelusuran riwayat anggaran bulan-bulan sebelumnya.
- **Statistik Canvas**: Grafik lingkaran (*pie/donut chart*) pengeluaran per kategori dan grafik batang (*bar chart*) arus kas 6 bulan terakhir menggunakan Compose `Canvas`.
- **Target Tabungan, Tagihan Berulang & Hutang/Piutang**:
  - **Target Tabungan**: Cincin progres Canvas, tambah/tarik dana, dan estimasi tabungan bulanan.
  - **Tagihan Berulang**: Pengingat via WorkManager & notifikasi, serta aksi **"Bayar sekarang"**.
  - **Hutang & Piutang**: Catat piutang & hutang dengan dukungan pembayaran sebagian atau pelunasan.
- **Keamanan & Cadangan Data**:
  - **Kunci Aplikasi**: Biometrik / PIN perangkat via `BiometricPrompt` dan opsi **Blokir Tangkapan Layar (`FLAG_SECURE`)**.
  - **Cadangan Otomatis & Manual**: Simpan ke `Download/DompetKu-Backup` (MediaStore, mempertahankan 5 file terbaru), ekspor/impor CSV via pemilih file sistem dengan **pratinjau impor & pilihan format tanggal**.
  - **Pengingat Harian Opsional**: Notifikasi malam hari via WorkManager hanya jika belum ada transaksi hari ini.
  - **Widget Layar Utama (Jetpack Glance)**: Tampilkan saldo & pengeluaran hari ini plus pintasan `+ Pengeluaran` dan `+ Pemasukan`.
- **Asisten AI Gemini (Opsional, Memerlukan Internet)**:
  - **Input Cerdas AI** & **Scan Struk** (kamera dikompresi di memori `<= 1024px`, tidak disimpan) dengan kartu konfirmasi yang selalu bisa diedit sebelum disimpan.
  - **Tanya AI** & **Analisis Bulan Ini**: Mengirim *hanya* total agregat per kategori, anggaran, dan target tabungan (tanpa catatan pribadi).

## Setup Lokal

1. **Prasyarat**: JDK 11+ (JDK 21 untuk CI), Android SDK (API 24 – 36).
2. **Build & Test**:
   ```bash
   gradle :app:assembleDebug
   gradle :app:testDebugUnitTest
   ```
3. **Fitur AI Opsional**: Aktifkan di tab **Pengaturan** dan masukkan Gemini API Key Anda sendiri ke DataStore perangkat.
