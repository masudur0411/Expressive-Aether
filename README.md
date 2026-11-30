<p align="center">
  <img src="assets/logo.png" width="170" alt="Expressive Aether logo">
</p>

<h1 align="center">Expressive Aether</h1>

<p align="center"><strong>A beautiful open-source Android weather app — live radar, multi-region severe weather alerts and an on-device AI summary, designed with Material 3 Expressive.</strong></p>

<p align="center">
  <a href="#installation">Installation</a> · <a href="#features">Features</a> · <a href="#south-asia-pack">South Asia Pack</a> · <a href="#data-sources">Data Sources</a> · <a href="#privacy">Privacy Policy</a> · <a href="THIRD_PARTY_NOTICES.md">Third-Party Notices</a> · <a href="#license">License</a> · <a href="SECURITY.md">Security</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Material%203-Expressive-7F67BE" alt="Material 3 Expressive">
  <img src="https://img.shields.io/badge/Android-API%2036-3DDC84" alt="Android API 36">
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF" alt="Kotlin 2.4">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
</p>

<p align="center">
  <img src="docs/images/01-main-london.png" width="18%" alt="Home screen">
  <img src="docs/images/02-main-rain-tokyo.png" width="18%" alt="Rain view">
  <img src="docs/images/03-main-rome.png" width="18%" alt="Sunny view">
  <img src="docs/images/04-radar-us-nexrad.png" width="18%" alt="Radar — US">
  <img src="docs/images/05-radar-japan-jma.png" width="18%" alt="Radar — Japan">
</p>

## Installation

Requires **Android 7.0 (API 24)** or later.

Expressive Aether is under active development. The latest test build is produced by GitHub Actions on every push — open the **Actions** tab, choose the newest **Build APK** run, and download the `expressive-aether-debug-apk` artifact.

## Features

- 🌦️ **Current conditions & forecasts** — hourly and daily forecasts with rich, expressive cards
- 🌧️ **Live radar** — rain, wind and air-quality layers, including US NEXRAD and Japan JMA radar
- ⚠️ **Severe weather alerts** — multi-region warnings with detailed alert screens
- 🤖 **On-device AI summary** — a short weather summary and outfit tips, generated on your phone (Gemini Nano / AICore); nothing is sent to a cloud AI
- 🧩 **6 home-screen widgets** — compact, medium, large, radar, weekly and shape styles
- 🌐 **10 languages** built in
- 🚫 **No ads, no tracking, no account**

## South Asia Pack

Severe weather coverage for South Asia, rolling out step by step:

- 🇮🇳 **India** — NDMA SACHET district-level alerts (IMD warnings) ✅ **live**
- 🌀 **Cyclones** — IMD RSMC New Delhi advisories for the North Indian Ocean (coming soon)
- 🇧🇩 **Bangladesh** — BMD special bulletins and FFWC flood forecasts (coming soon)
- 🇵🇰 **Pakistan** — PMD weather bulletins (coming soon)

## Data Sources

Weather and alert data are fetched directly by your phone from public services, including Open-Meteo, JMA, NOAA/NWS, MeteoAlarm, WMO, GDACS, RainViewer and — for India — NDMA SACHET (IMD).

## Privacy

Expressive Aether has no backend, no ads and no analytics. Weather data is fetched directly from public weather services by your phone. See the [Privacy Policy](PRIVACY_POLICY.md).

## License

Licensed under the [Apache License 2.0](LICENSE). Third-party notices are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
