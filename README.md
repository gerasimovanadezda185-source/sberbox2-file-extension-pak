# File Extention Pak

An Android TV-friendly file type inspector for SberBox 2. Choose a file to see
its display name, extension, MIME type, and detected file family. The app reads
only the selected file's name and content type; it does not upload or modify it.

The APK targets Android 5.0 (API 21) and later and includes both standard and
Leanback launcher entries.

## Build

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk ./build.sh
```

The SDK must include Android API 23, `aapt`, `zipalign`, `apksigner`, and the
legacy `dx` compiler. The script also supports the Ubuntu/Debian Android SDK
packages. The installable signed APK is written to
`dist/File-Extention-Pak-SberBox2.apk`.
