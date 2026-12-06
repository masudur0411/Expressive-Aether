# Privacy Policy — Expressive Aether

**Effective date:** 30 November 2026
**App:** Expressive Aether (Android weather app)
**Developer:** Masud (GitHub: masudur0411)

## The short version

Expressive Aether has **no accounts, no backend server, no ads, and no tracking or analytics of any kind**. The app does not collect, store on a server, sell, or share your personal data. Weather data is fetched directly from public weather services to your device.

## What data the app uses, and why

### Location
- The app asks for location permission so it can show weather for where you are.
- Your coordinates are sent **only to the weather data providers listed below**, as part of the weather request itself (a forecast cannot be returned without a location). They are never sent to us — we have no server to receive them.
- **Background location ("Allow all the time") is optional.** It is used only if you enable it, so severe-weather alerts and widgets can stay correct while you move. You can use the app fully with "only while using the app" or by picking cities manually.
- You can deny location permission entirely and search for cities by name instead. In that case, the text you type and (if you tap a result) its coordinates are sent to the city-search provider (Photon by komoot).

### Data stored on your device
Saved cities, weather caches, and your settings are stored **only on your device** (local database and preferences). They are excluded from cloud backup and are deleted when you uninstall the app or clear its data.

### On-device AI
Weather summaries and outfit suggestions are generated **on your device** using Google's on-device AI (Gemini Nano via Android AICore / ML Kit). Your weather context is **not** sent to any cloud AI service.

## Third-party data providers

The app contacts the following public services directly from your device to fetch weather, maps, radar, and alerts. Each provider receives your IP address and the location coordinates needed for the request, and handles data under its own privacy policy:

- **Open-Meteo** (open-meteo.com) — forecasts, air quality, geocoding, and historical weather from its archive API (archive-api.open-meteo.com) for the "Last year today" comparison
- **JMA** (jma.go.jp) and **GSI Japan** (gsi.go.jp) — Japan forecasts, radar and hazard maps
- **NOAA / National Weather Service** (weather.gov) and **Iowa State IEM** (iastate.edu) — US alerts and radar
- **MeteoAlarm** (meteoalarm.org), **WMO** (wmo.int), **GDACS** (gdacs.org) — severe-weather alerts and disaster information
- **NDMA SACHET** (sachet.ndma.gov.in) — India disaster alerts issued by IMD and state disaster management authorities (fetched only for locations in India)
- **FFWC** (api.ffwc.gov.bd) — Bangladesh river water levels and flood danger levels from the Flood Forecasting & Warning Centre, BWDB (fetched only for locations in Bangladesh)
- **BMD** (bmd.gov.bd) — official weather warning bulletins from the Bangladesh Meteorological Department (fetched only for locations in Bangladesh)
- **OpenFreeMap / OpenStreetMap** (tiles.openfreemap.org) and **Esri World Imagery** (server.arcgisonline.com) — street and satellite map tiles for the Cyclone Watch and Flood Watch detail maps (fetched only when you open one of those detail maps)
- **RainViewer** (api.rainviewer.com, tilecache.rainviewer.com) — global radar imagery for the live radar map, precipitation alerts and nowcasts
- **GitHub** (api.github.com) — in-app update checks against this project's GitHub Releases; when you accept an update, the release APK is downloaded from GitHub
- **Photon by komoot** (photon.komoot.io) — city search
- **Google Maps SDK** — the interactive map. The Maps SDK may collect diagnostics and location data under [Google's Privacy Policy](https://policies.google.com/privacy).

## Permissions the app requests

| Permission | Why |
|---|---|
| Internet | To fetch weather data |
| Location (fine / coarse) | Weather for your current location |
| Location (background, optional) | Alerts and widgets that stay correct while you move |
| Notifications | Severe-weather alerts you choose to receive |
| Foreground service | Keeping alert monitoring running reliably |
| Boot completed | Restoring alert monitoring after a restart |
| Wake lock / Vibrate | Timely alert delivery and alert vibration |
| Install packages | Installing app updates you accept inside the app (Android asks you to allow this once) |

## Children

The app is a general-audience weather tool. It does not knowingly collect any data from anyone, including children.

## Changes to this policy

If future versions add new data sources (for example, additional regional alert providers), this policy will be updated **before or with** the release that adds them, and the effective date above will change.

## Contact

Questions about this policy: open an issue on the project's GitHub repository (github.com/masudur0411).
