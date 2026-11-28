# Telegram TDLib Integration Research (Milestone 07 — Task 7.1)

**Status:** Researched against official Telegram & TDLib documentation (implementation deferred until local DB, notifications, and developer credentials are configured).

---

## 1. What TDLib Is & Licensing
- **TDLib (Telegram Database Library)** is Telegram's official, cross-platform C++ client library used to build authorized third-party Telegram clients.
- **License:** **Boost Software License 1.0** (permissive open source; allows distribution in open-source or commercial apps without royalties, keeping the copyright notice intact).
- **Official References:**
  - [TDLib GitHub Repository](https://github.com/tdlib/td)
  - [TDLib API Documentation](https://core.telegram.org/tdlib/docs/)

---

## 2. Credentials Required (`api_id` & `api_hash`)
- Every Telegram client requires developer credentials obtained from [my.telegram.org](https://my.telegram.org) under **API development tools**.
- **OMNICHAT Rule:** Never commit `api_id` or `api_hash` to Git or hardcode them inside Kotlin source files. Inject them only at local build/runtime configuration time via ignored `secrets.properties` / encrypted storage.

---

## 3. Architecture & Authentication Flow
TDLib works asynchronously using JNI bindings (`libtdjson.so`) and emits sequential `UpdateAuthorizationState` events:

1. `AuthorizationStateWaitTdlibParameters` → Call `setTdlibParameters` (`api_id`, `api_hash`, app-private `database_directory`, `files_directory`, `device_model`, `system_version`, `application_version`).
2. `AuthorizationStateWaitPhoneNumber` → Prompt user for phone number (`setAuthenticationPhoneNumber`) or QR login (`requestQrCodeAuthentication`).
3. `AuthorizationStateWaitCode` → User enters OTP code (`checkAuthenticationCode`).
4. `AuthorizationStateWaitPassword` *(if 2FA enabled)* → User enters cloud password (`checkAuthenticationPassword`).
5. `AuthorizationStateReady` → Authorized; app can call `getChats`, `getChatHistory`, and `sendMessage`.

---

## 4. Technical & Policy Notes for OMNICHAT
- **Technically & legally permitted:** Building a personal Telegram client using TDLib + official user authentication is explicitly permitted by Telegram.
- **Keep isolated:** All TDLib JNI bindings and session files belong in a dedicated `:telegram-integration` / `integration/telegram/` package outside the main UI, mapped cleanly into OMNICHAT's `ConversationEntity` and `MessageEntity` models with `DataOriginLabel.INTEGRATION`.
