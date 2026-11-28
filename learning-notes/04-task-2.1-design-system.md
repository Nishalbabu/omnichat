# Learning Journal — Task 2.1: Color System & Jetpack Compose Themes

**Date:** 2026-11-28  
**Milestone:** Create OMNICHAT's centralized dark design system (`Color.kt` and `Theme.kt`).

---

## 1. How the Material 3 Color System Works

Instead of hardcoding hex colors like `Color(0xFF6E93D6)` inside every screen, Material 3 organizes colors into **semantic roles**:

- **`background` / `onBackground`**: The canvas behind everything (`#0C0E12` charcoal) and text sitting on it (`#E6EAF2`).
- **`surface` / `onSurface` & `surfaceContainer*`**: Layered cards, sheets, and bars (`#13161D`, `#191D26`, `#212632`) slightly lighter than the background so depth feels natural without drop shadows.
- **`primary` / `onPrimary` / `primaryContainer`**: Main accent (Muted Blue `#6E93D6`) for key actions and active states, plus a darker tinted container (`#1B273D`) for subtle badges or chips.
- **`secondary` / `secondaryContainer`**: Complementary accent (Muted Violet `#9584D6` / `#251F3D`) to distinguish categories or platform tags calmly.
- **`outlineVariant` / `outline`**: Thin `1.dp` border colors (`#282F3D`, `#3A4356`) that separate surfaces cleanly without glassmorphism or gradients.

**The `on*` Naming Rule:** Every surface or accent has a paired `on*` color (for example, `primary` + `onPrimary`, `surface` + `onSurfaceVariant`) guaranteeing readable contrast everywhere.

---

## 2. How `OmniChatTheme` Works in Jetpack Compose

1. **`Color.kt` (`OmniChatColors`)** stores the raw color palette in one centralized object.
2. **`Theme.kt`** maps those raw colors into `OmniChatDarkColorScheme` (`darkColorScheme(...)`) and pairs them with `OmniChatShapes` and `OmniChatTypography`.
3. **`OmniChatTheme { ... }`** wraps our UI inside `MaterialTheme(colorScheme, shapes, typography)`.
4. **Behind the scenes (CompositionLocal):** Compose passes `MaterialTheme` down the entire UI tree automatically. Any child `@Composable` anywhere in the app can read `MaterialTheme.colorScheme.surface`, `MaterialTheme.shapes.large`, or `MaterialTheme.typography.headlineLarge`—and if we adjust a token in `Color.kt`, the entire app updates consistently.

---

## 3. Self-Check Questions
1. Why is `Color(0xFFE6EAF2)` (soft off-white) better than pure `#FFFFFF` on a `#0C0E12` charcoal background?
2. What is the difference between `Color.kt` (`OmniChatColors.MutedBlue`) and `MaterialTheme.colorScheme.primary`?
3. Why did we disable Android 12+ `dynamicColor` by default in `OmniChatTheme`?
