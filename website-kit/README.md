# Audium Companion Website — Handoff Kit

Everything in `website-kit/` is extracted directly from the Audium Android app so you can spin up a matching companion product website in a new project in minutes.

## What's Inside

| File | Purpose |
| --- | --- |
| `tokens.json` | Exact hex tokens (Brand, Light, Dark, OLED True Black, 10 folder icon swatches), typography (`Plus Jakarta Sans` + `Inter`), and shape radii |
| `theme.css` | Drop-in CSS custom properties for `:root`, `[data-theme="dark"]`, and `[data-theme="true-black"]` |
| `content.json` | Ready-to-import copy: hero, tagline, 8 core features, 5 app tabs, privacy/permissions specs, and FAQ |
| `assets/audium_icon.svg` | Crisp vector app icon (favicon / header logo) |
| `assets/audium_icon_monochrome.svg` | Single-color `currentColor` logo mark for footers or themed UI |
| `assets/audium_icon.jpg` | High-res raster version of the live Android launcher icon |
| `assets/audium_hero_banner.jpg` | 16:9 brand hero artwork (`#2F586A` slate + `#F15D51` waves + `#EDECE8` folder) |
| `assets/audium_auto_feature.jpg` | 16:9 editorial artwork for the Android Auto section |
| `assets/audium_offline_feature.jpg` | 16:9 editorial artwork for the Offline Downloads section |
| `assets/illustration_folders.jpg` | In-app empty-state illustration for folder organization |
| `assets/illustration_downloads.jpg` | In-app empty-state illustration for offline downloads |

## Real App Screenshots Checklist

Because the Android cloud build environment has no emulator/ADB for automated screen capture, grab these 6 crisp real screenshots from the Streaming Emulator (or your test phone) and drop them into your web project's `public/screenshots/` folder:

1. **`home.png`** — Home tab showing Continue Listening (with live squiggly progress), Suggested for You, and Latest Episodes
2. **`folders.png`** — Folders tab showing colored quick-jump pills, coral-red unread badges, and topic cover-art shelves
3. **`player_dark.png`** — Full player sheet open in Dark or True Black mode showing the wavy seek bar and morphing Play/Pause button
4. **`shows_grid.png`** — Shows tab in Grid view with unread badges and colored folder dots
5. **`discover_preview.png`** — Discover search result with the live RSS preview sheet open
6. **`settings_nav.png`** — Settings showing Appearance themes (Light / Dark / True Black) and Navigation bar customization

## One-Click Starter Prompt for Your New Website Project

Copy and paste this into the first message of your new AI Studio web project, then upload or paste `tokens.json`, `content.json`, `theme.css`, and the files from `assets/`:

> Build a modern, minimalist companion product website for **Audium**, an Android podcast player centered around custom color-coded topic folders, a personalized Home feed, offline downloads, and native Android Auto support. Use the exact brand palette from the uploaded `tokens.json` / `theme.css` (`#2F586A` deep ocean slate, `#F15D51` coral red, `#F6F5F1` warm cream light surface, `#101A1F` slate dark mode, and `#000000` OLED True Black), paired with **Plus Jakarta Sans** headings and **Inter** body text. Include a working **Light / Dark / True Black** theme switcher in the header so visitors can preview Audium's real themes, a hero section using `audium_hero_banner.jpg` and `audium_icon.svg`, a responsive feature showcase highlighting the items in `content.json`, dedicated sections for **Android Auto** (`audium_auto_feature.jpg`) and **Offline Downloads & OPML** (`audium_offline_feature.jpg`), a folder-color swatch preview strip (all 10 folder colors), a real screenshot gallery with clean placeholder frames ready for my 6 emulator captures, a privacy & permissions summary, an interactive FAQ accordion, and a clean Beta signup / download CTA section with links placeholder for Play/APK/GitHub.
