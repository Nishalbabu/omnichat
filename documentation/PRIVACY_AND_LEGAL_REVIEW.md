# Privacy, Data-Flow & Legal Review Checklist (Task 11.9)

**Disclaimer:** This technical inventory documents OMNICHAT's data handling for engineering transparency and preparation. It is **not formal legal advice**—items marked *"Requires Legal Review"* must be reviewed by a qualified legal professional before public Play Store distribution.

---

## 1. Data-Flow & Permission Inventory

| Data / Permission | Source | Storage Location | Purpose | User Control |
| :--- | :--- | :--- | :--- | :--- |
| **Sample / Local Test Conversations & Messages** | In-app seed & user test composer | Local SQLite via Room (`omnichat.db`) | Learning, UI preview, offline testing | Clearable in Settings |
| **Incoming Messaging Notifications** | `NotificationListenerService` *(opt-in via Android OS Settings)* | Local Room DB tagged `NOTIFICATION` (only supported messaging packages; minimal fields: sender, snippet, timestamp, package) | Unified notification inbox & `RemoteInput` quick reply | Explicit OS consent; revocable anytime; clear notification history in Settings |
| **Quick Reply Intent (`RemoteInput`)** | Active Android `StatusBarNotification` action | Volatile in-memory map only (never written to disk) | Sends reply through the originating app's official notification action | User initiates every reply explicitly |
| **Follow-up Reminders** | User-created in-app | Local Room DB + Android `POST_NOTIFICATIONS` *(opt-in on Android 13+)* | Local reminder notification at user-selected time | Delete/cancel anytime |
| **Account/Token Metadata** | Future official OAuth/TDLib flows | Encrypted via Android Keystore (`AES/GCM/NoPadding`) | Secure session persistence | Disconnect & wipe in Settings |

**What OMNICHAT does NOT do:**
- No telemetry, ad SDKs, analytics trackers, or third-party cloud backups (`android:allowBackup="false"`).
- No AI processing or external server sync of private notifications.
- No scraping or unauthorized background access to other apps' private databases.

---

## 2. India DPDP Act (2023) Alignment Checklist

1. **Free, Specific, Informed, Unambiguous Consent:** Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`) and Notification Posting (`POST_NOTIFICATIONS`) are requested separately with clear plain-language explanation screens before opening OS permission dialogs.
2. **Privacy Notice Accessibility:** Privacy Policy & Data Notice must be accessible in-app (and before public release, translated into English + applicable Eighth Schedule languages as required under DPDP Rules—*Requires Legal Review*).
3. **Data Minimization & Storage Limitation:** Only minimal display fields (title, snippet, timestamp, source platform) are stored from permitted notifications; ongoing/system notifications and non-messaging apps are discarded immediately.
4. **Right to Erasure & Easy Withdrawal:** Settings provides one-tap deletion of notification logs and full local data reset, plus a direct shortcut to revoke Notification Access in Android Settings.
5. **Age / Parental Consent & Legal Sign-off:** *Requires Legal Review* to confirm applicability of DPDP Fiduciary obligations, minor/VPC requirements, and Google Play **QueryAllPackages / NotificationListener** policy disclosures prior to Play Store publication.

---

## 3. Platform Terms & Play Store Review Items (*Requires Professional / Store Review*)
- Google Play policy justification for `BIND_NOTIFICATION_LISTENER_SERVICE` (must prove core unified-notification functionality).
- Meta App Review & Business Verification if Business/Creator messaging APIs are added later.
- Telegram `api_id` / `api_hash` distribution compliance and Boost 1.0 attribution notice if TDLib native binaries are bundled later.
