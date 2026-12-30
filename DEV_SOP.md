# Studio Development SOP

A reusable design, architecture, and release playbook derived from **Audium** so every future app—regardless of purpose—feels like it came from the same dev house.

> **How to use this document:** Copy `DEV_SOP.md` into a new repository or attach it to a kickoff prompt. Treat **MUST** items as house defaults and **per-app** items as configurable for the product's domain. When a new preference emerges during development, confirm whether to promote it into this SOP before adding it here.

---

## 1. Visual Design System

### Typography
- **Headings / Display / Titles:** **Plus Jakarta Sans** (bundled `.ttf` locally in `res/font/`, weights: Regular, Medium, SemiBold, Bold) with tight negative letter spacing on large sizes (`-0.6.sp` to `-0.3.sp`).
- **Body / UI Labels / Metadata:** **Inter** (bundled `.ttf` locally in `res/font/`, weights: Normal, Medium, SemiBold).
- Always load fonts locally rather than relying on downloadable runtime fonts.

### Shape & Motion
- **Material 3 Shape Scale:**
  - `extraSmall`: `10.dp`
  - `small`: `14.dp` (list rows, inner cards)
  - `medium`: `18.dp`
  - `large`: `24.dp`
  - `extraLarge`: `32.dp`
  - Primary settings/section cards use `20.dp` rounded corners with zero elevation and tonal container fills (`surfaceContainerLow`).
- **Shared Spring Physics (`Motion` object):**
  - Spatial layout shifts: `spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)`
  - Corner morphing: `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)`
  - Scale transitions: `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)`

### Color & Theming
- **Four Theme Modes:** `SYSTEM` ("Match device"), `LIGHT`, `DARK`, and `TRUE_BLACK` (pure `#000000` OLED backgrounds).
- **Separate OLED Toggle:** Include *"Use True Black for dark theme"* so users can pair pure black OLED surfaces with `SYSTEM` or `DARK` mode. Disable and show active when `TRUE_BLACK` is selected directly.
- **Dynamic Color Toggle:** Offer *"Use wallpaper colors (Material You)"* alongside the app's custom brand palette.
- **Brand Palette (Per-App Configurable):** Audium uses a **slate (`#2F586A`) & coral (`#F15D51`) & warm cream (`#F6F5F1`)** palette. Decide per project whether to reuse the house slate/coral palette or define a domain-specific palette with full Light, Dark, and True Black surface container ramps (`#000000`, `#0B0B0B`, `#121212`, `#1A1A1A`, `#232323`).
- **Semantic Accents:** Keep category/tag swatches paired as `(iconTint, containerColor, onContainerColor)` with dedicated Light and Dark/True Black variants so contrast remains crisp on every surface.
- **No Hardcoded UI Colors:** Reference `MaterialTheme.colorScheme` or centralized theme helpers inside composables.

### Empty States & Artwork
- **Theme-Adaptive Illustrations:** Never embed static raster images with hardcoded light/cream/white backgrounds for empty states. Build empty-state illustrations in pure Jetpack Compose **`Canvas`** driven strictly by `MaterialTheme.colorScheme` so they blend seamlessly into Light, Dark, True Black, and Dynamic Color modes.

### Statistics & Dashboard Screens *(House Standard)*
- **Expressive Color Bento:** Present summary metrics as an asymmetric bento grid (`22.dp` rounded cards) rather than uniform monochrome tiles.
- **Unique Theme-Adaptive Swatches:** Give every metric card its own distinct `(iconTint, containerColor)` swatch paired for Light, Dark, and True Black contrast—never repeat the same accent color across sibling stat cards.
- **Subtle `Canvas` Watermarks & Accent Bar:** Layer low-opacity (`~0.10–0.18` alpha) domain-relevant `Canvas` motifs (e.g., waveform ribbon on the hero card, check ring, broadcast arcs, folder, cloud, queue lines) clipped cleanly inside the card, paired with a crisp `4.dp` solid bottom accent bar matching the card's `iconTint`.

