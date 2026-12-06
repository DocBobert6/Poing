# Poing! v0.1.0-alpha.43 — TTL-gated NoMatch re-check

The forty-third signed alpha of Poing!, the standalone Game Boy / Game Boy Color / Game Boy Advance emulator for Android (mGBA core, one app, arm64-v8a only).

**Install first — read this:** this alpha is signed with the same release key as alpha.1 through alpha.42, so it installs straight over alpha.42 — no uninstall needed, saves and settings carry over. It will **not** install over the debug builds (different key). Uninstall the debug build first. Uninstalling wipes local saves (battery saves + save states); RetroAchievements progress is server-side and safe.

## Download

The signed APK is attached to this release: `poing-v0.1.0-alpha.43.apk` (size + SHA-256 in the Build section below).

## What changed in alpha.43

A game the cover index has no art for is now re-checked on a schedule, instead of never — or on every open.

- **TTL-gated NoMatch re-check.** A NoMatch record now carries when the game was checked and which index it was checked against. A game with no art is re-checked when its 7-day TTL expires, or sooner when the cover index changes (new art added upstream). A fresh NoMatch against the same index still restores with no network, exactly as before — and the manual refresh row in Settings still re-checks coverless games on demand; the TTL gates the automatic re-check only. Records written before this build are undated and migrate on first restore, so there is no fetch storm on the first open after the update.
- **Candidate, not a fix.** This is a candidate for the still-open fetch-on-open issue — a game that matched nothing being re-fetched on every open would be fixed by this gate — but until the game the diagnostic names is reported, it stays a candidate, not a fix.
- **Nothing else changes.** Blurred cover wash, Racing mode, manual cover-index refresh, library names + Rename, atomic save writes, the 64 MB import cap, audio, display, RetroAchievements, and controls are exactly as alpha.42 left them.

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
