# OMNICHAT

**All conversations. One place.**

**OMNICHAT** is a privacy-first, zero-cost-development Android unified messaging organizer built with Kotlin, Jetpack Compose, Material 3, Room, and official Android APIs (`NotificationListenerService`, `RemoteInput`, `AndroidKeyStore`).

> **Transparency Note:** OMNICHAT strictly distinguishes `Sample`, `Local Test`, `Notification`, and future `Connected` integration data. It uses zero AI assistants, zero scraping, zero unofficial self-bots, and zero copied third-party branding.

---

## Setup & Build Instructions

1. **Requirements:** Android Studio (`2026.2.2+`), JDK 21 (`JAVA_HOME`), Android SDK (`compileSdk 37`, `minSdk 26`).
2. **Open Project:** Open `E:\Development\OMNICHAT\android-app` in Android Studio or build via CLI:
   ```powershell
   cd E:\Development\OMNICHAT\android-app
   .\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
   ```
3. **Run on Device:** Connect an Android 8.0+ phone with **USB Debugging** enabled (or configure VT-x + AEHD for the Android Emulator) and click **Run (▶)**.

---

## Workspace Structure

- [`android-app/`](./android-app) — Kotlin + Jetpack Compose + Room + Navigation Compose project (`com.omnichat.app`)
- [`documentation/`](./documentation) — Progress trackers, ADRs, technology notes, privacy/legal review, and release checklist
- [`learning-notes/`](./learning-notes) — Step-by-step beginner learning journal (`01` through `11`)
- [`architecture/`](./architecture) — System architecture overview (`omnichat-architecture.md`)
- [`designs/`](./designs) — Dark charcoal + muted blue/violet Material 3 design system specs
- [`integrations/`](./integrations) — Official Telegram TDLib & Meta/Discord/Slack feasibility research
- [`testing/`](./testing) — Automated & manual device verification plan
- [`assets/`](./assets) — Non-code asset workspace

## Progress & Documentation

- [Project Progress](./documentation/PROJECT_PROGRESS.md)
- [Learning Progress](./documentation/LEARNING_PROGRESS.md)
- [Technology Notes](./documentation/TECHNOLOGY_NOTES.md)
- [Architecture Decisions](./documentation/ARCHITECTURE_DECISIONS.md)
- [Known Issues](./documentation/KNOWN_ISSUES.md)
- [Privacy & Legal Review](./documentation/PRIVACY_AND_LEGAL_REVIEW.md)
- [Release Checklist](./documentation/RELEASE_CHECKLIST.md)
- [Architecture Overview](./architecture/omnichat-architecture.md)
- [Telegram TDLib Research](./integrations/01-telegram-tdlib-research.md)
- [Platform Feasibility Matrix](./integrations/02-platform-feasibility-matrix.md)
- [Test Plan & Checklist](./testing/TEST_PLAN_AND_CHECKLIST.md)
