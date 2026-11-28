# Learning Journal — Milestone 05: Database Fundamentals & Room

**Date:** 2026-11-28  
**Topics Covered:** SQL tables/rows/columns/foreign keys, Room (`@Entity`, `@Dao`, `@Database`), `suspend` functions, reactive `Flow`, and the Repository pattern.

---

## 1. Why OMNICHAT Needs Local Storage (Task 5.1)
Right now, if you close OMNICHAT and reopen it, any local test message you sent or conversation you pinned resets back to `SampleInboxData`. A real messaging organizer needs local storage on the phone so:
- Conversations, messages, contacts, saved items, and reminders survive app restarts.
- Searches work instantly offline.
- Sensitive user data stays local on-device instead of relying on third-party cloud servers.

## 2. SQL Fundamentals in Plain English
- **Database:** An organized filing cabinet (`omnichat.db` SQLite file on the phone).
- **Table:** One drawer in the cabinet (e.g., `conversations`, `messages`, `contacts`, `platform_accounts`, `saved_messages`, `follow_up_reminders`).
- **Column:** A named property (`id`, `contact_name`, `last_message`, `is_pinned`).
- **Row:** One actual record (e.g., `"conv_1"`, `"Aarav Mehta"`, ...).
- **Primary Key:** Unique ID identifying each row (`id`).
- **Foreign Key (Relationship):** Links a row in `messages` (`conversation_id`) back to its parent row in `conversations` (`id`), so deleting a conversation can cascade cleanly and queries stay fast with an **Index**.

## 3. How Room Works in Android
Google's **Room** library sits cleanly on top of SQLite and checks your SQL queries **at compile time** (so typos fail during build instead of crashing on a user's phone!):
1. **`@Entity`:** Kotlin `data class` representing a database table.
2. **`@Dao` (*Data Access Object*):** Interface declaring `@Insert`, `@Update`, `@Query`, `@Delete` methods:
   - `suspend fun` — runs one-off writes off the main UI thread using Kotlin Coroutines.
   - `Flow<List<...>>` — a live stream that automatically emits fresh rows whenever the database changes!
3. **`@Database`:** Ties entities and DAOs together into `OmniChatDatabase`.
4. **Repository (`OmniChatRepository`):** Sits between `ViewModel` and `DAO` so the UI never knows or cares whether data came from Room, notifications, or an API.
