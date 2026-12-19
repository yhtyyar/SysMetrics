# SysMetrics

<div align="center">

[![CI](https://github.com/yhtyyar/SysMetrics/actions/workflows/android-ci.yml/badge.svg)](https://github.com/yhtyyar/SysMetrics/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-5.0%2B-brightgreen.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.20-purple.svg)](https://kotlinlang.org)
[![Conventional Commits](https://img.shields.io/badge/Conventional%20Commits-1.0.0-yellow.svg)](https://conventionalcommits.org)

**Real-time Android system monitor with a floating overlay, native C++ backend, and home-screen widget.**

[Features](#features) · [Quick Start](#quick-start) · [Build](#build) · [Architecture](#architecture) · [Contributing](#contributing) · [License](#license)

</div>

---

## Features

- **Real-time overlay** — CPU, RAM, temperature, network speed, battery level in a draggable floating window
- **Native C++ metrics** — JNI bridge to `/proc` and `/sys` for 10x faster parsing than pure Kotlin
- **24-hour history** — Room database with auto-cleanup and CSV/JSON export
- **Home-screen widget** — CPU and RAM at a glance without opening the app
- **Android TV support** — Leanback launcher, D-pad navigation, 10-foot UI optimized layouts
- **Low overhead** — ~35 MB RAM, <2% CPU idle, minimal battery impact

## Quick Start

### Build from Source

No prebuilt release yet — build the APK from source (`./gradlew assembleDebug`) or install it straight to a device (`installDebug`). Grant **Display over other apps** permission when prompted.

```bash
git clone https://github.com/yhtyyar/SysMetrics.git
cd SysMetrics
./gradlew installDebug
```

**Prerequisites:** JDK 17, Android SDK 34, NDK 25.2.9519653, CMake 3.22.1

## Build

```bash
# Debug APK
./gradlew assembleDebug

# Release APK (requires signing — see docs/contributing/CONTRIBUTING.md)
./gradlew assembleRelease

# Unit tests
./gradlew :app:testDebugUnitTest

# Instrumented tests (emulator required, benchmarks excluded via DSL)
./gradlew :app:connectedDebugAndroidTest

# Lint
./gradlew :app:lintDebug
```

> **Note on Testing**: Main branch uses stable Espresso tests (CI/CD ready). Kaspresso infrastructure is maintained in `feature/kaspresso-testing` branch. See [CI/CD Solution Summary](docs/ci-cd/CI_CD_SOLUTION_SUMMARY.md) for details.

## Architecture

MVVM + Clean Architecture with three layers:

```
Presentation          Domain                Data
─────────────         ──────────            ──────────
Activity/Fragment  →  UseCases           →  Repositories
ViewModel             Repository I/F        Room DB
Overlay Service                             /proc, /sys datasources
Widget                                      Native C++ (JNI)
```

| Layer | Responsibilities |
|-------|-----------------|
| **Presentation** | `MainActivityOverlay`, `SettingsActivity`, `MinimalistOverlayService`, `MetricsWidgetProvider`, ViewModels |
| **Domain** | `GetSystemMetricsUseCase`, `ExportMetricsUseCase`, `ManageOverlayConfigUseCase`, repository interfaces |
| **Data** | `SystemMetricsRepository`, `MetricsDatabase` (Room), `SystemDataSource`, `NativeMetrics` (JNI bridge) |

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin 1.9.20, C++17 |
| SDK | Min 21, Target 35 |
| DI | Hilt 2.48 (KSP) + AppContainer (manual DI, transition phase) |
| Database | Room 2.6.1 (KSP) |
| Async | Coroutines + Flow |
| Background | WorkManager 2.9.0 |
| Native | NDK 25.2 + CMake 3.22.1 |
| CI | GitHub Actions |
| Testing | JUnit 4, MockK, Espresso, AndroidX Benchmark |

## Permissions

| Permission | Why |
|------------|-----|
| `SYSTEM_ALERT_WINDOW` | Floating overlay display |
| `FOREGROUND_SERVICE` | Keep monitoring service alive |
| `POST_NOTIFICATIONS` | Service notification (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Optional auto-start on boot |

No network permissions. No analytics. All data stays on-device.

## Performance

| Metric | Target | Measured |
|--------|--------|----------|
| RAM usage | <50 MB | ~35 MB |
| CPU idle | <2% | ~1% |
| Overlay update | <16 ms | ~5 ms |
| Native parse | <1 ms | ~0.1 ms |
| APK size | <15 MB | ~10 MB |

## Project Structure

```
app/src/main/
├── cpp/                     # Native C++ (JNI metrics, network stats, analytics)
├── java/com/sysmetrics/app/
│   ├── core/                # Application, Constants, DI modules
│   ├── data/                # Repositories, Room DB, data sources
│   ├── domain/              # Use cases, repository interfaces
│   ├── native_bridge/       # Kotlin JNI wrappers
│   ├── service/             # Overlay foreground service
│   ├── ui/                  # Activities, ViewModels, fragments
│   ├── widget/              # Home-screen widget provider
│   └── worker/              # WorkManager background collection
└── res/                     # Layouts, values, XML configs
```

## Bugs Found by Testing

Exploratory testing on an Android TV emulator (API 30, D-pad only) found these defects. All of them are fixed in [PR #2](https://github.com/yhtyyar/SysMetrics/pull/2).

| # | Area | Observed | Root cause | Fix |
|---|------|----------|------------|-----|
| 1 | Permissions | "Grant overlay permission" hint stayed visible after the permission was granted | Hint was not tied to the permission state | Follow `Settings.canDrawOverlays()`, re-check in `onResume` |
| 2 | Layout | Overlay in its default position covered the Start/Stop button | No space reserved for the overlay corner | Main screen keeps the button clear of the overlay |
| 3 | Metrics | Own CPU usage showed 0% on Android 8+ | Total-CPU denominator came from `/proc/stat`, which SELinux blocks for apps since Android 8 | Fall back to wall-clock CPU capacity (elapsed ticks × cores); JNI calls routed through `NativeMetrics` |
| 4 | Logs | Same `/proc/stat` error written to logcat every second | Error logged on each poll | Logged once |
| 5 | UI | Permission dialog: light text on a light surface; it promised a "Top-3 apps" feature that does not exist | `DayNight` theme left dialog surfaces light; outdated copy | Dark Material 3 theme, copy matches the overlay |
| 6 | Settings | Changes lost on Back (TV users rarely reach the Save button); overlay position not applied | Activity finished before the config was saved | Save before finishing, including on Back |
| 7 | Network | Speed flickered to 0 B/s | Overlay and main screen poll the same source every second; the second read measured a near-empty window | Reads within 500 ms reuse the last measured speed |

Status: the fixes are covered by unit tests in CI; re-verification on a physical device is pending.

## Contributing

Contributions are welcome! Please read:

- [CONTRIBUTING.md](docs/contributing/CONTRIBUTING.md) — setup, code standards, commit style
- [CODE_OF_CONDUCT.md](docs/contributing/CODE_OF_CONDUCT.md) — community guidelines
- [SECURITY.md](docs/project/SECURITY.md) — vulnerability reporting

This project uses [Conventional Commits](https://conventionalcommits.org) with Android module scopes (e.g., `feat(overlay):`, `fix(native):`).

## Documentation

| Document | Description |
|----------|-------------|
| [CONTRIBUTING.md](docs/contributing/CONTRIBUTING.md) | How to contribute, development setup |
| [DEVELOPMENT.md](docs/contributing/DEVELOPMENT.md) | Code standards, templates, debugging |
| [CHANGELOG.md](docs/project/CHANGELOG.md) | Version history and release notes |
| [REQUIREMENTS.md](docs/project/REQUIREMENTS.md) | Product requirements |
| [SECURITY.md](docs/project/SECURITY.md) | Security policy and vulnerability reporting |

## License

[MIT](LICENSE) &copy; 2025 SysMetrics
