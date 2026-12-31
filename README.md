# DocVault

A simple offline-first Android document organiser.

## Included
- Dark charcoal home screen with pastel category cards
- Family member filters: Me, Spouse, Mum, Dad, Child, Shared
- Import PDF and image documents using Android's file picker
- Open, share and delete saved document entries
- App PIN gate
- Password-encrypted backup and restore (`.dvbackup`)

## Build
1. Open this folder in Android Studio.
2. Allow Gradle sync and install the Android SDK 35 if prompted.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Install the generated debug APK on your Android phone.

## Important notes
- Documents selected from the Android file picker are referenced through Android document URIs. Keep the original files in place and do not revoke DocVault access.
- Backup copies the actual selected document contents into an AES-GCM encrypted backup. Restore imports document contents into app-private storage.
- The first version uses a simple local PIN gate. It is not yet a hardened biometric/key-store authentication system. Do not use this first build as the only storage for critical identity documents until tested.
- This source project has not been compiled in this environment. Gradle/Android Studio compilation and device testing are still required.
