# Andi Android · trial 0.6.0

Push proyek ke repo GitHub dengan GitHub Actions aktif untuk membangun APK di server GitHub. Workflow **Build Andi debug APK** berjalan saat push ke `main` dan dapat dijalankan manual dari tab **Actions**. Setelah build sukses, unduh artefak **Andi-debug**, ekstrak, lalu buka `Andi-debug.apk` di HP.

Andi adalah robot pari berwarna dark blue dan cocoa brown. Ketuk untuk menu cepat, ketuk dua kali untuk kartu musik, geser untuk memindahkan Andi, atau tahan tiga detik untuk menyembunyikan Andi. Setelah didiamkan, Andi tidur. Bubble mengikuti posisi Andi saat melayang.

## Baru di 0.6.0

Ketuk potret di Beranda untuk memilih Andi, Momo, Piko, atau Lumi. Ketuk karakter besar untuk melihat ekspresinya. Di tab Gaya, atur opasitas karakter, aktifkan tempel ke tepi, dan pilih hingga enam dari sepuluh pintasan. Menu melayang kini juga bisa membuka kartu musik, menyalakan mode tenang, memulai fokus 25 menit, atau mengganti karakter.

Kalender mendukung pengingat cepat 5–60 menit. Beranda menampilkan acara terdekat. Gunakan **Tunda 10 menit** di notifikasi pengingat jika perlu. Izin melayang dapat diaktifkan dahulu. Untuk musik, Andi akan memeriksa kembali akses saat pengguna kembali dari Setelan. Fitur aksesibilitas hanya diperlukan untuk menu daya, kunci, dan screenshot.

## Build APK debug

1. Buka folder `Andi-Android` di Android Studio.
2. Gunakan JDK 17 atau JDK 21 dan pasang Android SDK Platform 35 serta Build Tools 35.0.0 lewat SDK Manager.
3. Sinkronkan proyek saat PC terhubung ke internet agar Gradle dapat mengambil dependensi. Proyek sudah menyertakan Gradle Wrapper 8.11.1.
4. Di terminal Windows dalam folder proyek, jalankan `.\gradlew.bat :app:assembleDebug`. Hasilnya ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Coba di HP

Trial ini menargetkan Android 8.0 ke atas. Buka APK debug yang sudah dibuat, lalu ikuti langkah berikut.

1. Di **Beranda**, ketuk **Izinkan Andi melayang**. Di Setelan Android pilih Andi, aktifkan izin tampil di atas aplikasi, lalu kembali. Andi melanjutkan aksi yang tadi dipilih.
2. Ketuk **Hubungkan musik & notifikasi** untuk mengaktifkan akses pemutar dan pesan. Tab **Izin** menampilkan status akses lain dan panduan pemasangan. Pilih sesuai fitur yang dipakai.
3. Dengan layar terbuka, kirim pesan percakapan dari aplikasi seperti WhatsApp atau Discord. Bubble menampilkan ikon, nama pengirim jika tersedia, dan pesan. Notifikasi aplikasi biasa tampil dengan judul dan isi aslinya, sementara notifikasi sistem dan notifikasi yang berlangsung terus tetap berada di panel Android. Kartu tampil selama 3,5 detik secara default lalu kembali ke kartu musik jika terbuka. Ubah durasi di tab **Gaya** ke 2, 3,5, 5, atau 8 detik. Mode privat menampilkan ikon saja, sambil mempertahankan aplikasi yang disembunyikan.
4. Putar lagu dari aplikasi musik untuk melihat CD berputar. Foto album muncul jika pemutar menyediakannya. Judul lagu dan nama artis tampil jika pemutar menyediakannya. Ketuk Andi dua kali untuk menyembunyikan atau membuka kartu musik. Andi menyimpan pilihan ini dan membuka kartu begitu sesi musik tersedia. Geser Andi untuk melihat kartu pindah sisi. Coba juga tombol jeda, lanjut, sebelumnya, dan berikutnya.
5. Geser Andi, putar layar, lalu tahan karakter selama tiga detik untuk menyembunyikan. Beberapa layar sistem dan aplikasi dapat menyembunyikan overlay.