---

## 2. Navigation & Adaptive Layout

- **Customizable Bottom Navigation Bar:**
  - Allow users to reorder tabs and toggle tab visibility.
  - Enforce a safe minimum visible tab count (e.g., `MIN_VISIBLE_TABS`) and provide a **Reset** action in the Settings TopAppBar.
  - Hidden tabs remain reachable via a quick "Open" action inside Settings.
- **Responsive Form Factors:**
  - Edge-to-edge layout (`enableEdgeToEdge()`) with proper `WindowInsets` handling.
  - Replace the bottom `NavigationBar` with a side `NavigationRail` on expanded/tablet widths.
  - Cap wide single-column screens (e.g., Settings) with `Modifier.widthIn(max = 680.dp)` centered horizontally.

---

## 3. Standard Interaction Patterns

### Manual Sorting & Reordering *(House Standard)*
- **Preferred Method:** **Long-press drag-and-drop** via a shared reusable `ReorderableColumn` component (`detectDragGesturesAfterLongPress`).
- Do **not** use up/down arrow buttons for manual sorting unless a platform or accessibility constraint explicitly requires them.
- **Consistent Details:**
  - Visible drag handle (`Icons.Filled.DragIndicator`) with meaningful `contentDescription`.
  - Haptic feedback on pickup (`HapticFeedbackType.LongPress`) and on every position swap (`HapticFeedbackType.TextHandleMove`).
  - Subtle visual lift on drag (`zIndex(1f)`, `scale = 1.02f`, `shadowElevation = 6.dp`, elevated surface container tint).
  - Place `pointerInput` **before** `graphicsLayer` so drag deltas stay in un-transformed layout coordinates without jitter.
  - Account for vertical item spacing (`rowSpacingPx`) when shifting swap thresholds.
  - Persist the final order on drop.
- **When Multiple Sort Modes Exist:** Offer `FilterChip` selectors (e.g., *Newest first*, *Alphabetical*, *Manual*) and reveal the drag-and-drop list affordance when *Manual* is selected.

### View Mode Toggles
- For collection/category screens, keep the default browsable layout and offer a **List / Grid toggle** in the `TopAppBar` (`Icons.Filled.GridView` / `Icons.AutoMirrored.Filled.ViewList`).
- Persist the user's choice in DataStore preferences.
- Transition smoothly with `AnimatedContent` (fade + subtle scale).

### Background Work & Notifications
- Long-running user-initiated tasks (e.g., downloads, sync, exports) MUST show a silent, ongoing **progress notification** with:
  - Live progress percentage (or indeterminate while starting),
  - A working **Cancel** action,
  - Clean completion / failure states, and
  - Automatic notification dismissal when canceled or deleted in-app.
- **Offline Retention Presets:** Any app with offline downloads or caching should offer preset retention windows (e.g., *Last 2 days*, *Last 7 days*, *Last 30 days*, *All*), defaulting to **All** so user data is never pruned until they opt in.

---

## 4. Settings Architecture

- **Hub + Detail Structure:** Avoid giant scrolling Settings walls. Use a **Settings Hub** listing rounded category cards (`20.dp`), each with:
  - A tinted leading icon container (`42.dp`, `12.dp` radius),
  - A concise **Title Case** label (uppercased first letter of each major word, e.g., `Appearance`, `Navigation Bar`, `Offline Downloads`, `Subscriptions & Backup`). Individual setting options and helper text inside a screen may stay in natural sentence case.
  - A **live 1-line summary subtitle** reflecting current choices (e.g., `"Match device · Audium colors"`, `"5 of 5 tabs visible"`),
  - A trailing chevron navigating to a dedicated detail screen.
