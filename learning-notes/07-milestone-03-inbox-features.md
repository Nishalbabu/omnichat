# Learning Journal — Milestone 03 (Tasks 3.3–3.8): Complete Inbox UI

**Date:** 2026-11-28  
**Milestones Covered:** Conversation item decomposition, original platform glyphs, unread edge cases, pinning & sorting, filter chip counts, and informative empty states.

---

## 1. Task 3.3 — Reusable Conversation Item (`ConversationItem.kt`)
Instead of keeping one giant row function, we broke `ConversationCard` into small, focused composables:
- `ContactAvatar` — Initials badge styled with the platform's muted accent ring.
- `ContactNameText` — Truncates long names cleanly (`maxLines = 1`, `TextOverflow.Ellipsis`, `Modifier.weight(1f, fill = false)`).
- `PlatformTag` — Original geometric emblem + platform name.
- `ConversationTimestamp` — Highlights in primary muted blue when unread.
- `MessagePreviewText` — Single-line snippet with clear read/unread contrast.
- `PinToggleButton` — Compact `"Pin"` / `"Pinned"` action pill.
- `UnreadBadge` — Shows formatted unread counts.

## 2. Task 3.4 — Original Platform Identification (`PlatformIdentity.kt`)
- OMNICHAT never copies proprietary third-party icons or logos.
- Instead, `OriginalPlatformGlyph` draws clean geometric shapes with Compose `Canvas` (`Path`, `drawCircle`, `drawRoundRect`, `drawLine`) tinted with `OmniChatColors.MutedBlue` and `OmniChatColors.MutedViolet`.

## 3. Task 3.5 — Unread Badges & Edge Cases
- `formatUnreadCount(count: Int): String?` handles every case cleanly:
  - `count <= 0` → returns `null` (so `UnreadBadge` renders nothing!).
  - `1..99` → exact string (`"1"` .. `"99"`).
  - `> 99` → caps at `"99+"` so wide numbers never deform the circular pill.
- Accessibility: `Modifier.semantics { contentDescription = "$count unread messages" }` helps screen readers announce the exact count.

## 4. Task 3.6 — Pinned Conversations & Sorting
- `ConversationItem` includes `isPinned: Boolean` and `sortTimestampMillis: Long`.
- `filterAndSortConversations(...)` applies:
  ```kotlin
  .sortedWith(
      compareByDescending<ConversationItem> { it.isPinned }
          .thenByDescending { it.sortTimestampMillis }
  )
  ```
  So pinned threads **always stay at the top**, while both pinned and unpinned groups remain ordered by newest activity.

## 5. Task 3.7 — Inbox Filters & Derived State
- `computeFilterCounts(conversations)` derives exact counts for `All`, `Unread`, `Personal`, `Groups`, and `Work` inside `remember(conversations)`.

## 6. Task 3.8 — Informative Empty States
- `EmptyInboxState` distinguishes:
  1. Completely empty inbox (no conversations yet).
  2. Empty search matches (with a one-tap **Clear search** button).
  3. Empty filter tab like Unread/Groups (with a one-tap **Show all** button).
