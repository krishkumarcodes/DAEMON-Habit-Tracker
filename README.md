<div align="center">

<img src=".github/assets/banner.svg" alt="DAEMON — Offline CLI Habit Tracker" width="100%" />

<h1>DAEMON &nbsp;<code>[Offline CLI Habit Tracker]</code></h1>

<a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases/latest">
  <img src="https://img.shields.io/badge/release-v1.4%20stable%20%7C%20latest-F5F5F5?style=flat-square&labelColor=0C0C0C" alt="Latest Stable Release v1.4" />
</a>
<a href="LICENSE">
  <img src="https://img.shields.io/badge/license-MIT-262626?style=flat-square&labelColor=0C0C0C&color=F5F5F5" alt="MIT License" />
</a>
<img src="https://img.shields.io/badge/android-8.0%2B%20(API%2026)-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="Android 8.0+" />
<img src="https://img.shields.io/badge/kotlin-Jetpack%20Compose-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="Kotlin and Jetpack Compose" />
<img src="https://img.shields.io/badge/network-100%25%20offline-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="100% Offline" />

<br /><br />

<a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases/latest/download/DAEMON-v1.4.apk">
  <img src=".github/assets/download-btn.svg" alt="Download DAEMON v1.4 Stable Latest APK" width="600" />
</a>

<br />

<sub><b>Latest Stable Build:</b> <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases/latest"><code>v1.3 (Stable / Latest)</code></a> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases/latest/download/DAEMON-v1.4.apk">Direct APK</a> &nbsp;·&nbsp; <a href="APK/DAEMON-v1.4.apk">Repo APK</a> &nbsp;·&nbsp; <a href="APK/CHANGELOG.md">Changelog</a></sub>

<br /><br />

<img src=".github/assets/glyphs.svg" alt="DAEMON Animated Glyph Telemetry" width="100%" />

</div>

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `$ cat README.md`

**DAEMON** (`Offline CLI Habit Tracker`) is a pure monochrome, terminal-inspired habit tracker and personal discipline engine for Android. Built natively with **Kotlin**, **Jetpack Compose**, and **Room**, it runs 100% on-device with zero accounts, zero cloud tracking, and zero visual clutter.

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 01 // Download & Releases`

### Latest Stable Release (Recommended)

| Version | Status | Package | Notes |
| :--- | :--- | :--- | :--- |
| **`v1.4`** | `STABLE · LATEST` | [**`DAEMON-v1.4.apk`**](https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/releases/latest/download/DAEMON-v1.4.apk) &nbsp;([mirror](APK/DAEMON-v1.4.apk)) | Minimal UI redesign across every screen, cleaner cards & navigation · [`CHANGELOG`](APK/CHANGELOG.md) |

> **Seamless Upgrade Guarantee:** Allow installs from your browser or file manager on Android 8.0+ (API 26+). Every release from `v1.1` onward shares the same signing key (`com.showden.daemon`) and automatic Room database migrations so newer versions install directly over older ones without losing habits, streaks, XP, or backups.

### Previous Releases (Archive)

| Version | Status | Quick Download | Changelog |
| :--- | :--- | :--- | :--- |
| `v1.3` | `ARCHIVED` | <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/raw/main/APK/DAEMON-v1.3.apk"><img src=".github/assets/download-btn-v1.3.svg" alt="Download DAEMON v1.3 APK" width="196" /></a> | [v1.3 Notes](APK/CHANGELOG.md#v13-versioncode-4) |
| `v1.1` | `ARCHIVED` | <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/raw/main/APK/DAEMON-v1.1.apk"><img src=".github/assets/download-btn-v1.1.svg" alt="Download DAEMON v1.1 APK" width="196" /></a> | [v1.1 Notes](APK/CHANGELOG.md#v11-versioncode-2) |

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 02 // Core Capabilities`

```text
[▮] HABIT ENGINE        5 modes: CHECK · COUNT · AMOUNT · TIMER · NEGATIVE
[▮] 12 SESSIONS         Breathe · Focus · Study · Read · Workout · Stretch · Meditate · Journal · Hydrate · Sleep · Tidy · Code
[▮] LIVING CORE         10-stage dot-matrix reactor (Spark -> Mythic, Lv 1..60) with tap reactions
[▮] QUICK ACTIONS       Plain-phrase command bar with live preview & Levenshtein hints
[▮] FLEX CARD           Press-and-hold Core (1s) for 9:16 shareable/saveable telemetry PNG card
[▮] TROPHIES 6x4        24 tiered achievements with milestone celebration overlay & 1:1 PNG share
[▮] TELEMETRY           7D/30D/90D/1Y/ALL charts, contribution heatmaps, & PNG report export
[▮] 250 LUCIDE ICONS    Zero-duplicate monochrome 24dp vector catalog + 16-category Library
[▮] GLANCE WIDGETS      3 monochrome home-screen widgets (Today · Core · 12-Week Heatmap)
[▮] DATA OWNERSHIP      Schema-validated JSON backup preview/restore & CSV log exports
```

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 03 // Quick Actions Bar`

Open the in-app **Quick Actions** bar to control habits with natural phrases or CLI syntax:

```bash
$ done water                     # Complete matching daemon (+10 XP)
$ focus read 25                  # Start persistent 25m session for matching daemon
$ add "read" 20 pages daily      # Spawn a COUNT/AMOUNT/TIMER/CHECK daemon
$ skip gym                       # Preserve streak on an intentional skip day
$ stats week                     # Jump to telemetry (week | month | 90d | year | all)
$ light mode                     # Switch palette (dark | light | system)
$ back up                        # Trigger schema-validated JSON backup export
$ help                           # Print command syntax & examples
```

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 04 // Monochrome Design Tokens`

