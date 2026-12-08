# Pic2PDF

Pic2PDF is a native Android app that turns images into PDFs. Import and preview images, crop pages, configure the PDF, and find previously generated documents in My PDFs.

[Google Play](https://play.google.com/store/apps/details?id=com.neopulsar.pic2pdf)

## Development

The app uses Kotlin and Jetpack Compose. Open the repository in Android Studio, sync Gradle, and run `app` on Android 7.0 (API 24) or newer. Run `./gradlew :app:assembleDebug` to build a debug APK.

The import, crop, preview, export, and document library screens are organized under `app/src/main/java/com/neopulsar/pic2pdf/features`.