- **Logical Category Order:**
  1. Appearance
  2. Navigation Bar
  3. Core Feature / Storage (e.g., Offline Downloads)
  4. Primary Behavior (e.g., Playback)
  5. Integrations / Secondary Surfaces (e.g., Android Auto)
  6. Statistics / Insights
  7. Backup & Data Portability (e.g., Subscriptions & Backup)
  8. About (version + license)

---

## 5. Accessibility, Quality & Architecture

- **Touch Targets:** Minimum `48.dp × 48.dp` on all interactive controls. Size inner icons rather than shrinking `IconButton` / clickable containers.
- **Semantics & Testing:** Provide non-null `contentDescription` on meaningful icons/images and `snake_case` `Modifier.testTag(...)` on primary interactive controls.
- **Architecture:** Kotlin + Jetpack Compose + Material 3, MVVM (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`), DataStore for client preferences, clean modular files (avoid monolithic screens when extracting reusable UI like `ReorderableColumn`).
- **Time/Value Accuracy:** Display derived values truthfully in the UI (e.g., adjust remaining time estimates when playback speed changes).
- **Date-Stamped Export Filenames:** Any user-facing file export (backups, OPML, CSV, JSON, etc.) MUST include an ISO date stamp (`YYYY-MM-DD`, e.g., `audium_subscriptions_2026-12-30.opml`) so daily exports stay unique and easy to sort.
- **Zero Dead-End UI:** Never ship buttons or controls without real underlying behavior.

---

## 6. Versioning, Licensing & Release Workflow

- **License:** **GNU GPLv3** (include `LICENSE` and display license in Settings → About).
- **GitHub Releases & SemVer Tags:**
  - Tag official releases using strict SemVer without extra punctuation after `v`: **`vX.Y.Z`** (e.g., `v0.1.0`, `v1.0.0`).
  - Pre-releases include a hyphen suffix (e.g., `v0.1.0-alpha`, `v0.2.0-beta.1`); CI automatically marks them with `--prerelease` so `/releases/latest` always points to the newest stable build.
  - Note: GitHub Actions tag globs use glob syntax (`'v[0-9]*.[0-9]*.[0-9]*'`), not regex `+`.
- **Dual-Track Versioning (Play Store vs. GitHub):**
  - Keep `app/build.gradle.kts` reading optional CI overrides (`-PciVersionCode`, `-PciVersionName`) with local fallback defaults for Play Console internal testing uploads.
  - GitHub CI computes a monotonic `versionCode=$((100 + GITHUB_RUN_NUMBER))` so CI builds never collide with manual Play uploads.
- **Persistent CI Signing Key (`DEBUG_KEYSTORE_BASE64`):**
  - Never commit `debug.keystore` to a public repo, and never rely on CI generating a random fallback keystore per run (Android blocks in-place APK updates when signing keys change).
  - Store a single base64-encoded keystore in GitHub **Settings → Secrets and variables → Actions** as `DEBUG_KEYSTORE_BASE64`, and have `.github/workflows/build-apk.yml` decode it first (falling back to local `debug.keystore.base64`, then emitting a `::warning::` before generating a temporary key).
  - On ChromeOS or machines without a local JDK, generate it once inside a GitHub Codespace, write it to a temp file (`base64 -w 0 debug.keystore > key.txt && code key.txt`), copy with `Ctrl+A` / `Ctrl+C` (avoiding terminal line-wrap truncation), delete both temp files, and verify CI logs print `Decoded debug.keystore from DEBUG_KEYSTORE_BASE64 secret`.
- **README Standards:** Point users directly to `https://github.com/<owner>/<repo>/releases/latest` for official APKs and clearly distinguish dev artifacts from tagged releases.

---

## 7. Open Decisions & Future Additions

Items to confirm per project or revisit as preferences evolve:

- **Palette Policy:** Should future apps reuse Audium's slate & coral palette by default, or define a unique brand palette per app while preserving Light / Dark / True Black structure?
- **New Preferences Log:** *(When a new preference comes up during development, I'll ask before appending it here.)*
