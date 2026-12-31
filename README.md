# FuelPulse

[![Total Downloads](https://img.shields.io/github/downloads/aseemtak7-art/fuelpulse/total?style=flat-square&color=F59E0B&label=Total%20Downloads)](https://github.com/aseemtak7-art/fuelpulse/releases)
[![Latest Release](https://img.shields.io/github/v/release/aseemtak7-art/fuelpulse?style=flat-square&color=10B981&label=Latest)](https://github.com/aseemtak7-art/fuelpulse/releases/latest)

Offline-first Android app for tracking real **full-to-full mileage (km/L)**, predicting your **refuel day**, logging **service intervals**, and monitoring optional **GPS rides** — no login, no ads, no cloud tracking.

- **Created by:** **Aseem Tak**
- **Official Website:** https://aseemtak7-art.github.io/fuelpulse/
- **Latest Release (`v2.2.0`):** [Download FuelPulse-v2.2.0.apk](https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.2.0/FuelPulse-v2.2.0.apk)
- **All Releases & History:** [View CHANGELOG.md](CHANGELOG.md) · [GitHub Releases](https://github.com/aseemtak7-art/fuelpulse/releases) · [APK Archive (`apks` branch)](https://github.com/aseemtak7-art/fuelpulse/tree/apks)
- **Package Name:** `com.fuelpulse.app`
- **Compatibility:** Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`)
- **APK SHA-256 (`v2.2.0`):** `75852aec52f098c2c3e47d359912b4037ab0b5c321c1cf6778ad74f63c8dc7ac`

## Features

- **Full-to-Full Mileage (km/L):** Log date, odometer, liters or rupees paid (₹), and full-tank toggle. Partial fill-ups accumulate accurately into the next full refill.
- **Refuel-Day Warning Alert:** Estimates remaining fuel and days until reserve, then schedules a reboot-safe local notification.
- **Next Service Due Tracker:** Dual progress bars track service countdown in both km and days. Logging a new service resets the cycle automatically.
- **Multi-Vehicle Garage:** Switch between multiple bikes, scooters, and cars with independent logs and service intervals.
- **Optional GPS Auto-Ride Tracker:** Foreground GPS ride detection with accuracy/spike filtering that logs distance, speed, and updates odometer.
- **Offline CSV Export & Hinglish / English Toggle:** Export logs locally as CSV and switch languages inside Garage settings.

## Starter Vehicle Presets

Pick a generic starter profile and rename/customize it for your own bike, scooter, or car anytime:

| Starter Profile | Type | Default Service Interval | Default Tank | Reserve Warning |
| --- | --- | --- | --- | --- |
| My Scooter | Scooter | 3,500 km / 4 months | 5.0 L | 1.0 L |
| My Bike | Bike | 4,000 km / 5 months | 10.0 L | 1.5 L |
| My Car | Car | 10,000 km / 12 months | 35.0 L | 5.0 L |

## Tech Stack

- **Language:** Kotlin 2.4.10
- **UI:** Jetpack Compose + Material 3 (dark asphalt & fuel amber theme)
- **Local Database:** Room 2.8.5 SQLite (with KSP 2.3.10)
- **Build:** Gradle 9.3.1, AGP 9.1.1
- **Tests:** JUnit 4 (`FuelCalculatorTest` — 9/9 passing)

## Repository Layout

- `app/` — Native Android app source code and unit tests
- `docs/` — Official FuelPulse static website served via GitHub Pages
- `CHANGELOG.md` — Version history (`v1.0.0` → `v2.2.0`) with IST dates and times

## Notes

- All fuel, service, and ride data stays strictly on your device in Room SQLite.
- Release APKs (`v1.1.0` through `v2.2.0`) are debug-signed sideloadable builds distributed via [GitHub Releases](https://github.com/aseemtak7-art/fuelpulse/releases).
- Current source code in `main` (`v2.3.0`) uses generic starter profiles (`My Scooter`, `My Bike`, `My Car`).

## Author

Built and maintained by **Aseem Tak**.
