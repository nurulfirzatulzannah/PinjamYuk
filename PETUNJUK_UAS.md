# PinjamYuk — Petunjuk Pengujian, APK, dan Laporan UAS

## 1. Sebelum menjalankan (WAJIB, sekali saja)

1. **Publikasikan aturan keamanan Firestore.** Buka Firebase Console → *Firestore Database* → tab *Rules* →
   tempel isi file `firestore.rules` (di root project) → *Publish*.
   Tanpa langkah ini aplikasi menampilkan pesan "Akses ke data ditolak".
2. Pastikan *Authentication → Sign-in method → Email/Password* aktif (sudah, menurut Anda).
3. Android Studio → **File → Sync Project with Gradle Files**, lalu **Build → Rebuild Project**.
4. Jalankan di emulator/HP (Run ▶).

Struktur Firestore:

| Koleksi | Dokumen | Isi |
|---|---|---|
| `users` | `{uid}` | uid, nama, email, createdAt |
| `peminjaman` | `{idAuto}` | id, namaBarang, namaPeminjam, nomorTelepon, tanggalPinjam, tanggalKembali, status, keterangan, fotoBase64, userId, createdAt |

Foto disimpan sebagai JPEG kecil (maks 720 px, Base64) langsung di dokumen, jadi **tidak perlu Firebase Storage**.
Status "Terlambat" juga otomatis: data berstatus *Dipinjam* yang tanggal pengembaliannya sudah lewat ditampilkan sebagai *Terlambat*.

## 2. Skenario pengujian

| # | Fitur | Langkah | Hasil yang diharapkan |
|---|---|---|---|
| 1 | Validasi registrasi | Daftar dengan kolom kosong / email salah / sandi < 6 / konfirmasi beda | Pesan error muncul di bawah kolom terkait |
| 2 | Registrasi | Isi data benar → Daftar | Masuk ke Beranda, sapaan memakai nama; dokumen `users/{uid}` muncul di Firestore |
| 3 | Email dobel | Daftar lagi dengan email yang sama | "Email ini sudah terdaftar…" |
| 4 | Login salah | Sandi salah | "Email atau kata sandi salah." |
| 5 | Sesi | Login → tutup aplikasi dari recent apps → buka lagi | Langsung ke Beranda tanpa login |
| 6 | Empty state | Akun baru di Beranda & Daftar | Tampil "Belum ada peminjaman" + tombol tambah |
| 7 | Create | Tambah Peminjaman → isi semua → Simpan | Toast sukses, muncul di Beranda & Daftar |
| 8 | Validasi form | Kosongkan nama/telepon; telepon "abc"; tanggal kembali < pinjam | Pesan error tiap kolom |
| 9 | Foto | Pilih Foto → pilih dari galeri | Pratinjau tampil; tombol Hapus Foto muncul; tampil di daftar & detail |
| 10 | Dashboard | Tambah beberapa data berbeda status | Angka Total / Dipinjam / Kembali / Terlambat sesuai |
| 11 | Terlambat otomatis | Buat data Dipinjam dengan tanggal kembali kemarin | Badge *Terlambat* & hitungan Terlambat bertambah |
| 12 | Cari | Daftar → ketik sebagian nama barang/peminjam | Daftar menyaring langsung; salah ketik → "Data tidak ditemukan" |
| 13 | Filter | Ketuk chip Dipinjam / Dikembalikan / Terlambat | Daftar sesuai status |
| 14 | Detail | Ketuk kartu | Semua informasi tampil |
| 15 | Edit | Detail → Edit → ubah → Simpan | Detail ikut berubah otomatis |
| 16 | Tandai kembali | Detail → Tandai Sudah Dikembalikan | Badge jadi Dikembalikan, tombol hilang |
| 17 | Hapus | Detail → Hapus → Batal / Hapus | Batal: tidak terhapus; Hapus: data hilang |
| 18 | Rotasi | Putar layar di form/daftar/detail | Data, pencarian, filter, foto tidak hilang |
| 19 | Persisten | Tutup & buka aplikasi | Data tetap ada |
| 20 | Offline | Matikan internet → buka aplikasi | Data tampil dari cache; tambah data → pesan "tersimpan di perangkat…" |
| 21 | Isolasi data | Login akun A, buat data → logout → login akun B | Akun B tidak melihat data A |
| 22 | Logout | Profil → Keluar → Ya, Keluar | Kembali ke Login; tombol Back tidak kembali ke aplikasi |

