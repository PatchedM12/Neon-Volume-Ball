# Volume Ball v1.0.0

Project Android native Kotlin dengan dua varian APK:
- **Edge Swipe**: deteksi 3 swipe cepat di area tepi kiri/kanan. Jeda lebih dari 1 detik mereset hitungan.
- **Floating Ball**: tombol mengambang 35dp, dapat digeser, lalu redup menjadi 35% setelah 4 detik.

## Target
- Android minimum 6.0 (API 23); diuji sasaran untuk Android 9.
- ABI dibatasi ke `armeabi-v7a` (32-bit ARM).
- Target SDK 28 agar lebih sesuai dengan perangkat Android lama.

## Build melalui GitHub Actions
1. Buat repository GitHub baru.
2. Upload seluruh isi ZIP ini ke root repository.
3. Buka tab **Actions**.
4. Pilih workflow **Build Volume Ball APKs** lalu tekan **Run workflow** (atau push ke branch `main`).
5. Setelah selesai, buka hasil run dan unduh artifact **VolumeBall-APKs**.
6. Di dalam artifact ada APK Edge dan Floating.

Build lokal (butuh JDK 17 dan Gradle 8.9):
```bash
gradle :app:assembleEdgeDebug :app:assembleFloatingDebug
```

## Izin saat pertama kali
- Buka app dan tekan **AKTIFKAN VOLUME BALL**.
- Izinkan **Display over other apps / Tampil di atas aplikasi lain**.
- Untuk varian Edge, gesek dari tepi kiri atau kanan layar. Area deteksi transparan selebar 12dp dapat berbenturan dengan gesture navigasi sistem.
- Untuk varian Floating, ketuk bola untuk membuka panel; geser untuk memindahkannya.

## Device Administrator
Tombol aktivasi admin bersifat opsional. Android Device Administrator **tidak membuat aplikasi mustahil dihapus**. Pengguna tetap dapat menonaktifkan admin lalu uninstall. Admin tidak dipakai untuk mengunci perangkat atau melakukan tindakan lain.

## Catatan penting / keterbatasan versi awal
- Ini adalah source project awal (debug APK), belum ditandatangani sebagai release APK.
- Edge mode menggunakan overlay transparan di sisi layar; beberapa ROM/launcher dapat membatasi overlay atau gesture tepi.
- Reboot otomatis dicoba melalui BOOT_COMPLETED jika izin overlay masih aktif. MIUI dapat memerlukan izin Autostart dan pengecualian penghemat baterai secara manual.
- Menghapus cache biasanya tidak menghapus data/pengaturan. Menghapus data aplikasi atau uninstall akan menghapus konfigurasi.
- Volume notification dan ringtone bisa digabung oleh beberapa versi Android/ROM.
- Panel menggunakan kontrol native Android; tampilan dapat sedikit berbeda antar perangkat.
- Untuk rilis publik, tambahkan signing config dan uji di perangkat fisik sebelum dipakai sehari-hari.
