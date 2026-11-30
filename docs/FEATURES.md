<div align="center">
  <p>
    <a href="../README.md">← README</a> ·
    <strong>Features</strong> ·
    <a href="BUILD.md">Build &amp; Setup</a> ·
    <a href="DATA_SOURCES.md">Data Sources</a> ·
    <a href="ja/FEATURES.md">🇯🇵 日本語</a>
  </p>
</div>

# Features

**Expressive Weather** is designed around Material 3 Expressive motion and visual clarity, combining multi-region meteorological data, high-resolution radars, and severe weather warnings in one Android application.

---

## 1. Material 3 Expressive UI & Adaptive Atmosphere

- **Dynamic Shapes, Frosted Glass & Opacity Slider**: Expressive Material 3 shapes, real-time Haze backdrop-blurred frosted-glass cards, customizable tile & button opacity slider, and home-screen layout customization across the dashboard and Bento detail views.
- **3-Mode Accent Color & Day/Night Themes**: Classic Colorful, Material You Colorful (OkLCH harmonizer), and Material You Tonal modes paired with Weather-adaptive / Light / Dark themes.
- **Tilt-Responsive Weather Effects**: Real-time raindrop, glass condensation, and snow accumulation rendering driven by device tilt sensors.
- **Rich Bento Metrics**: Includes Wind, UV, US AQI, Humidity & Dryness Index, Sun arc, Moon Phase (with traditional moon names), Barometric Pressure, Visibility, Precipitation, and Feels Like cards.
- **Phone, Foldable, Tablet & Rear Display**: Responsive single-pane phone UI, two-pane tablet/foldable navigation rail, Android **DayDream screensaver** (charging docks & Pixel Tablet Hub Mode), and dedicated **Rear Display mode** (Xiaomi HyperOS rear screen / Flip & Fold; optional Shizuku keep-alive in GitHub builds).
- **10 Full Languages**: **English**, **Japanese**, **Korean**, **Simplified Chinese**, **Traditional Chinese**, **Spanish**, **French**, **Portuguese**, **Russian**, and **Vietnamese**, with an instant switcher in Setup and Settings.

---

## 2. On-Device AI Weather Summary & Outfit Suggestions

- **100% On-Device Generation**: Uses **Android AICore (Gemini Nano / ML Kit GenAI Prompt API)** on supported devices—and automatically falls back to a built-in 10-language on-device rules engine on other devices—to deliver a concise weather briefing plus practical clothing and accessory recommendations (umbrella, windbreaker, UV protection, layers).
- **Privacy Guaranteed**: Weather context is never transmitted to any external AI server or cloud LLM. Enable via **Settings → Experimental Features**.

---

## 3. Precipitation Countdown & Android 16 Live Updates

- **Minute-Level Rain Analysis**: Combines high-resolution precipitation nowcasts and short-range forecasts (`PrecipitationAnalyzer`) to calculate minutes until rain begins or clears.
- **Android 16 Rich Ongoing Notifications**: Supports Live Updates (`shortCriticalText` and live countdown status) in the status bar and lock screen, with optional automatic location tracking.

---

## 4. Multi-Region Weather, Wind & AQI Radars

- **Wind Radar (Enabled by Default)**: High-density animated wind streamlines and wind speed heatmap overlay.
- **High-Precision AQI Radar**: Global Open-Meteo CAMS spatial air quality field fused with real-time Japan Ministry of the Environment **Soramame** monitoring stations.
- **Japan (JMA)**:
  - 250m High-Resolution Precipitation Nowcast (HRPNS)
  - +15-hour short-range precipitation forecast
  - Kikikuru disaster risk overlays (landslide, inundation, flood)
  - Himawari meteorological satellite imagery & JMA typhoon track / forecast cone overlays
- **United States (NOAA / IEM)**:
  - NEXRAD / MRMS base & composite reflectivity
  - Extrapolation nowcast and HRRR (+18-hour) numerical weather forecast layers
- **Global (RainViewer)**:
  - Seamless global composite precipitation radar tiles with timeline playback
- **Interactive Maps**: Native Google Maps SDK for Android with automatic light/dark custom styling, multi-layer caching, and smooth frame playback.

---

## 5. Multi-Region Disaster & Weather Alerts

- **Japan**: JMA Advisories, Warnings, Emergency Warnings, and Kikikuru Alert Levels (1–5).
- **United States**: NOAA / National Weather Service (NWS) active CAP & GeoJSON alerts.
- **Europe**: MeteoAlarm official alerts across 39 European countries.
- **Global**: World Meteorological Organization (WMO) warnings and UN/EC GDACS major disaster alerts.

---

## 6. Six Home-Screen Widgets (+ Samsung Cover Screen)

| Widget | Size | Highlights |
| :--- | :---: | :--- |
| **Compact** | 2×2 | Current condition, temperature, and daily high/low |
| **Medium Hourly** | 4×2 | Current weather + 5-hour forecast tiles at a glance |
| **Large Dashboard** | 4×4 | Current conditions, hourly row, and 7-day outlook |
| **Weekly Forecast** | 4×3 | Dedicated multi-day forecast overview with highs, lows & rain chance |
| **Material Shape** | 2×2 | Organic Material 3 Expressive shape with bold temperature & icon |
| **Material You Rain Radar** | 4×2 | Live precipitation radar preview paired with current & upcoming weather |

- Selected widgets also support **Samsung Galaxy Z Flip Cover Screen** display.

---

## 7. Privacy-First Architecture

- No proprietary backend server, no account registration, no ads, and no third-party analytics SDKs.
- Works completely with manually searched cities—location permissions (foreground or background) are strictly optional, with prominent in-app disclosure before requesting background location.
- See [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) for full details.
