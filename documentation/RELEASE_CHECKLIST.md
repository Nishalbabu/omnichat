# OMNICHAT Release Readiness Checklist (Task 12.7)

Do **not** publish publicly until every item below is completed and verified on a physical device:

## Technical & Build Checks
- [x] Original adaptive launcher icon & notification icon created (no proprietary logos)
- [x] R8 code shrinking & resource shrinking enabled for `release` build (`app/build.gradle.kts`)
- [x] `android:allowBackup="false"` configured in `AndroidManifest.xml`
- [x] Automated JVM unit tests passing
- [ ] Generate private release `.jks` keystore locally (never commit to Git) and back up securely offline
- [ ] Sign and install release APK on a physical Android device (Android 8.0+ and Android 13+)
- [ ] Run Android Studio **Profiler** / LeakCanary / Compose layout checks on physical hardware

## Privacy, Policy & Legal Checks
- [ ] Complete professional legal review of `documentation/PRIVACY_AND_LEGAL_REVIEW.md` (India DPDP Act 2023 + privacy policy hosting URL)
- [ ] Verify Google Play **NotificationListenerService** policy declaration & screencast video
- [ ] Complete Telegram `api_id`/`api_hash` setup + TDLib JNI integration (Milestone 07) or keep TDLib clearly disabled/marked planned if shipping notification-only MVP first
- [ ] Complete Meta App Review & Business Verification before enabling any Business/Creator Graph API connectors
