# Learning Journal — Milestones 10–12: Local Features, Keystore Security & Release Prep

**Date:** 2026-11-28  
**Topics Covered:** Unified search, saved messages, follow-up reminders, archive, Android Keystore (`AES/GCM/NoPadding`), R8 release builds, and app signing.

---

## 1. Productivity Features Built on Room (Milestone 10)
- **Unified Search (`MessageDao.searchMessages`):** Joins `messages` and `conversations` in SQLite to search local message text and contact names across stored chats.
- **Saved Messages (`SavedMessageEntity`):** Star/unstar messages inside any chat thread and browse bookmarks from the **Saved** tab.
- **Follow-Up Reminders (`FollowUpReminderEntity` + `ReminderScheduler`):** Schedules local `AlarmManager.setAndAllowWhileIdle` reminders paired with Android 13+ `POST_NOTIFICATIONS` checks.
- **Archive & Restore (`isArchived`):** Keeps the active inbox focused without deleting history.
- **Appearance & Privacy Settings:** Toggle dark charcoal vs. light theme (`AppPreferences`) and review/delete local data anytime.

## 2. Android Keystore Security (Milestone 11)
- `KeystoreCryptoManager` creates a 256-bit `AES/GCM/NoPadding` secret key inside Android's hardware/OS-backed **`AndroidKeyStore`**.
- The encryption key never leaves the Keystore and is never hardcoded in source code.
- `android:allowBackup="false"` prevents Android's automatic cloud backup from uploading local SQLite data externally.

## 3. Debug vs. Release Builds & App Signing (Milestone 12)
- **Debug Build (`assembleDebug`):** Unminified, fast compile, signed automatically with a local debug key (`debug.keystore`) for testing only.
- **Release Build (`assembleRelease`):** Enables R8 code shrinking (`isMinifyEnabled = true`) and unused resource shrinking (`isShrinkResources = true`) using `proguard-rules.pro` to make the APK smaller and harder to inspect.
- **Signing Keys Warning:** Never commit `.jks` or `.keystore` files to Git! Store your release keystore safely offline with encrypted backups before publishing to Google Play.
