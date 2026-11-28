# Learning Journal — Milestone 04 (Tasks 4.1–4.6): Chat Interface & Navigation

**Date:** 2026-11-28  
**Milestones Covered:** Jetpack Navigation Compose, Chat header & back action, incoming/outgoing message bubbles, keyboard-aware composer, local test sending, attachment UI placeholders, and responsive spacing.

---

## 1. Navigation Between Inbox and Chat (`MainActivity.kt`)
- `NavHost` + `rememberNavController()` manages screen history safely (including hardware Back button).
- Passing `"chat/{conversationId}"` keeps routes lightweight: instead of stuffing a whole `ConversationItem` into a URL, we pass only the `id` string and read live data from `OmniChatViewModel`.

## 2. Incoming vs. Outgoing Message Bubbles (`ChatComponents.kt`)
- Incoming bubbles align `Alignment.CenterStart` on `surfaceVariant`, while outgoing bubbles align `Alignment.CenterEnd` on `primaryContainer`.
- `Modifier.widthIn(max = 310.dp)` prevents bubbles from stretching uncomfortably across wide tablets/landscape screens.
- Every bubble clearly displays its **origin badge** (`Sample` or `Local Test`) alongside its timestamp so test messages never impersonate real platform delivery.

## 3. Keyboard & Scroll Behavior
- `Modifier.navigationBarsPadding().imePadding()` pushes `MessageComposer` smoothly above the Android keyboard when typing.
- `LaunchedEffect(messages.size)` calls `listState.animateScrollToItem(messages.lastIndex)` so newly sent local messages appear immediately at the bottom.

## 4. Attachment Placeholders (Task 4.5)
- `AttachmentPlaceholderSheet` uses Material 3 `ModalBottomSheet` for **Image**, **Document**, and **Audio / Other file** UI options, explicitly stating that uploads require a connected integration.
