# Poing! v0.1.0-alpha.39 — Atomic save writes + 64 MB import cap

The thirty-ninth signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.38, so it installs straight over alpha.38 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.39.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.39

Two small pieces of data safety, nothing you have to learn or turn on.

- **Saves are written atomically now.** Battery saves, save states, and the RetroAchievements sidecar all go through a temp-file + rename write, so if the app is killed mid-write the old file stays intact — never a torn save. A failed write reports failure instead of leaving a half-written file or a stale temp behind.
- **Imports are capped at 64 MB.** A file over the cap is refused with a plain message — "File too large — over the 64 MB import limit." — instead of being loaded whole into memory. The cap covers the file itself and the ROM inside a .zip, so a small zip holding a huge uncompressed ROM is refused too. Every commercial GB / GBC / GBA game is at most 32 MB, so the cap is twice the largest real game. Folder imports count over-large files separately in the summary.
- **Nothing else changes.** Library names + Rename, audio, display, RetroAchievements, and controls are exactly as alpha.38 left them.

## What is in it

- Library with game import (.gb / .gbc / .gba / .zip), BIOS card (BIOS optional, never gated), custom covers, and cover art from libretro-thumbnails with a visible fetch status line and Retry.
- Player: touch + gamepad, pause, save states with thumbnails + auto-save on quit, fast-forward / slow motion, rewind, cheats, per-game control layouts, playtime + Save Manager, input display, haptics, cartridge sensors, screenshot + video capture, Cartridge Surgery panel, themed fps counter (Dev stats, movable in the layout editor).
- RetroAchievements: login, Achievement Center (points, recent unlocks, per-game progress), badges, leaderboards, rich presence, in-game RA indicator, per-game library progress, rarity tiers and unlock history with a web API key, live progress bars, Search for Help, closest-first sort, HUD pin, rarity pop-up variants, screenshot on unlock.
- Display: Jade (GB), Prism (GBC), Dusk (GBA) chains, each per handheld; edge smoothing per handheld as an alternative, never stacked. A shader-only reconstruction experiment hides behind seven taps on the Settings version footer, off by default.
- Settings → Updates: checks GitHub releases and, on your tap only, downloads and installs the next build.
- Licences screen lists every library in the app (mGBA MPL-2.0, rcheevos MIT, inih BSD-3-Clause, libretro header, fonts OFL, Kotlin/AndroidX Apache 2.0).

## Not in it yet

- Link cable (Phase 7 — deferred until after beta).
- No ROMs, BIOS files, or download links, ever. Poing! is not affiliated with or endorsed by Nintendo.
