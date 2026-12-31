# FuelPulse

[![Total Downloads](https://img.shields.io/github/downloads/aseemtak7-art/fuelpulse/total?style=flat-square&color=F59E0B&label=Total%20Downloads)](https://github.com/aseemtak7-art/fuelpulse/releases)
[![Latest Release](https://img.shields.io/github/v/release/aseemtak7-art/fuelpulse?style=flat-square&color=10B981&label=Latest)](https://github.com/aseemtak7-art/fuelpulse/releases/latest)

Offline-first Android app for tracking real **full-to-full mileage (km/L)**, predicting your **refuel day**, logging **service intervals**, and monitoring optional **GPS rides** — no login, no ads, no cloud tracking.

- **Created by:** **Aseem Tak**
- **Official Website:** https://aseemtak7-art.github.io/fuelpulse/
- **Latest Release (`v2.7.0`):** [Download FuelPulse-v2.7.0.apk](https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.7.0/FuelPulse-v2.7.0.apk)
- **All Releases & History:** [View CHANGELOG.md](CHANGELOG.md) · [GitHub Releases](https://github.com/aseemtak7-art/fuelpulse/releases) · [APK Archive (`apks` branch)](https://github.com/aseemtak7-art/fuelpulse/tree/apks)
- **Package Name:** `com.fuelpulse.app`
- **Compatibility:** Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`)
- **APK SHA-256 (`v2.7.0`):** `048b780c0a6f572552a009b87908a54a481ebb440d38710e46dd6d610cdd5915`

## Features

- **Auto ₹ → Liter Calculator & Quick Chips:** Enter rupees paid (e.g., `₹150`) or tap quick chips (`₹100`–`₹1000`) in **Add Fuel** and FuelPulse calculates exact liters automatically using your saved petrol rate.
- **Full-to-Full Mileage (km/L):** Log date, odometer, liters or rupees paid (₹), and full-tank toggle. Partial fill-ups accumulate accurately into the next full refill.
- **KM-Based Refuel Warning Alert:** Triggers warnings strictly by **remaining kilometers** (default `10 km`, customizable per vehicle along with expected `Avg (km/L)` in Garage) and schedules a reboot-safe notification.
- **Live Auto GPS Odometer (Anti-Drift):** Set your odometer once — GPS syncs distance live to Room DB every **50 m** with zero double-counting, triggers at `≥5 km/h` with **25 m** straight-line anchor confirmation, and ignores indoor/stationary Doppler drift.
- **Next Service Due Tracker:** Dual progress bars track service countdown in both km and days. Logging a new service resets the cycle automatically.
- **Multi-Vehicle Garage, CSV Export & Hinglish Toggle:** Manage bikes, scooters, and cars independently, export logs locally as CSV, and switch between Hinglish and English anytime.

## Starter Vehicle Presets

Pick a generic starter profile and rename/customize it for your own bike, scooter, or car anytime:

| Starter Profile | Type | Default Service Interval | Default Tank | Default Warn At |
| --- | --- | --- | --- | --- |
| My Scooter | Scooter | 3,500 km / 4 months | 5.0 L | 10 km |
| My Bike | Bike | 4,000 km / 5 months | 10.0 L | 10 km |
| My Car | Car | 10,000 km / 12 months | 35.0 L | 30 km |

## Tech Stack

- **Language:** Kotlin 2.4.10
- **UI:** Jetpack Compose + Material 3 (dark asphalt & fuel amber theme)
- **Local Database:** Room 2.8.5 SQLite (with KSP 2.3.10, safe `v1 → v2` migration)
- **Build:** Gradle 9.3.1, AGP 9.1.1
- **Tests:** JUnit 4 (`FuelCalculatorTest` — 13/13 passing)

## Repository Layout

- `app/` — Native Android app source code and unit tests
- `docs/` — Official FuelPulse static website served via GitHub Pages
- `CHANGELOG.md` — Version history (`v1.0.0` → `v2.7.0`) with IST dates and times

## Notes

- All fuel, service, and ride data stays strictly on your device in Room SQLite.
- Release APKs (`v1.1.0` through `v2.7.0`) are debug-signed sideloadable builds distributed via [GitHub Releases](https://github.com/aseemtak7-art/fuelpulse/releases) and archived on the [`apks`](https://github.com/aseemtak7-art/fuelpulse/tree/apks) branch.

## Author

Built and maintained by **Aseem Tak**.
