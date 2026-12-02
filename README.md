# Billing Security Lab 3.2 — Android source project

Open the extracted project folder in Android Studio with JDK 17, Android SDK 35 and Gradle 8.9 (AGP 8.7.3). Allow Gradle sync to download dependencies. Use the Build menu to generate a debug APK, or run `gradle :app:assembleDebug` with Gradle 8.9 installed. Expected output: `app/build/outputs/apk/debug/app-debug.apk`. This archive does not include a Gradle wrapper or compiled APK.

The Android app bundles the v3.2 synthetic simulator and runs without Termux or internet. The manifest has no network permission. The original model retains its 30-day local window, 1 GB simulated per run and 100 GB simulated total. The local limits can be reset by clearing app storage and are not tamper-proof. Export uses Android's document picker. No live network measurement, carrier interaction or billing bypass. Android build and installation have not been tested here; only file structure and JavaScript simulation logic were checked.
