# OMNICHAT Application Architecture

## Architectural Pattern: MVVM + Repository + Clean Separation

```text
┌──────────────────────────────────────────────────────────┐
│                 Jetpack Compose UI Layer                 │
│  InboxScreen • ChatScreen • SavedMessages • Reminders   │
│  NotificationAccess • Capabilities • Settings            │
└──────────────────────────┬───────────────────────────────┘
                           │ StateFlow<UiState> / Events
                           ▼
┌──────────────────────────────────────────────────────────┐
│                   ViewModel Layer                        │
│                 OmniChatViewModel                        │
└──────────────────────────┬───────────────────────────────┘
                           │ suspend fun / Flow<T>
                           ▼
┌──────────────────────────────────────────────────────────┐
│                  Repository Layer                        │
│                 OmniChatRepository                       │
│   Combines local Room storage + data origin labeling     │
└───────┬──────────────────────────┬───────────────────────┘
        │                          │
        ▼                          ▼
┌───────────────────┐    ┌─────────────────────────────────┐
│   Room Database   │    │   Android Notification Engine   │
│  (SQLite Local)   │    │  NotificationListenerService    │
│  • Conversations  │    │  • Supported package matching   │
│  • Messages       │    │  • Grouping & deduplication     │
│  • Contacts       │    │  • RemoteInput quick reply      │
│  • Accounts       │    └─────────────────────────────────┘
│  • SavedMessages  │
│  • Reminders      │    ┌─────────────────────────────────┐
└───────────────────┘    │  Security & Keystore Layer      │
                         │  KeystoreCryptoManager (AES-GCM)│
                         └─────────────────────────────────┘
```

## Core Architectural Rules
1. **Strict Origin Tracking (`DataOriginLabel`):** Every conversation and message is labeled `SAMPLE`, `LOCAL_TEST`, `NOTIFICATION`, or `INTEGRATION`.
2. **Offline-First Local Storage:** Room serves as the single source of truth for UI state via reactive `Flow`.
3. **No Fake Integrations:** Platform capability indicators reflect real technical & policy constraints (see `integrations/02-platform-feasibility-matrix.md`).
