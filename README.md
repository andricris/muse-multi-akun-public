![Muse Multi Akun](docs/hero.png)

# Muse Multi Akun

APK Android orisinal untuk menjalankan **banyak akun Muse (muse.ai) dalam satu
aplikasi** — sampai 50 slot, tiap akun sesi login-nya terpisah permanen.
Tanpa kunci aktivasi, tanpa HWID, tanpa server pihak ketiga.

Versi saat ini: **v3.0** (versionCode 13) · package `id.andri.musemulti` ·
minSdk 28 (Android 9) · targetSdk 34 · ukuran APK ±722 KB.

> **Catatan aset gambar:** screenshot di bawah dan hero di atas adalah PNG asli di
> GitHub. Aset gambar lain disimpan sebagai file `*.png.b64` (base64)
> karena jalur push yang dipakai hanya menerima teks UTF-8. Jalankan
> `./restore-assets.sh` sekali setelah clone untuk mengembalikan PNG
> aslinya sebelum build.

## Screenshot per menu

Semua gambar di galeri ini adalah **render preview dengan data contoh**
(nama akun, kuota, dan layanan contoh), mengikuti tampilan v3.0.

| Beranda | Status Stack | Atur |
|---|---|---|
| ![Beranda](docs/screenshots/beranda.png) | ![Status Stack](docs/screenshots/status-stack.png) | ![Atur](docs/screenshots/atur.png) |

| Broadcast *(render)* | Catatan Bersama *(render)* | Tema Warna *(render)* |
|---|---|---|
| ![Broadcast](docs/screenshots/broadcast.png) | ![Catatan](docs/screenshots/catatan.png) | ![Tema](docs/screenshots/tema.png) |

| PIN Gate *(render)* | Detail Kuota *(render)* | Akun WebView *(render)* |
|---|---|---|
| ![PIN](docs/screenshots/pin-gate.png) | ![Kuota](docs/screenshots/detail-kuota.png) | ![WebView](docs/screenshots/akun-webview.png) |

## Fitur

### Multi-akun
- **50 slot akun**, tiap slot proses Android sendiri (`:p1`…`:p50`) +
  `WebView.setDataDirectorySuffix` sebelum WebView dibuat, jadi
  cookie/localStorage/sesi tiap akun terpisah permanen.
- Tambah / ganti nama / hapus akun (hapus ikut menghapus sesi profil itu;
  slot bisa dipakai ulang), favorit (bintang), pencarian, chip filter
  Semua / Favorit / Sudah / Belum.
- **Nama akun otomatis** (v3.0): nama companion yang login terdeteksi dan
  tampil sebagai subtitle kartu; nama manual tidak ditimpa.
- **Pin tautan chat per akun**: buka akun langsung ke URL chat tertentu.
- User-agent dibuat seperti Chrome mobile (penanda `; wv` dibuang) supaya
  login Google tidak langsung ditolak; izin mic/kamera untuk voice note web;
  upload file, download via DownloadManager, back mengikuti riwayat WebView;
  link di luar domain Muse/Meta/Google/Apple dibuka di browser luar.

### Kuota, badge, sesi (v2.9–v3.0)
- **Sinkron kuota otomatis per akun**: sisa weekly % + bar hijau/kuning/merah,
  tanggal reset, additional token, waktu sinkron — tampil di kartu Beranda,
  ketuk untuk popup Detail Kuota, tombol **Kuota** di bar atas akun untuk
  sinkron manual.
- **Badge approval tertunda** + notifikasi Android saat jumlahnya naik.
- **Badge pesan masuk** + notifikasi saat balasan baru datang di latar
  belakang; membuka akun mengosongkannya.
- **Status sesi** di kartu: `● sesi aktif` / `sesi kedaluwarsa`.

### Produktivitas
- **Broadcast**: tulis satu pesan, pilih akun tujuan, salin & buka akun satu
  per satu, tempel manual (tanpa injeksi prompt). Banner lanjutan di Beranda.
- **Catatan Bersama**: catatan lokal tambah/edit/hapus + tombol Salin untuk
  oper konteks antar akun.
- **Panel Status Stack**: status live layanan server kamu sendiri
  (contoh: Router, Bridge, Gateway, Tunnel, Monitor, Relay/SOCKS proxy),
  antrean job bridge, analitik job + riwayat request — dari endpoint
  read-only milikmu, tanpa token/secret di APK, tanpa isi job.

### Tampilan & keamanan lokal
- Tema cute pastel: Pink Sakura / Mint Segar / Lavender / Biru Langit +
  mode gelap, maskot kucing 2D, background buah, animasi halus (maskot
  melayang, hati berdenyut, kartu stagger, donut sweep).
- **Kunci PIN app** 4–6 digit (hash SHA-256 + salt, bukan plaintext) +
  sidik jari bila HP mendukung.
