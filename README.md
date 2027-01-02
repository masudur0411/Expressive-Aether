<p align="center">
  <img src="assets/logo.png" width="170" alt="Expressive Aether logo">
</p>

<h1 align="center">Expressive Aether</h1>

<p align="center"><strong>A beautiful open-source Android weather app — India-first severe weather alerts, immersive weather sounds &amp; effects, designed with Material 3 Expressive.</strong></p>

<p align="center">
  <a href="#installation">Installation</a> · <a href="#features">Features</a> · <a href="#south-asia-pack">South Asia Pack</a> · <a href="#data-sources">Data Sources</a> · <a href="#privacy">Privacy Policy</a> · <a href="#credits">Credits</a> · <a href="#contributors">Contributors</a> · <a href="THIRD_PARTY_NOTICES.md">Third-Party Notices</a> · <a href="#license">License</a> · <a href="SECURITY.md">Security</a>
</p>

<p align="center">
  <a href="https://github.com/masudur0411/Expressive-Aether/releases/latest"><img src="https://img.shields.io/github/v/release/masudur0411/Expressive-Aether?label=Release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Material%203-Expressive-7F67BE" alt="Material 3 Expressive">
  <img src="https://img.shields.io/badge/Android-API%2036-3DDC84" alt="Android API 36">
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF" alt="Kotlin 2.4">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
</p>

<p align="center">
  <a href="https://rookieenough.github.io/Orion-Data/app/?id=expressive-aether"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/refs/heads/main/assets/orion-badge.png" alt="Get it on Orion Store" height="60"></a>
</p>

<p align="center">
  <img src="docs/images/01-home-pakur.png" width="300" alt="Home screen — Pakur">
</p>

<p align="center">
  <img src="docs/images/02-home-cards.png" width="32%" alt="Home screen cards">
  <img src="docs/images/03-new-delhi.png" width="32%" alt="New Delhi — overcast">
  <img src="docs/images/04-dhaka.png" width="32%" alt="Dhaka — clear sky">
</p>

<p align="center">
  <img src="docs/images/05-weather-radar.png" width="32%" alt="Weather Radar">
  <img src="docs/images/06-cyclone-watch.png" width="32%" alt="Cyclone Watch">
  <img src="docs/images/07-settings.png" width="32%" alt="Settings">
</p>

## What's new in v1.2.1

- 🎨 **masud-ui design system** — the app now runs on our own in-house UI library module (MasudTheme, MasudSwitch, MasudSlider), built on the AGP 9 Kotlin Multiplatform library plugin
- 🎯 **Personal Weather Triggers** (v1.2.0) — your own threshold alerts for AQI, UV index, wind gusts and high temperature, with a 6-hour cooldown
- 🔭 **Stargazing & Heat Stress cards** (v1.2.0) — new bento tiles: a 0–100 night-sky quality score and a WBGT heat-stress estimate, computed on-device
- 🌍 **Smarter forecasts** (v1.2.0) — region-optimal Open-Meteo model routing (JMA / ICON / GFS / ECMWF) with automatic fallback

Full history in the [CHANGELOG](CHANGELOG.md).

## Installation

Requires **Android 7.0 (API 24)** or later.

