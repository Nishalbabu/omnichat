# Platform Integration Feasibility Analysis (Milestone 09 — Tasks 9.1–9.6)

Based strictly on official platform documentation and terms of service—never using scraping, unofficial APIs, or self-bots.

---

## 1. Platform-by-Platform Official Findings

### Telegram (TDLib)
- **Official path:** TDLib (Boost 1.0 license) + user-authorized login (`api_id`, `api_hash`, phone/OTP/2FA).
- **Capabilities:** Full chat list, message history, sending, receiving, media, and read state for personal accounts.
- **Constraints:** Requires native TDLib Android binaries (`libtdjson.so`) and developer API keys stored outside source control.
- **Category:** **Fully supported** *(once TDLib JNI binaries & `api_id`/`api_hash` are configured)*.

### Slack (Slack Web API + OAuth 2.0)
- **Official path:** Slack OAuth 2.0 (`oauth.v2.access`) + Slack Web API (`https://slack.com/api/...`) with workspace approval and user/bot scopes.
- **Capabilities:** Reading authorized channel/DM messages and posting replies within approved workspaces.
- **Constraints:** Requires workspace installation/OAuth approval; cannot silently access unapproved workspaces.
- **Category:** **Partially supported** *(workspace-scoped OAuth integration + Notification/RemoteInput fallback)*.

### WhatsApp (WhatsApp Business Platform Cloud API)
- **Official path:** Meta's Cloud API is **strictly for business accounts** (requires Meta Business Portfolio + Business Verification; a consumer phone number cannot stay active on the personal WhatsApp app and Cloud API simultaneously).
- **Operational limits:** 24-hour customer-care reply window; pre-approved Message Templates outside 24 hours; **no API access to personal consumer WhatsApp chats**.
- **Category:** **Notification-only** *(for personal Android users via Android `NotificationListenerService` + `RemoteInput` when provided by WhatsApp notifications; Cloud API applies only if a user connects a separate verified WhatsApp Business API account)*.

### Instagram (Instagram Messaging API)
- **Official path:** Graph API / Instagram API with Instagram Login (`instagram_business_basic`, `instagram_business_manage_messages`), requiring Meta App Review + Business Verification for public release.
- **Constraints:** **Business & Creator (Professional) accounts only**; **personal Instagram accounts are unsupported**. User must message first; 24-hour reply window (7 days with `HUMAN_AGENT` tag); no Primary/General folder metadata.
- **Category:** **Notification-only** *(for personal accounts; Business/Creator API is partially feasible only after Meta App Review)*.

### Facebook Messenger (Messenger Platform API)
- **Official path:** Graph API with `pages_messaging`, `pages_manage_metadata`, `pages_read_engagement` using Page Access Tokens + Meta Business Verification & App Review.
- **Constraints:** **Facebook Pages only**—no API access to personal Messenger chats, 24-hour messaging window, Page-Scoped User IDs (PSIDs).
- **Category:** **Notification-only** *(for personal Messenger accounts; Page messaging only for business pages)*.

### Discord (Official Bot API & OAuth2)
- **Official path:** Discord Developer Portal Bot accounts & OAuth2.
- **Critical Policy Restriction:** Automating a normal personal user account ("self-bot") is **strictly forbidden** by Discord's Terms of Service and can result in permanent account ban.
- **Category:** **Notification-only** *(for personal user DMs/notifications on Android; official Bot accounts only inside servers where the user installs/authorizes the bot)*.

---

## 2. Feasibility Summary Table (Task 9.6)

| Platform | Personal Account API? | Official Supported Path | OMNICHAT Category |
| :--- | :--- | :--- | :--- |
| **Telegram** | ✅ Yes (via TDLib) | TDLib + Phone/OTP/2FA | **Fully supported** *(requires TDLib JNI + `api_id`/`api_hash`)* |
| **Slack** | ⚠️ Workspace OAuth | Slack Web API + OAuth 2.0 | **Partially supported** *(workspace OAuth + Notification fallback)* |
| **WhatsApp** | ❌ No | Business Cloud API only (requires Business Verification & separate number) | **Notification-only** *(for personal accounts)* |
| **Instagram** | ❌ No | Professional (Business/Creator) accounts only + Meta App Review | **Notification-only** *(for personal accounts)* |
| **Facebook Messenger** | ❌ No | Facebook Pages only (`pages_messaging`) + App Review | **Notification-only** *(for personal accounts)* |
| **Discord** | ❌ Forbidden (no self-bots) | Official Bot API in authorized servers only | **Notification-only** *(for personal accounts)* |

---

## 3. Architectural Decision (Task 9.7)
- OMNICHAT will **never** implement fake connectors, self-bots, or scraping.
- Every platform clearly surfaces its real capability tier inside the app (`IntegrationCapability`: `FULL_API_PLANNED`, `WORKSPACE_OAUTH_PLANNED`, or `NOTIFICATION_AND_REMOTE_REPLY`), and unsupported actions are never displayed as functional.