- **Backup/Restore JSON** daftar akun + catatan + tema (sesi login tidak
  ikut — akun hasil restore login lagi).

## Cara pakai

1. Install APK, buka **Muse Multi Akun**.
2. Tekan tombol **+** di tengah bawah, beri nama bebas.
3. Ketuk kartu akunnya, login Muse di dalam WebView.
4. Ulangi untuk akun lain; ganti akun lewat tombol **‹ Akun**.
5. Buka tiap akun sekali supaya kuota + nama terdeteksi tersinkron ke kartu.
6. Menu lain ada di bottom nav (Beranda / Favorit / + / Catatan / Atur);
   Broadcast, Tema, PIN, Backup, Status Stack ada di **Atur**.

## Tech stack

| Bagian | Teknologi |
|---|---|
| Bahasa & UI | **Java native, tanpa library pihak ketiga** — UI dibangun programatis (tanpa layout XML), view custom canvas (donut, maskot, ikon layanan) |
| Multi-akun | 50 activity slot, masing-masing proses `:p1`…`:p50`; `WebView.setDataDirectorySuffix("akun_N")` untuk isolasi profil |
| Penyimpanan | SharedPreferences per keperluan (`slotquota`, `slotstate`, `sloturls` ditulis proses slot; daftar akun di proses utama) |
| Kuota & badge | JavaScript **baca-saja** yang disuntikkan ke WebView muse.ai akun itu sendiri (`QuotaJs`, `WatchJs`): memanggil fungsi internal yang sama dengan halaman Settings Muse untuk kuota, membaca DOM untuk nama/approval/pesan, GET same-origin `/api/session` untuk status sesi. Tanpa injeksi prompt, tanpa intercept fetch, tanpa klik otomatis, tanpa server pihak ketiga |
| Status Stack | HTTPS GET endpoint read-only milikmu (placeholder `https://contoh-server-kamu.example/stack-summary` di `StackActivity.java`), refresh 30 detik |
| Notifikasi | Notification channel Android (approval & pesan masuk), deep-link membuka slot terkait, izin `POST_NOTIFICATIONS` |
| Build | Manual tanpa Gradle: **aapt2 → javac → d8 → zipalign → apksigner** (`build.sh`); file Gradle disertakan untuk build di mesin lain |
| SDK | compileSdk/targetSdk 34, minSdk 28, build-tools 35.0.0, Java 8 bytecode |

## Arsitektur & struktur folder

```
app/src/main/
├── AndroidManifest.xml        # 50 SlotNActivity (proses :pN) + layar utama
├── java/id/andri/musemulti/
│   ├── MainActivity.java      # Beranda: sapaan, donut slot, kartu akun, nav
│   ├── AccountActivity.java   # WebView akun + top bar + jembatan JS
│   ├── Slot1..50Activity.java # satu activity per slot (proses sendiri)
│   ├── BroadcastActivity.java # broadcast tempel manual
│   ├── NotesActivity.java     # Catatan Bersama
│   ├── MenuActivity.java      # Atur: tema, PIN, backup, dll
│   ├── StackActivity.java     # panel Status Stack
│   ├── QuotaJs.java / Quota.java      # pembaca kuota baca-saja
│   ├── WatchJs.java / SlotState.java  # nama/badge/sesi baca-saja
│   ├── Notif.java             # notifikasi approval & pesan
│   ├── Cute.java / CuteDialog.java / Palette.java  # sistem UI cute + tema
│   ├── DonutView.java / MascotView.java / ServiceIconView.java / CircleImageView.java
│   └── Accounts.java / Store.java / App.java
└── res/                       # animasi, ikon launcher, drawable (PNG via .b64)
assets-src/                    # aset sumber maskot/hati/buah (PNG via .b64)
docs/screenshots/              # screenshot per menu (PNG via .b64)
build.sh                       # build manual aapt2→javac→d8→zipalign→apksigner
restore-assets.sh              # mengembalikan PNG dari *.png.b64
```

Alur data antar-proses: proses slot (WebView akun) menulis hasil
kuota/nama/badge/sesi ke SharedPreferences per slot; proses utama (Beranda)
membacanya saat resume. Daftar akun hanya ditulis proses utama, jadi tidak
ada prefs yang saling menimpa antar-proses.

## Cara build dari nol

Prasyarat: JDK, Android SDK (platform 34, build-tools 35.0.0), `zip`.

```bash
git clone <repo-ini> && cd muse-multi-akun
./restore-assets.sh        # kembalikan PNG dari .png.b64

# Buat keystore SENDIRI (keystore asli tidak ada di repo ini):
keytool -genkeypair -v -keystore release.keystore -alias musemulti \
  -keyalg RSA -keysize 2048 -validity 10000
cat > keystore.properties <<'EOF'
storeFile=release.keystore
storePassword=<password-keystore-kamu>
keyAlias=musemulti
keyPassword=<password-key-kamu>
EOF

# Sesuaikan path SDK di build.sh bila perlu (variabel SDK), lalu:
./build.sh                 # hasil: build-manual/MuseMultiAkun.apk
```

