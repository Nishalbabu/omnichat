# Learning Journal — Task 3.2: Search Functionality

**Date:** 2026-11-28  
**Milestone:** Enhance OMNICHAT's local search bar with rotation-safe state, keyboard Search handling, focus styling, and edge-case tests.

---

## 1. What We Improved on Top of Task 3.1
- **Rotation-safe query state (`rememberSaveable`):** `searchQuery` in `InboxScreen.kt` now uses `rememberSaveable { mutableStateOf("") }` so typed text survives screen rotation or Android configuration changes.
- **Keyboard Search Action (`ImeAction.Search`):** `InboxSearchBar` uses `KeyboardOptions(imeAction = ImeAction.Search)` and `KeyboardActions(onSearch = { focusManager.clearFocus() })` so tapping Search on the phone keyboard hides the keyboard cleanly.
- **Focus Border Feedback:** `Modifier.onFocusChanged` changes the search field border (`outline`) and magnifying-glass icon tint (`primary`) while typing.
- **Sample Match Feedback:** When `searchQuery.trim()` is non-empty, `InboxScreen` displays how many **sample** matches were found (clearly distinguishing local sample data from future database or real integration data).

---

## 2. Solutions to Step 5 Self-Check Questions
1. **Why does `"   "` (spaces only) show all conversations?** Because `filterConversations` calls `searchQuery.trim()`, turning `"   "` into `""`, so `trimmedQuery.isEmpty()` evaluates to `true`.
2. **Why doesn't `"coffee"` match Priya Nair when `Work` is selected?** `filterConversations` requires **both** `matchesFilter && matchesSearch`. Priya Nair is in `Personal`, so `matchesFilter` is `false` while `Work` is selected.
3. **Making state survive rotation:**
   ```kotlin
   var searchQuery by rememberSaveable { mutableStateOf("") }
   ```

---

## 3. Verification
- Verified with `InboxFilterTest` unit tests (6 cases: All, Unread, Personal/Groups/Work, contact/message/platform search, combined filter + search, whitespace-only & padded whitespace queries, partial words) and `assembleDebug`.
