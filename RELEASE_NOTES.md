# Poing! v0.1.0-alpha.41 — Racing mode in the layout editor

The forty-first signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.40, so it installs straight over alpha.40 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.41.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.41

One small preset, for racing games — one tap in the layout editor, per game.

- **Racing mode, in the layout editor.** A new Racing mode row sets, together: the joystick in the left slot, a 30% dead zone, and proportional steering on — and grows the stick to 160dp, so there is a wider neutral area to steer in. Turning it off clears all three back to Global and restores the stick to 144dp — unless you resized the stick by hand meanwhile, in which case your size stays. The row shows On whenever the three values are the racing set, even if you set them by hand in the rows below. Per-game only: it lives in the pause-menu layout editor, not in Settings.
- **Nothing else changes.** Manual cover-index refresh, library names + Rename, atomic save writes, the 64 MB import cap, audio, display, RetroAchievements, and controls are exactly as alpha.40 left them.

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
