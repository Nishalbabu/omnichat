# Architecture Decisions

## ADR-001: Workspace Location (`E:\Development\OMNICHAT`)
- **Date:** 2026-11-28
- **Decision:** Place the OMNICHAT workspace at `E:\Development\OMNICHAT` instead of `D:\Development\OMNICHAT` because no `D:\` drive exists and `E:\` has 1,391.6 GB free.

## ADR-002: Keep Existing Android Studio & SDK; Add Git and Temurin JDK 21 LTS
- **Date:** 2026-11-28
- **Decision:** Keep existing Android Studio `2026.2.2` and Android SDK intact; install Git `2.56.1` and Eclipse Temurin JDK `21.0.13.1` LTS for clean CLI Gradle builds.

## ADR-003: Zero-Cost, Official-API-Only, Privacy-First Constraints
- **Date:** 2026-11-28
- **Decision:** Strictly separate `SAMPLE`, `LOCAL_TEST`, `NOTIFICATION`, and future `INTEGRATION` records; never implement scraping, self-bots, AI assistants, or unauthorized APIs.

## ADR-004: KSP `2.3.14` for Room `2.8.5` with AGP `9.5.0` Built-In Kotlin
- **Date:** 2026-11-28
- **Decision:** Use KSP2 (`2.3.14`) instead of KSP `2.2.10-2.0.2`.
- **Reason:** KSP `2.2.10-2.0.2` triggered AGP `9.5.0`'s built-in Kotlin `kotlin.sourceSets` restriction; KSP `2.3.14` supports AGP 9 natively without suppressing safety checks.

## ADR-005: Defer Live TDLib & Slack OAuth Until Developer Credentials & Device Testing
- **Date:** 2026-11-28
- **Decision:** Implement full honest capability modeling (`PlatformCapabilityCatalog`), official research docs (`integrations/`), and Android `NotificationListenerService` + `RemoteInput` now, while deferring live TDLib JNI / Slack OAuth network flows until the developer provides private credentials (`api_id`/`api_hash`, OAuth client ID) and tests on a physical device.
- **Reason:** Avoids fake integrations, hardcoded secrets, or unverified network code.
