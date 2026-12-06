# Poing! v0.1.0-alpha.37 — Best GB / Game Boy Color audio by default

The thirty-seventh signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.36, so it installs straight over alpha.36 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.37.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.37

One piece: the sound on GB and Game Boy Color — the other half of the audio work alpha.35 started on GBA.

- **GB and Game Boy Color games now get their own tone shaping — a 9 kHz filter built for their sound, plus the same soft limiter as GBA.** The resampler alpha.35 shipped already cleaned up the harshness on every system; this finishes the job for GB and GBC, so their square-wave music sounds its best instead of clipping on loud edges.
- **Always on, no toggle.** There is nothing to turn on and no new setting anywhere — the best sound is the default, and the GBA chain from alpha.35 is untouched.
- **What you should hear:** cleaner, brighter GB and GBC music, with loud moments clean instead of clipped. The device gate is your ear, against alpha.36 on the same game at the same moment.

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
