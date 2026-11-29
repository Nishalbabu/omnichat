# Learning Journal — Milestone 07: Live Telegram TDLib Integration

**Date:** 2026-11-28  
**Tasks Covered:** 7.1–7.8 (Research, Isolated Architecture, Official Authentication, Syncing Chats/History, Sending Messages, Reliability & Error Translation).

---

## 1. Isolated Integration Layer (`integration/telegram/`)
Compose UI screens never touch `TdApi` or `TdClient` directly:
- `TelegramCredentialsStore` reads `api_id` / `api_hash` either from ignored local `secrets.properties` (`BuildConfig`) or from user input encrypted with `KeystoreCryptoManager` (`AES/GCM/NoPadding`).
- `TelegramIntegrationManager` owns `TdClient`, subscribes to `updates` and `errors` on `Dispatchers.IO`, and pushes synced chats/messages into `OmniChatRepository` (Room).
- `TelegramMapper` converts `TdApi.Chat`, `TdApi.Message`, and `TdException` cleanly into OMNICHAT Room entities tagged `DataOriginLabel.INTEGRATION` (`tg_<chatId>`).

## 2. Official TDLib State Machine
TDLib drives login sequentially via `UpdateAuthorizationState`:
1. `AuthorizationStateWaitTdlibParameters` → `TdClient.init()` passes `apiId`, `apiHash`, and private app storage paths (`filesDir/tdlib`).
2. `AuthorizationStateWaitPhoneNumber` → calls `SetAuthenticationPhoneNumber(phone, null)`.
3. `AuthorizationStateWaitCode` → calls `CheckAuthenticationCode(otp)`.
4. `AuthorizationStateWaitPassword` *(if 2FA is enabled)* → calls `CheckAuthenticationPassword(password)`.
5. `AuthorizationStateReady` → fetches `GetMe()`, loads `ChatListMain`, syncs recent chats/history, and subscribes to live `UpdateNewMessage`.

## 3. Reliability & Error Handling (Task 7.8)
- `LoadChats` returns `404` when all chats are already loaded locally—`syncMainChats()` catches `404` gracefully instead of showing an error.
- `TelegramMapper.formatTelegramError(...)` translates `FLOOD_WAIT_X`, invalid phone/OTP/2FA errors, and `401` session expiration into clear human-readable messages.
- `proguard-rules.pro` keeps `org.drinkless.tdlib.**` and `io.github.tdlibandroid.**` intact under R8 so release builds never strip JNI signatures.
