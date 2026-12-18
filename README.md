<div align="center">

<img src="assets/banner.svg" alt="DAEMON — Monochrome CLI Habit Tracker" width="100%" />

<br /><br />

<a href="https://github.com/krishkumarcodes/Daemon/releases/latest">
  <img src="https://img.shields.io/badge/release-v1.1%20stable%20%7C%20latest-F5F5F5?style=flat-square&labelColor=0C0C0C" alt="Latest Stable Release v1.1" />
</a>
<a href="LICENSE">
  <img src="https://img.shields.io/badge/license-MIT-262626?style=flat-square&labelColor=0C0C0C&color=F5F5F5" alt="MIT License" />
</a>
<img src="https://img.shields.io/badge/android-8.0%2B%20(API%2026)-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="Android 8.0+" />
<img src="https://img.shields.io/badge/kotlin-Jetpack%20Compose-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="Kotlin and Jetpack Compose" />
<img src="https://img.shields.io/badge/network-100%25%20offline-0C0C0C?style=flat-square&labelColor=0C0C0C&color=262626" alt="100% Offline" />

<br /><br />

<a href="https://github.com/krishkumarcodes/Daemon/releases/latest/download/DAEMON-v1.1.apk">
  <img src="assets/download-btn.svg" alt="Download DAEMON v1.1 Stable Latest APK" width="520" />
</a>

<br />

<sub><b>Latest Stable Build:</b> <a href="https://github.com/krishkumarcodes/Daemon/releases/latest"><code>v1.1 (Stable / Latest Release)</code></a> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/Daemon/releases/latest/download/DAEMON-v1.1.apk">Direct APK Download</a> &nbsp;·&nbsp; <a href="APK/DAEMON-v1.1.apk">Repository APK</a> &nbsp;·&nbsp; <a href="APK/CHANGELOG.md">Changelog</a></sub>

<br /><br />

<img src="assets/glyphs.svg" alt="DAEMON Animated Glyph Telemetry" width="100%" />

</div>

---

## `$ cat README.md`

**DAEMON** is a pure monochrome, CLI-native habit tracker and personal discipline engine for Android. Built with **Kotlin**, **Jetpack Compose**, and **Room**, it runs entirely on-device with zero accounts, zero cloud telemetry, and zero visual noise.

Treat your daily routines like background system processes: spawn daemons, monitor uptime, run focus timers, inspect telemetry heatmaps, and evolve your Living Core.

---

## `## 01 // Download & Install`

