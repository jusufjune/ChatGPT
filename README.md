# ChatGPT Brown — perbaikan unduhan (v3)

Paket source Android berbasis Capacitor untuk membuka situs resmi ChatGPT. Ini adalah wrapper tidak resmi, bukan aplikasi yang dikembangkan atau didukung OpenAI.

## Identitas aplikasi
- Nama: ChatGPT Brown
- Android application ID: `com.yusuf.chatgptbrown`
- Situs: `https://chatgpt.com`

## Perbaikan utama v3
- Blob dan Data URL tidak lagi dikirim sebagai satu string Base64 besar. File diproses dalam potongan 48 KiB dan ditulis bertahap ke file sementara, lalu dipublikasikan ke folder Download melalui MediaStore.
- Penyimpanan memakai status pending sampai penulisan selesai sehingga file parsial tidak langsung terlihat sebagai file jadi.
- Unduhan HTTP/HTTPS memakai Android Download Manager, meneruskan cookie WebView, User-Agent, dan Referer ChatGPT, serta menampilkan notifikasi unduhan.
- Kegagalan karena tautan sementara kedaluwarsa diberi pesan yang lebih jelas. Jika tautan dari server memang sudah kedaluwarsa sebelum tombol ditekan, file harus dibuat ulang dari ChatGPT; aplikasi tidak dapat menghidupkan kembali URL yang sudah tidak berlaku.

## Deploy ke GitHub
1. Buat repository baru atau gunakan repository khusus aplikasi ini.
2. Upload seluruh isi folder ini ke root repository. Sertakan folder tersembunyi `.github/workflows`.
3. Buka tab **Actions**, aktifkan GitHub Actions jika diminta.
4. Jalankan workflow **ChatGPT Brown APK** atau push ke branch `main`/`master`.
5. Download artifact **chatgpt-brown-apk** dari hasil workflow, ekstrak, lalu instal `app-debug.apk`.

## Catatan instalasi dan signing
Workflow menghasilkan debug APK. GitHub runner dapat membuat debug signing key baru pada build yang berbeda. Jika Android menolak pembaruan karena tanda tangan berbeda, uninstall versi lama dari aplikasi yang sama lalu instal APK baru. Aplikasi pasangannya tidak perlu dihapus karena application ID-nya berbeda.

## Uji yang perlu dilakukan pada perangkat
- Unduh file PDF kecil dan dokumen besar (misalnya DOCX/PPTX) yang dibuat ChatGPT.
- Coba file yang diunduh melalui tautan Blob dan tautan HTTPS.
- Pastikan notifikasi Download Manager menunjukkan selesai dan file dapat dibuka dari folder Download.
- Ulangi ketika koneksi seluler/Wi-Fi tidak stabil.

Belum diklaim teruji pada perangkat fisik; lakukan pengujian setelah build GitHub berhasil.