DAEMON uses zero decorative accent colors—hierarchy comes strictly from contrast, `1dp` hairlines, and **JetBrains Mono**:

| Token | Dark (`#000000`) | Light (`#FFFFFF`) | Role |
| :--- | :--- | :--- | :--- |
| `bg` | `#000000` | `#FFFFFF` | Primary OLED / Paper canvas |
| `surface` | `#0C0C0C` | `#F6F6F6` | Elevated sheets, cards, & terminal boxes |
| `hairline` | `#262626` | `#E2E2E2` | `1dp` structural borders & dividers |
| `ink` | `#F5F5F5` | `#0A0A0A` | Primary monospace text, icons, & active fill |
| `dim` | `#8C8C8C` | `#6B6B6B` | Secondary labels, timestamps, & inactive nodes |

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 05 // Architecture`

Clean **MVVM + Domain** Android project structured under `com.showden.daemon`:

```text
DAEMON-Habit-Tracker/
├── APK/
│   ├── CHANGELOG.md                     # Versioned release notes
│   ├── DAEMON-v1.4.apk                  # Latest stable signed APK
│   ├── DAEMON-v1.3.apk                  # Archived v1.3 signed APK
│   └── DAEMON-v1.1.apk                  # Archived v1.1 signed APK
└── app/src/
    ├── main/java/com/showden/daemon/
    │   ├── DaemonApplication.kt         # App graph, channels & WorkManager init
    │   ├── MainActivity.kt              # Edge-to-edge host & intent routing
    │   ├── data/
    │   │   ├── DaemonRepository.kt      # Single source of truth across Room v2 & prefs
    │   │   ├── db/                      # Room v2 migrations, DAOs & session configs
    │   │   └── prefs/                   # Jetpack DataStore preferences & card frames
    │   ├── domain/
    │   │   ├── AchievementEngine.kt     # 6x4 trophy catalog, migration & evaluation
    │   │   ├── BackupManager.kt         # Schema-validated JSON v1/v2 & CSV export/import
    │   │   ├── CommandParser.kt         # Natural phrase & CLI tokenizer + suggestions
    │   │   ├── DateCalculator.kt        # Custom day-reset & timezone day mapping
    │   │   ├── LibraryCatalog.kt        # 16-category presets with session styles
    │   │   ├── StatsCalculator.kt       # Completion rates, heatmaps & reports
    │   │   ├── StreakCalculator.kt      # Uptime math with skips, pauses & shields
    │   │   └── XpAndLevelCalculator.kt  # Lv 1..60 XP curve, 10 Core stages & unlocks
    │   ├── service/
    │   │   ├── TimerForegroundService.kt# Persistent START_STICKY timer & boot recovery
    │   │   ├── ReminderScheduler.kt     # Exact alarms, boot recovery & rollover
    │   │   └── SoundEffects.kt          # Terminal synth / CRT / mechanical / cipher tones
    │   ├── ui/
    │   │   ├── DaemonAppRoot.kt         # Root scaffold, celebrations & spotlight guide
    │   │   ├── DaemonViewModel.kt       # Unidirectional UI state & celebration queue
    │   │   ├── components/              # CLI sheets, 10-stage core, spotlight & celebrations
    │   │   ├── icons/                   # 250 unique Lucide vector icon registry
    │   │   ├── navigation/              # Type-safe Kotlin Serialization routes
    │   │   ├── screens/
    │   │   │   ├── sessions/            # 12 dedicated interactive session templates
    │   │   │   ├── FlexCardOverlay.kt   # 9:16 Flex Card live preview & PNG exporter
    │   │   │   ├── ProfileCoreAndTrophies.kt # Lv 1..60 Core path & 6x4 trophies
    │   │   │   ├── ProfileAboutAndHelp.kt    # Interactive About & try-it Help panels
    │   │   │   └── ...                  # Today, Stats, Library, Profile, Detail, Timer
    │   │   └── theme/                   # Monochrome palettes & JetBrains Mono type
    │   └── widget/
    │       └── DaemonWidgets.kt         # Jetpack Glance Today, Core & Heatmap widgets
    └── test/java/com/showden/daemon/    # Unit & Robolectric domain/UI tests
```

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 06 // Build From Source`

### Prerequisites

- **JDK 11+**
- **Android SDK 36** (via Gradle CLI or any Android IDE)

### Local Build & Test

```bash
# Clone the repository
git clone https://github.com/krishkumarcodes/DAEMON-Habit-Tracker.git
cd DAEMON-Habit-Tracker

# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 07 // Developer`

<div align="left">
<table>
  <tr>
    <td align="center" width="110">
      <a href="https://github.com/krishkumarcodes">
        <img src="https://github.com/krishkumarcodes.png" width="80" style="border-radius: 8px;" alt="Showden GitHub Avatar" />
      </a>
    </td>
    <td>
      <b>Showden</b> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes"><code>@krishkumarcodes</code></a><br />
      <sub>Creator &amp; Maintainer of <b>DAEMON</b></sub><br /><br />
      <code>$ git log --author="Showden"</code> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/issues">Report Issue</a> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/DAEMON-Habit-Tracker/pulls">Contribute</a>
    </td>
  </tr>
</table>
</div>

<p align="center"><img src=".github/assets/divider.svg" width="440" alt="---" /></p>

## `## 08 // License`

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for the full text.

```text
Copyright (c) 2026 Showden (krishkumarcodes)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:
```

<br />

<div align="center">
<img src=".github/assets/footer.svg" alt="DAEMON Footer — Showden (@krishkumarcodes)" width="100%" />
</div>