| Channel | Version | Status | Package |
| :--- | :--- | :--- | :--- |
| **GitHub Releases (Recommended)** | `v1.1` | `STABLE · LATEST` | [`DAEMON-v1.1.apk`](https://github.com/krishkumarcodes/Daemon/releases/latest/download/DAEMON-v1.1.apk) |
| **Repository Archive** | `v1.1` | `STABLE` | [`APK/DAEMON-v1.1.apk`](APK/DAEMON-v1.1.apk) |
| **Release Notes** | `v1.1` | `VERIFIED` | [`APK/CHANGELOG.md`](APK/CHANGELOG.md) |

> **Sideload Note:** Download `DAEMON-v1.1.apk` on Android 8.0+ (API 26+) and allow installs from your browser or file manager when prompted. All future releases are signed consistently so new versions install directly over older ones without losing local Room data.

---

## `## 02 // Core Capabilities`

```text
[▮] HABIT ENGINE        5 modes: CHECK · COUNT · AMOUNT · TIMER · NEGATIVE
[▮] LIVING CORE         Dot-matrix reactor evolving across 6 tiers (Spark -> Mythic)
[▮] CLI COMMAND BAR     Natural terminal syntax with autocomplete & Levenshtein hints
[▮] FOCUS DAEMON        Foreground countdown service with persistent lock-screen controls
[▮] GUIDED ROUTINES     Chained sequential habit flows with step-by-step runner
[▮] TELEMETRY           7D/30D/90D/1Y/ALL charts, contribution heatmaps, & PNG export
[▮] LIBRARY             16 curated habit categories ready to spawn in one tap
[▮] GLANCE WIDGETS      3 monochrome home-screen widgets (Today · Core · 12-Week Heatmap)
[▮] DATA OWNERSHIP      Validated JSON full-state backup/restore & CSV log exports
```

---

## `## 03 // CLI Command Bar`

Open the in-app **Command Bar** to manage habits at terminal speed:

```bash
$ add "read" 20 pages daily      # Spawn a COUNT/AMOUNT/TIMER/CHECK daemon
$ done water                     # Log completion for matching daemon
$ skip gym                       # Preserve streak on an intentional skip day
$ focus read 25                  # Start foreground timer (minutes optional)
$ stats week                     # Jump to telemetry (week | month | 90d | year | all)
$ theme light                    # Switch palette (dark | light | system)
$ export                         # Trigger JSON backup export
$ help                           # Print command reference
```

---

## `## 04 // Monochrome Design Tokens`

DAEMON ships zero decorative accent colors—contrast and state hierarchy come strictly from luminance, hairlines, and **JetBrains Mono**:

| Token | Dark (`#000000`) | Light (`#FFFFFF`) | Role |
| :--- | :--- | :--- | :--- |
| `bg` | `#000000` | `#FFFFFF` | Primary OLED / Paper canvas |
| `surface` | `#0C0C0C` | `#F6F6F6` | Elevated sheets, cards, & terminal boxes |
| `hairline` | `#262626` | `#E2E2E2` | `1dp` structural borders & dividers |
| `ink` | `#F5F5F5` | `#0A0A0A` | Primary monospace text, icons, & active fill |
| `dim` | `#8C8C8C` | `#6B6B6B` | Secondary labels, timestamps, & inactive nodes |

---

## `## 05 // Architecture`

Structured as a clean **MVVM + Domain** Android project under `com.example`:

```text
Daemon/
├── APK/
│   ├── CHANGELOG.md                     # Versioned release notes
│   └── DAEMON-v1.1.apk                  # Latest stable signed APK
├── assets/                              # Monochrome CLI README & animated SVGs
└── app/src/main/java/com/example/
    ├── DaemonApplication.kt             # App graph, channels & WorkManager init
    ├── MainActivity.kt                  # Edge-to-edge host & intent routing
    ├── data/
    │   ├── DaemonRepository.kt          # Single source of truth across Room & prefs
    │   ├── db/                          # Room database, DAOs & relational entities
    │   └── prefs/                       # Jetpack DataStore preferences
    ├── domain/
    │   ├── AchievementEngine.kt         # Badge evaluation & unlock rules
    │   ├── BackupManager.kt             # Schema-validated JSON & CSV export/import
    │   ├── CommandParser.kt             # CLI tokenizer & Levenshtein matcher
    │   ├── DateCalculator.kt            # Custom day-reset & timezone day mapping
    │   ├── LibraryCatalog.kt            # 16-category curated habit presets
    │   ├── StatsCalculator.kt           # Completion rates, heatmaps & trends
    │   ├── StreakCalculator.kt          # Uptime math with skips, pauses & shields
    │   └── XpAndLevelCalculator.kt      # XP curve, core stages & unlockables
    ├── service/
    │   ├── TimerForegroundService.kt    # Persistent countdown & media-style controls
    │   ├── ReminderScheduler.kt         # Exact alarms, boot recovery & rollover
    │   └── SoundEffects.kt              # Terminal synth / CRT / mechanical tones
    ├── ui/
    │   ├── DaemonAppRoot.kt             # Root scaffold & bottom CLI navigation
    │   ├── DaemonViewModel.kt           # Unidirectional UI state & side effects
    │   ├── components/                  # CLI sheets, dot-matrix core & charts
    │   ├── icons/                       # 229 Lucide vector icon registry
    │   ├── navigation/                  # Type-safe Kotlin Serialization routes
    │   ├── screens/                     # Today, Stats, Library, Profile, Detail, Timer
    │   └── theme/                       # Monochrome palettes & JetBrains Mono type
    └── widget/
        └── DaemonWidgets.kt             # Jetpack Glance Today, Core & Heatmap widgets
```

---

## `## 06 // Build From Source`

### Prerequisites
- **Android Studio** (Meerkat / Ladybug or newer) or **Android SDK 36**
- **JDK 11+** (or higher)

### Local Build & Test
```bash
# Clone the repository
git clone https://github.com/krishkumarcodes/Daemon.git
cd Daemon

# Run unit & Robolectric domain tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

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
      <code>$ git log --author="Showden"</code> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/Daemon/issues">Report Issue</a> &nbsp;·&nbsp; <a href="https://github.com/krishkumarcodes/Daemon/pulls">Contribute</a>
    </td>
  </tr>
</table>

</div>

---

## `## 08 // License`

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for the full text.

```text
Copyright (c) 2026 Showden (krishkumarcodes)
Permission is hereby granted, free of charge, under the terms of the MIT License.
```

<br />

<div align="center">

<img src="assets/footer.svg" alt="DAEMON Footer — Showden (@krishkumarcodes)" width="100%" />

</div>