Catatan: APK yang ditandatangani keystore berbeda **tidak bisa menimpa**
install lama — uninstall dulu (data akun hilang) atau pakai keystore yang
sama dengan build sebelumnya. `keystore.properties` dan `*.keystore` sudah
masuk `.gitignore`; jangan pernah commit keduanya.

## Endpoint Status Stack (opsional)

Panel Status Stack membaca satu endpoint HTTPS read-only milikmu sendiri.
Ganti `ENDPOINT` di `StackActivity.java` dengan URL server kamu yang
mengembalikan JSON berbentuk:

```json
{
  "updated_at": "2026-01-01T00:00:00Z",
  "services": [
    {"label": "Router", "active": true, "state": "active", "uptime_sec": 86400}
  ],
  "bridge": {
    "pending": 0, "processing": 0, "oldest_pending_sec": null,
    "recent": [{"type": "received", "at": "2026-01-01T00:00:00Z"}]
  },
  "analytics": {
    "today": {"received": 0, "completed": 0},
    "total_completed": 0,
    "recording_since": "2026-01-01T00:00:00Z",
    "last7": [{"date": "2026-01-01", "received": 0}],
    "router_history": {
      "total_requests": 0,
      "last_recorded": "2026-01-01T00:00:00Z",
      "by_day": [{"date": "2026-01-01", "requests": 0}]
    }
  }
}
```

Semua field bersifat opsional di parser (yang kosong ditampilkan apa
adanya). Ikon layanan dipilih dari kata kunci pada `label`
(router/bridge/telegram/tunnel/monitor/relay/socks). Endpoint sebaiknya
hanya berisi agregat — jangan taruh token, secret, atau isi job di sana.

## Riwayat versi (ringkas)

- **v1.0–v1.1** — multi-akun dasar 8 slot, login terbukti di HP, UA Chrome-like,
  izin mic/kamera.
- **v2.0–v2.2** — redesign cute pastel 50 slot, maskot 2D, tema, Broadcast,
  Catatan Bersama, pin tautan, kunci PIN + sidik jari, backup/restore,
  mode gelap.
- **v2.3** — header ringkas "Halo!" + hati 2D + background buah,
  dialog custom cute, PIN gate bermaskot, animasi cute, kontras diperbaiki.
- **v2.4–v2.5** — panel Status Stack live + ikon layanan digambar sendiri.
- **v2.6** — audit tumpang tindih semua layar (20 temuan diperbaiki).
- **v2.7** — header Beranda dihapus (duplikat menu Atur).
- **v2.8** — audit UI/UX + font + warna menyeluruh; teks versi dinamis.
- **v2.9** — sinkron kuota otomatis per akun di kartu Beranda.
- **v3.0** — nama akun otomatis, badge approval/pesan + notifikasi,
  status sesi.

## Keamanan & batasan jujur

- **Jalur internal muse.ai tidak resmi.** Pembacaan kuota/nama/badge/sesi
  memakai fungsi & struktur halaman internal Muse dari sesi akun itu
  sendiri. Kalau Muse mengubahnya, fitur bisa gagal (ditampilkan jujur,
  bukan angka karangan) sampai app diperbarui.
- **Badge hanya hidup selama proses WebView akun masih berjalan.** Kalau
  Android membunuh prosesnya atau akun ditutup, badge berhenti sampai akun
  dibuka lagi; angka terakhir bisa basi.
- **Backup tidak membawa sesi login/cookie.** Akun hasil restore harus login
  lagi.
- **Lupa PIN = hapus data app.** Tidak ada jalan pintas pemulihan.
- Login Google di WebView bisa saja ditolak Google; pakai jalur login lain
  yang disediakan Muse bila itu terjadi.
- Panel Status Stack memakai endpoint placeholder; isi URL server kamu
  sendiri di `StackActivity.java` (lihat skema JSON di bawah).
- Sapaan Beranda "Halo!" bisa diganti sesukamu di `MainActivity.java`.
- Tidak ada token/secret/kredensial apa pun di dalam APK maupun repo ini.

## Atribusi

- Pendekatan pembacaan kuota diadaptasi dari proyek MIT
  [peraja/muse-multi](https://github.com/peraja/muse-multi)
  (Copyright (c) 2026 peraja, MIT License).
- Ide fitur nama otomatis/badge/status sesi terinspirasi container
  multi-akun muse.ai lain
  ([gustitriprayoga/muse-multi](https://github.com/gustitriprayoga/muse-multi));
  implementasinya ditulis sendiri.
- Maskot, hati, dan buah adalah aset gambar orisinal yang dibuat untuk
  proyek ini.

## Lisensi

Proyek pribadi andricris — belum dilisensikan untuk distribusi.
