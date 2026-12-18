# DAEMON Changelog

All compiled release APKs from `v1.1` onward are archived in [`APK/`](./) alongside [GitHub Releases](https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases).

## v1.4 — Stable & Latest (`versionCode 5`)

- **Minimal UI Redesign Across Every Section**: softened structural hairlines, removed noisy `##` prefixes and dotted leaders across section headers and spec tables, replaced heavy solid bottom navigation blocks with crisp underline indicators and a cleaner `+` center button.
- **Today, Stats & Library Polish**: streamlined Core hero metadata, converted Daily Quest into a subtle chip, replaced chunky week-strip blocks with clean selected day pills and minimal completion bars, trimmed redundant habit subtitles, rounded telemetry charts & Month Calendar indicators, and removed the redundant Library category dot-matrix banner.
- **Profile, Core, Help & About Cleanup**: made Core skins, sound packs, header emblems, flex card frames, and the 60-level path cleanly collapsible by group, converted heavy bordered Help feature boxes into crisp minimal demo rows, simplified About & License blocks, and updated live repository links.

## v1.3 (`versionCode 4`)
- **Startup Crash Fix & Hardening**: resolved immediate launch `NullPointerException` (`DaemonViewModel` flow initialization ordering), hardened `TimerForegroundService` Android 12+ foreground promotion & lifecycle recovery, made habit/routine/session/archive bottom sheets cleanly scrollable on compact screens, and preserved Profile sub-section state across navigation.
- **Quick Actions Command Bar**: live natural-phrase interpreter (`done water`, `focus 25`, `back up`, `light mode`) with single-tap preview alongside advanced command syntax.
- **250 Unique Lucide Icons**: expanded monochrome 24dp vector catalog with zero duplicates across 10 categories.
- **12 Habit Session Templates & Persistent Timers**: dedicated `breathe`, `focus`, `study`, `read`, `workout`, `stretch`, `meditate`, `journal`, `hydrate`, `sleep`, `tidy`, and `code` modes with `SlideToComplete`, keep-screen-on toggle, and `START_STICKY` foreground service rehydration.
- **10-Stage Living Core & Level 60 Progression**: `Spark` → `Orb` → `Drone` → `Fusion` → `Sentinel` → `Automaton` (blinks & tap-reactive) → `Titan` → `Arcane` → `Phoenix` → `Mythic` (morphing 3D lattice), plus 34+ level unlockables spaced ≤ 3 levels apart.
- **Compact 6×4 Trophies & Celebrations**: 24 tiered achievements across 6 families with full-screen dot-shockwave celebration and 1080×1080 PNG sharing.
- **9:16 Flex Card, Interactive Help & Spotlight Guide**: one-second Core hold opens a customizable 9:16 profile card with PNG save/share; expanded About & interactive `[ try it ]` Help modules; 6-step spotlight onboarding tour; accurate pre-habit calendar coverage & grammar fixes.

## v1.1 (`versionCode 2`)
- Monochrome CLI architecture built with Kotlin, Jetpack Compose, and Room (`100%` offline-first).
- Pure Dark, Light, and Follow-System monochrome palettes with bundled JetBrains Mono typography and 229 Lucide vector icons.
- Living Dot-Matrix Core reactor with daily operational states, 5 habit modes, CLI command bar, guided routines, telemetry charts, PNG report export, 16-category habit library, JSON/CSV backup, and 3 Jetpack Glance home-screen widgets.
