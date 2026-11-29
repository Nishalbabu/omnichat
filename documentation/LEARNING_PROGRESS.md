# Learning Progress

Tracking what you have learned, implemented, and what remains for hands-on device practice.

## Current Stage
- **Focused Telegram (TDLib) Client + Productivity Tools:** Transitioned to a pure Telegram client using official TDLib (`io.github.tdlib-android:0.1.3`), Telegram-first onboarding, quote replies, real `Sent`/`Read` status tracking, Photo/Document attachment uploads, Saved Messages, Follow-up Reminders, Unified Search, and Dark/Light themes. Verified (`Debug` + `Release` R8) with `22` passing JVM unit tests.

## What Has Been Covered in Learning Notes
- **Environment & Project Structure:** [01-environment-setup.md](../learning-notes/01-environment-setup.md), [01-project-structure.md](../learning-notes/01-project-structure.md), [02-task-1.1-initial-android-project.md](../learning-notes/02-task-1.1-initial-android-project.md), [03-task-1.2-apk-build-and-logcat.md](../learning-notes/03-task-1.2-apk-build-and-logcat.md)
- **Design System & Inbox UI:** [04-task-2.1-design-system.md](../learning-notes/04-task-2.1-design-system.md), [05-task-3.1-inbox-ui-lazycolumn-state.md](../learning-notes/05-task-3.1-inbox-ui-lazycolumn-state.md), [06-task-3.2-search-functionality.md](../learning-notes/06-task-3.2-search-functionality.md), [07-milestone-03-inbox-features.md](../learning-notes/07-milestone-03-inbox-features.md)
- **Chat Interface & Navigation:** [08-milestone-04-chat-interface.md](../learning-notes/08-milestone-04-chat-interface.md)
- **Room Database & SQL:** [09-milestone-05-database-fundamentals.md](../learning-notes/09-milestone-05-database-fundamentals.md)
- **Android Notifications & RemoteInput:** [10-milestone-06-notifications-and-remoteinput.md](../learning-notes/10-milestone-06-notifications-and-remoteinput.md)
- **Telegram TDLib Integration:** [12-milestone-07-telegram-tdlib.md](../learning-notes/12-milestone-07-telegram-tdlib.md)
- **Unified Messaging Router, Room `MIGRATION_1_2` & Slack Web API:** [13-milestone-08-09-messaging-and-slack.md](../learning-notes/13-milestone-08-09-messaging-and-slack.md)
- **Productivity, Keystore & Release:** [11-milestone-10-12-features-security-release.md](../learning-notes/11-milestone-10-12-features-security-release.md)

## Next Hands-On Practice for You
1. Connect a physical Android 8.0+ phone via USB (or enable BIOS VT-x + AEHD for the emulator) and run through [TEST_PLAN_AND_CHECKLIST.md](../testing/TEST_PLAN_AND_CHECKLIST.md).
2. Read through the `learning-notes/` files at your own pace and test modifying a small composable (like adding a new sample conversation or reminder preset).
3. When ready to connect real Telegram (`Milestone 07`), register `api_id` and `api_hash` on `my.telegram.org` before adding native TDLib bindings.
