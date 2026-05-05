# Pi Calculator (圆周率计算器)

A high-performance π (pi) digit calculator for Android, with real-time geometric visualization.

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android-blue" alt="Platform">
  <img src="https://img.shields.io/badge/minSdk-21-green" alt="Min SDK">
  <img src="https://img.shields.io/badge/language-Kotlin%20%7C%20C%2B%2B-purple" alt="Language">
  <img src="https://img.shields.io/badge/license-Apache%202.0-orange" alt="License">
</p>

## Features

- **Real-time circle visualization** — a polygon inscribed in a circle gains more sides as π precision increases (3 sides → 360 sides)
- **Native C computation layer** — Rabinowitz-Wagon spigot algorithm via JNI for 10-50x speedup over pure Java
- **Gauss-Legendre fallback** — Java implementation with progressive precision when native library is unavailable
- **Slide animations** — smooth transitions between config and calculation screens
- **Day/Night theme** — auto-adapts to system setting
- **Chinese/English i18n** — auto-switches based on system language

## Screenshots

| Config | Calculating | Complete |
|--------|-------------|----------|
| Select digit count (100 ~ 50,000) | Real-time polygon + progress | Elapsed time display |

## Architecture

```
┌──────────────────────────────────────────┐
│  Jetpack Compose UI (Kotlin)             │
│  ├─ ConfigScreen (digit selector)        │
│  └─ CalculateScreen (circle + progress)  │
├──────────────────────────────────────────┤
│  PiCalculationEngine (Java)              │
│  ├─ NativePi.isAvailable()?              │
│  │   ├─ YES → libpicore.so (C spigot)    │
│  │   └─ NO  → SpigotPiCalculator (Java)  │
├──────────────────────────────────────────┤
│  libpicore.so (C, via NDK/JNI)           │
│  ├─ Atomic stop flag for instant cancel  │
│  ├─ arm64-v8a / armeabi-v7a / x86_64    │
│  └─ Progress callback every 100 digits   │
└──────────────────────────────────────────┘
```

## Build

```bash
# Prerequisites: Android SDK 35, NDK 26+, CMake 3.22+
./gradlew assembleDebug
# APK at: app/build/outputs/apk/debug/app-debug.apk
```

## Performance (10,000 digits)

| Implementation | Time | Notes |
|---------------|------|-------|
| C spigot (native) | ~300ms | Pure integer ops, no GC |
| Java Gauss-Legendre | ~15s | BigDecimal fallback |

## Tech Stack

- **UI:** Jetpack Compose + Material3 (MIUI blue theme)
- **Native:** C + CMake + JNI (libpicore.so)
- **Algorithm:** Rabinowitz-Wagon spigot (C) / Gauss-Legendre (Java)
- **Build:** Gradle 8.7 + AGP 8.2.2 + Kotlin 1.9.0

## Author

**fantasytat**

## License

Apache 2.0
