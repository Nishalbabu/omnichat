# Learning Journal — Task 3.1: Inbox UI, Composables, LazyColumn & State Management

**Date:** 2026-11-28  
**Milestone:** Build OMNICHAT's dark inbox screen UI with reusable composables and sample data.

---

## 1. Reusable Composables
Instead of writing one giant 300-line function, we split the inbox into small, single-purpose `@Composable` functions in `InboxComponents.kt`:
- `InboxTopBar` — Displays `"OMNICHAT"`, unread summary, and the profile icon button.
- `InboxSearchBar` — Reusable search input field with a clear (`Close`) button.
- `InboxFilterRow` — Horizontal `LazyRow` of filter chips (`All`, `Unread`, `Personal`, `Groups`, `Work`).
- `ConversationCard` — One conversation row combining `ContactAvatar`, `PlatformTag`, contact name, last message preview, timestamp, and `UnreadBadge`.
- `EmptyInboxState` — Clean feedback card when no conversations match.

**Why split them?** Smaller composables are easier to read, test, preview, and reuse later on tablet layouts or search screens.

---

## 2. How `LazyColumn` Works
If you used a regular `Column` for 1,000 messages, Android would measure and build all 1,000 cards at once—wasting memory and slowing scrolling.

**`LazyColumn`** works like a smart conveyor belt:
- It **only composes and renders rows currently visible on screen** (plus a small scroll buffer).
- Passing **`key = { it.id }`** to `items(...)` tells Compose the unique identity of every row so filtering or reordering animates smoothly without mixing up row state.

---

## 3. State Management in Jetpack Compose
Compose UI is **declarative**: the screen is always a function of its current state.

1. **`remember { mutableStateOf(...) }`**
   - `mutableStateOf("")` creates an observable state box (`searchQuery`, `selectedFilter`). Whenever its value changes, Compose automatically **recomposes** (redraws) only the parts of the UI that read it.
   - `remember { ... }` keeps that value alive across redraws instead of resetting back to `""` on every keystroke.
2. **State Hoisting (Unidirectional Data Flow)**
   - `InboxScreen` owns `searchQuery` and `selectedFilter`, passes the **current values down** (`query = searchQuery`, `selectedFilter = selectedFilter`), and passes **event callbacks back up** (`onQueryChange = { searchQuery = it }`, `onFilterSelected = { selectedFilter = it }`).
   - Child composables like `InboxSearchBar` and `InboxFilterRow` stay **stateless** and easy to reuse!

---

## 4. Self-Check Questions
1. Why did we pass `key = { it.id }` inside `LazyColumn`'s `items(...)` block?
2. What happens if you write `var searchQuery = mutableStateOf("")` **without** `remember` inside a `@Composable`?
3. In **State Hoisting**, why does `InboxSearchBar` receive `query: String` and `onQueryChange: (String) -> Unit` instead of owning `searchQuery` itself?
