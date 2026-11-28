# Learning Journal — Milestone 06: Android Notification Engine & RemoteInput

**Date:** 2026-11-28  
**Topics Covered:** `NotificationListenerService`, explicit user consent, package identification, grouping, data minimization, and `RemoteInput` quick replies.

---

## 1. Notification Access & User Consent (Tasks 6.1–6.2)
- Android protects notifications tightly: an app **cannot** declare a regular permission and silently read other apps' notifications.
- The user must explicitly enable OMNICHAT inside **Settings → Notification access** (`Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`), and we explain the benefits and technical limits clearly beforehand in `NotificationAccessScreen`.

## 2. How `NotificationListenerService` Works (Tasks 6.3–6.6)
- `OmniChatNotificationListenerService` extends Android's `NotificationListenerService` and registers `BIND_NOTIFICATION_LISTENER_SERVICE` in `AndroidManifest.xml`.
- When Android posts a notification (`onNotificationPosted(sbn)`), `NotificationParser`:
  1. Ignores OMNICHAT's own notifications (`selfPackageName`).
  2. Ignores ongoing alerts (`FLAG_ONGOING_EVENT`) and Android group summary wrappers (`FLAG_GROUP_SUMMARY`).
  3. Checks `SupportedMessagingApps` so unknown/non-messaging apps are discarded immediately.
  4. Builds a normalized `groupingKey` (`"$packageName::$normalizedSender"`) so updated notifications group into one thread and `existsDuplicate(...)` prevents duplicate rows.

## 3. What Notification Access Can and Cannot Do (Task 6.7)
- Captured messages are stored locally in Room tagged **`DataOriginLabel.NOTIFICATION`** — never disguised as full API history.
- Notification Access **never** reads old chat history or private databases of WhatsApp, Instagram, Messenger, or Discord.

## 4. `RemoteInput` Quick Replies (Task 6.8)
- Some messaging apps attach a `RemoteInput` inline-reply `Notification.Action` to their notification.
- `NotificationReplyRegistry` stores that `PendingIntent` + `RemoteInput` **strictly in memory** while the notification remains active and clears it in `onNotificationRemoved(sbn)`.
- When active, OMNICHAT lets you send a reply back through the source app's notification action; if the notification was dismissed or doesn't expose `RemoteInput`, OMNICHAT transparently tells you and saves locally instead.
