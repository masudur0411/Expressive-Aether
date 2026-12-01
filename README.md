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
  <img src="docs/images/01-main-london.png" width="18%" alt="Home screen">
  <img src="docs/images/02-main-rain-tokyo.png" width="18%" alt="Rain view">
  <img src="docs/images/03-main-rome.png" width="18%" alt="Sunny view">
</p>

## Installation

Requires **Android 7.0 (API 24)** or later.

**[⬇️ Download the latest release APK](https://github.com/masudur0411/Expressive-Aether/releases/latest)** — open the **Releases** page, download the `.apk` from the newest release (v1.0.0) and install it. The release build is signed and optimized (about 10.5 MB).

## Features

- 🌦️ **Current conditions & forecasts** — hourly and daily forecasts with rich, expressive cards
- ⚠️ **Severe weather alerts** — multi-region warnings with detailed alert screens, including India NDMA SACHET (IMD) alerts on the home screen, the alerts page and as background notifications
- 🔊 **Weather Sounds** — ambient sound that matches the weather: rain, thunderstorm, wind, hot wind (loo), snow, clear day and night. Manual on/off, keeps playing in the background
- ✨ **Immersive effects** — wet-glass droplets in rain, frost in the cold, heat shimmer in loo winds, lightning flashes in storms, snowfall, mist — and the app gently shakes in strong wind. Effect quality adapts to your phone (high / medium / low)
- 🎞️ **Animated weather icons** — Lottie-animated icons that move with the weather
- 🤖 **On-device AI summary** — a short weather summary and outfit tips, generated on your phone (Gemini Nano / AICore); nothing is sent to a cloud AI
- 📴 **Offline-friendly** — your last weather is cached on the device, and 36 South Asia cities are searchable without a connection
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

## Credits

Expressive Aether is built on the open-source **[Expressive Weather](https://github.com/nemy-new/Expressive-Weather)** app by **[nemy-new](https://github.com/nemy-new)**, licensed under the Apache License 2.0. Thank you for the beautiful foundation. 🙏

Animated weather icons are from **[Meteocons](https://github.com/basmilius/weather-icons)** by **Bas Milius** (MIT License). Ambient sound recordings are from **Wikimedia Commons** (freely licensed). Full attributions are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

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