## 3. Membuat APK release yang bisa dipasang

Release APK harus **ditandatangani**. Lewat Android Studio:

1. **Build → Generate Signed App Bundle / APK…** → pilih **APK** → Next.
2. *Create new…* keystore: simpan file `.jks` di tempat aman **di luar folder project / jangan di-commit ke GitHub**, isi password & alias. **Catat password-nya.**
3. Pilih build variant **release** → Finish.
4. Hasil: `app/release/app-release.apk` (klik *locate* pada notifikasi).
5. Salin ke HP lalu pasang (izinkan *install from unknown sources*).

## 4. Distribusi (syarat soal UAS bagian 3.8)

**GitHub Releases:** `git init` → commit bertahap → push ke repo → *Releases → Draft a new release* → unggah `app-release.apk` → salin link unduhan.
**atau Firebase App Distribution:** Console → *App Distribution* → unggah APK → tambahkan email penguji.

## 5. Kerangka laporan UAS

1. **Deskripsi aplikasi** — latar belakang (lupa siapa meminjam barang apa), tujuan, pengguna.
2. **Desain UI** — palet Mocha Cream, wireframe & screenshot: Login, Daftar akun, Beranda, Daftar, Detail, Form, Profil.
3. **Struktur data** — tabel koleksi Firestore (bagian 1) + aturan keamanan.
4. **Arsitektur** — `model/` (Peminjaman, Stats) · `data/` (PeminjamanRepository) · `ui/` (ViewModel, Fragment, Adapter) · `util/`. Pola MVVM sederhana: ViewModel + Repository, LiveData, snapshot listener realtime.
5. **Fitur & pemenuhan checklist soal**

| Checklist soal | Pemenuhan |
|---|---|
| Autentikasi | Firebase Auth email/sandi, sesi tersimpan, logout dengan konfirmasi |
| CRUD + persisten | Form tambah/edit, RecyclerView, dialog hapus, Firestore; entitas punya 10 atribut |
| Cari / filter | SearchView + chip status, pesan "Data tidak ditemukan" |
| Detail & navigasi | DetailActivity, BottomNavigationView 3 tab, ≥ 5 layar |
| Integrasi fitur perangkat | Galeri via Android Photo Picker (tidak butuh izin, tetap normal jika pengguna batal memilih) |
| UI/UX | Material 3, ConstraintLayout/dp/sp, loading/empty/error state, teks di `strings.xml` |
| Validasi & stabilitas | Validasi semua form, error jaringan/izin dengan pesan jelas |
| Signed APK + link | Bagian 3 dan 4 |

6. **Pengujian** — tabel skenario bagian 2 + screenshot hasil.
7. **Kesimpulan & pengembangan lanjutan** — notifikasi pengingat tenggat, Room cache, dark mode.

Lampirkan juga: link GitHub, link APK, video demo 3–5 menit (jalankan skenario 2, 7, 9, 12, 13, 15, 17, 19, 22).

## 6. Catatan teknis

- Dependensi yang ditambahkan: `recyclerview`, `lifecycle-viewmodel`, `lifecycle-livedata`; `viewBinding` diaktifkan. Versi AGP, Gradle, Kotlin, Firebase BoM, dan `google-services.json` **tidak diubah**.
- Soal mensyaratkan satu integrasi dengan "izin diminta saat runtime". Photo Picker memang tidak memerlukan izin sehingga tidak ada dialog izin; jika dosen ingin melihat dialog izin, tambahkan kamera (CAMERA) sebagai integrasi kedua.