Aktifkan **Mode Tenang** untuk menjeda bubble notifikasi. Buka **Notifikasi per aplikasi** untuk memilih **Sembunyikan**, **Ikon saja**, **Nama pengirim (percakapan)**, atau **Pratinjau lengkap**. Untuk notifikasi biasa, pilihan nama pengirim hanya menampilkan ikon. Perubahan membersihkan pratinjau yang masih tampil atau antre.

Ketuk bubble untuk membuka tujuan yang disediakan aplikasi, atau geser bubble ke samping untuk menutupnya. Aktifkan **Menepi otomatis** agar Andi menepi saat Android melaporkan keyboard terbuka. Ketika **Mode Tenang** berakhir, Andi menampilkan jumlah notifikasi per aplikasi. **Mulai fokus** menyediakan durasi 10, 25, 45, dan 60 menit. Saat fokus berjalan, Andi menepi dan hitung mundur muncul di beranda serta notifikasi status jika diizinkan.

Izin akses notifikasi Android terpisah dari izin Andi untuk menampilkan notifikasinya sendiri. Akses notifikasi dan sesi musik diproses di perangkat, tanpa menyimpan isi pesan. Build APK dan perilaku perangkat asli perlu diuji dengan toolchain Android dan HP yang terhubung.

## Tampilan Andi

Tab **Gaya** mengatur ukuran kecil, sedang, atau besar. Langit di Beranda mengikuti warna karakter. Buka **Karakter** untuk memilih **Andi**, **Momo**, **Piko**, atau **Lumi**. Pilihan tersimpan dan langsung dipakai di dashboard serta saat Andi melayang. **Kacamata** menambahkan bingkai tipis dan mati secara default. Desain pari dari versi sebelumnya yang telah diganti kembali ke Andi Klasik. Saat melayang, Andi tampil langsung di atas layar dengan latar transparan. **Animasi Andi & kartu** mengatur gerakan karakter, putaran CD, ikon pintasan, serta transisi kartu. **Menari saat musik diputar** bisa dimatikan tersendiri.

## Menu cepat dan pengingat

Ketuk Andi sekali untuk membuka atau menutup ikon pintasan yang menyebar ke sisi layar yang lebih lapang. Ketuk dua kali untuk membuka atau menyembunyikan kartu musik, dan tahan tiga detik untuk menyembunyikan Andi. Kartu musik punya tombol sebelumnya, putar atau jeda, berikutnya, acak, dan ulang jika pemutar mendukungnya.

Buka **Kalender**, pilih tanggal serta jam, lalu isi nama acara. Android dapat meminta izin **Alarm & pengingat** dan izin notifikasi. Saat pengingat berbunyi, Andi mencoba muncul selama 10 detik meskipun sebelumnya tersembunyi. Notifikasi sistem menjadi cadangan ketika layar terkunci atau sistem membatasi overlay. Pengingat yang belum berbunyi dijadwalkan lagi setelah reboot.

Tombol **Daya** membuka menu daya Android. **Kunci** dan **Screenshot** memerlukan Android 9 atau lebih baru. Aktifkan **Andi · Tombol cepat** melalui menu aksesibilitas untuk memakai ketiga aksi tersebut. Layanan tombol cepat tidak membaca isi layar. Home dan senter tersedia langsung jika didukung perangkat.

## Pintasan dan lirik

Buka **Pilih pintasan menu** untuk memilih ikon yang muncul saat Andi diketuk. Pilih **Buka kartu musik** di Beranda untuk membuka ulang kartu. Jika pemutar membagikan durasi serta posisi, kartu menampilkan progres. Geser untuk berpindah bagian lagu jika pemutar mengizinkannya. Di kartu musik, ketuk ikon lirik untuk memunculkan panel di bawah judul, artis, dan CD. Setelah izin pencarian disetujui, Andi mencari lirik lagu aktif di LRCLIB menggunakan judul dan artis selama panel ditampilkan. Lirik mengikuti posisi lagu jika data waktu tersedia.

Jika muncul **Restricted setting**, dari tab **Izin** pilih **Buka info aplikasi Andi**, ketuk ⋮, pilih **Allow restricted settings**, lalu aktifkan akses yang diminta melalui Setelan Android. Setelah Aksesibilitas **Andi · Tombol cepat** aktif, tombol Daya, Kunci, dan Screenshot memanggil aksi sistem. Daya tetap meminta pilihan pada menu daya.
