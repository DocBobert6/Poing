# Poing! v0.1.0-alpha.42 — Blurred cover wash on library tiles

The forty-second signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.41, so it installs straight over alpha.41 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.42.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.42

The library tiles got their own blurred wash — each row and grid cell now sits on a blurred, darkened copy of that game's own box art.

- **Blurred cover wash, on library tiles.** The background behind a row's cover tile + title, and behind a grid cell's tile + title, is a blurred, darkened copy of that game's box art. It is generated once from the cover, cached on disk, and deleted with the game — a replaced cover (custom cover set, re-download) regenerates it instead of showing the old wash. Games without art keep the existing fallback background, unchanged. The wash is darkened 85% so the white row title stays readable on it, and the action buttons (Cover / Saves / Remove) stay on the black surface outside the wash, so their contrast is exactly as before.
- **Nothing else changes.** Racing mode, manual cover-index refresh, library names + Rename, atomic save writes, the 64 MB import cap, audio, display, RetroAchievements, and controls are exactly as alpha.41 left them.

## What is in it

- Library with game import (.gb / .gbc / .gba / .zip), BIOS card (BIOS optional, never gated), custom covers, and cover art from libretro-thumbnails with a visible fetch status line and Retry; each tile sits on a blurred wash of its own box art.
- Player: touch + gamepad, pause, save states with thumbnails + auto-save on quit, fast-forward / slow motion, rewind, cheats, per-game control layouts, playtime + Save Manager, input display, haptics, cartridge sensors, screenshot + video capture, Cartridge Surgery panel, themed fps counter (Dev stats, movable in the layout editor).
- RetroAchievements: login, Achievement Center (points, recent unlocks, per-game progress), badges, leaderboards, rich presence, in-game RA indicator, per-game library progress, rarity tiers and unlock history with a web API key, live progress bars, Search for Help, closest-first sort, HUD pin, rarity pop-up variants, screenshot on unlock.
- Display: Jade (GB), Prism (GBC), Dusk (GBA) chains, each per handheld; edge smoothing per handheld as an alternative, never stacked. A shader-only reconstruction experiment hides behind seven taps on the Settings version footer, off by default.
- Settings → Updates: checks GitHub releases and, on your tap only, downloads and installs the next build.
- Licences screen lists every library in the app (mGBA MPL-2.0, rcheevos MIT, inih BSD-3-Clause, libretro header, fonts OFL, Kotlin/AndroidX Apache 2.0).

## Not in it yet

- Link cable (Phase 7 — deferred until after beta).
- No ROMs, BIOS files, or download links, ever. Poing! is not affiliated with or endorsed by Nintendo.