**[⬇️ Download the latest release APK](https://github.com/masudur0411/Expressive-Aether/releases/latest)** — open the **Releases** page, download the `.apk` from the newest release and install it. The release build is signed and optimized (about 20.5 MB). After that, you don't need to come back here for updates: the app checks GitHub Releases itself and can download and install new versions in place (**Settings → App Info → Check for updates**).

## Features

- 🌦️ **Current conditions & forecasts** — hourly and daily forecasts with rich, expressive cards
- ⚠️ **Severe weather alerts** — multi-region warnings with detailed alert screens, including India NDMA SACHET (IMD) alerts on the home screen, the alerts page and as background notifications
- 🌀 **Cyclone Watch** — North Indian Ocean cyclone warnings, positions and track forecasts (JTWC) for the Bay of Bengal & Arabian Sea, with a real storm-track map
- 🌊 **Bangladesh Flood Watch** — FFWC river levels against danger levels at stations near you, with a nearest-reporting-station fallback in the dry season
- 📜 **BMD Warnings** — official Bangladesh Meteorological Department warning bulletins (riverport & marine warnings, port signals, special bulletins), shown in the app exactly as published
- 🌧️ **Weather Radar** — animated RainViewer rain radar on a real map, with play/pause and a time slider
- 🗺️ **Real maps** — street (OpenStreetMap) and satellite (Esri) views with a toggle, in the cyclone and flood detail screens
- ⬆️ **In-app updates** — the app detects new versions on GitHub Releases and can download and install them itself; no need to visit GitHub
- 🔊 **Weather Sounds** — ambient sound that matches the weather: rain, thunderstorm, wind, hot wind (loo), snow, clear day and night. Manual on/off, keeps playing in the background
- ✨ **Immersive effects** — wet-glass droplets in rain, frost in the cold, heat shimmer in loo winds, lightning flashes in storms, snowfall, mist — and the app gently shakes in strong wind. Effect quality adapts to your phone (high / medium / low)
- 🎞️ **Animated weather icons** — Lottie-animated icons that move with the weather
- 🤖 **On-device AI summary** — a short weather summary and outfit tips, generated on your phone (Gemini Nano / AICore); nothing is sent to a cloud AI
- 📴 **Offline-friendly** — your last weather is cached on the device, and 36 South Asia cities are searchable without a connection
- 🌅 **Morning Briefing** — a daily weather summary notification at a time you choose: current conditions, today's high/low, rain chance, a line if a severe alert is active, and how your second saved city compares
- 🎯 **Personal Weather Triggers** — set your own alert thresholds for AQI, UV index, wind gusts and high temperature with sliders in Settings; alerts respect a 6-hour cooldown so they never spam you
- 🔭 **Stargazing & Heat Stress bento cards** — a 0–100 night-sky quality score for stargazers and a WBGT heat-stress estimate for hot days, both computed on-device
- 🎨 **masud-ui design system** — switches, sliders and theme come from our own in-house UI library module, designed for a smooth, expressive feel
- 🔔 **Cyclone & flood alert notifications** — high-priority background alerts when a cyclone is active or forming, or a Bangladesh river nears danger level (deduped, so no repeat spam)
- 📤 **Weather share card** — share your current weather as a branded image card straight from the home screen
- 📅 **Last year today** — a home-screen card comparing today's forecast with the same date last year (Open-Meteo Archive)
- 🔄 **Widget tap-to-refresh** — a refresh button on the clock, compact, medium, large and weekly widgets, on top of the automatic updates
- 🧩 **8 home-screen widgets** — clock & weather (with live seconds), compact, medium, large, radar, weekly, shape and Samsung cover-screen styles
- 🌐 **10 languages** built in
- 🚫 **No ads, no tracking, no account**

## South Asia Pack

Severe weather coverage built for South Asia:

- 🇮🇳 **India** — NDMA SACHET district-level alerts (IMD warnings) on the home screen, the alerts page and as background notifications ✅ **live**
- 🌀 **Cyclone Watch** — JTWC warnings, positions and track forecasts for the Bay of Bengal and the Arabian Sea ✅ **live**
- 🇧🇩 **Bangladesh** — FFWC flood watch (river levels vs danger levels) and official BMD warning bulletins ✅ **live**

## Data Sources

Weather and alert data are fetched directly by your phone from public services, including Open-Meteo, JMA, NOAA/NWS, MeteoAlarm, WMO, GDACS and RainViewer. South Asia coverage comes from NDMA SACHET (IMD/NDMA) for India, the Joint Typhoon Warning Center (JTWC) for cyclones, and — for Bangladesh — the Flood Forecasting & Warning Centre (FFWC, Bangladesh Water Development Board) and the Bangladesh Meteorological Department (BMD). Maps use OpenStreetMap data via OpenFreeMap, with Esri World Imagery for the satellite view, rendered with MapLibre. App updates are delivered from this repository's GitHub Releases.

## Privacy

Expressive Aether has no backend, no ads and no analytics. Weather data is fetched directly from public weather services by your phone. See the [Privacy Policy](PRIVACY_POLICY.md).

## Credits

Expressive Aether is built on the open-source **[Expressive Weather](https://github.com/nemy-new/Expressive-Weather)** app by **[nemy-new](https://github.com/nemy-new)**, licensed under the Apache License 2.0. Thank you for the beautiful foundation. 🙏

The **masud-ui** design system (theme, switches, sliders and glass effects) is developed in-house as part of this repository. Animated weather icons are from **[Meteocons](https://github.com/basmilius/weather-icons)** by **Bas Milius** (MIT License). Ambient sound recordings are from **Wikimedia Commons** (freely licensed). Full attributions are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

South Asia data is provided by **NDMA SACHET** (IMD / NDMA, Government of India), the **Joint Typhoon Warning Center** (US Government, public domain, via NOAA), **FFWC** (Bangladesh Water Development Board) and the **Bangladesh Meteorological Department (BMD)**. Radar data by **RainViewer**. Maps © **OpenStreetMap** contributors (via **OpenFreeMap**), satellite imagery by **Esri**, rendered with the open-source **MapLibre** SDK.

## Contributors

<table>
  <tr>
    <td align="center" width="220">
      <a href="https://github.com/masudur0411"><img src="https://github.com/masudur0411.png?size=160" width="88" alt="Masudur Rahman"></a>
      <br><strong><a href="https://github.com/masudur0411">Masudur Rahman</a></strong>
      <br>Creator &amp; lead — product direction, South Asia Pack, testing and releases
    </td>
    <td align="center" width="220">
      <img src="assets/contributors/muse-avatar.png" width="88" alt="Muse">
      <br><strong>Muse (Meta AI)</strong>
      <br>AI development partner — implementation, bug hunts and build engineering
    </td>
  </tr>
</table>

Contributions, bug reports and ideas are welcome — open an issue or a pull request.

## License

Licensed under the [Apache License 2.0](LICENSE). Third-party notices are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
