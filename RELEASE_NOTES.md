# Poing! v0.1.0-alpha.38 — Library names + Rename

The thirty-eighth signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.37, so it installs straight over alpha.37 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.38.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.38

One piece: the library stops showing the cryptic ROM header titles, and you can rename a game yourself.

- **Library rows now show a proper name, in this order: your rename first, then the cover-art title, then the filename, then the ROM header title as a last resort.** "AGB KIRBY AM" and "DW 3" are gone — a game with cover art shows the name the art index gives it (e.g. "Tetris (World)"), and one without shows its filename. No re-import needed; names you already have just get friendlier.
- **Rename: long-press any row or grid cell and pick Rename.** A dialog opens pre-filled with the name the row shows now; save it and the new name sticks — it survives restarts and re-imports, and the list re-sorts under the new name. Saving an empty name clears the rename back to the automatic name. Cover / Saves / Remove stay exactly where they were, as the inline links.
- **Nothing else changes.** The cover matcher itself is untouched (only which name is displayed changes), and audio, display, RetroAchievements, and controls are exactly as alpha.37 left them.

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
