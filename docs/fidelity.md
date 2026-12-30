# Native UI audit

Base 29ab17a, prior branch tip 6308f71 (splash only). The checkout contains 119 Kotlin files including tests. The Android app uses Compose Navigation, lifecycle state collection, Room route caching, DataStore, Retrofit, Moshi, OkHttp, MapLibre and native location, PiP and service APIs. Keep the Home and Explore graphs, report tab, ViewModels, stores, permissions and backend contracts intact. No new dependencies or schema changes.

The PDF embeds 30 portraits at approximately 390 × 844. Pages rendered at 2× and portraits extracted separately. The table records source ownership and comparison targets. All rows await device comparison.

|ID|Kotlin source or state|Reference target|
|---|---|---|
|01|ContextRouteSplashScreen|128dp logo, white canvas, bottom progress|
|02|HomeMapScreen|Map under fading brand header, avatar and pill search|
|03|LocationSearchScreen step 1|Two locations and swap, disabled next until valid|
|04|LocationSearchScreen step 2|Purpose illustration, single selection|
|05|LocationSearchScreen step 3|Vehicle artwork, blue selection outline|
|06|LocationSearchScreen step 4|Road choices and back action|
|07|LocationSearchScreen step 5|Journey summary and priorities|
|08|RouteAlternativesScreen loading|Map, artwork, progress and caption|
|09|RouteAlternativesScreen results|Traffic legend and scrollable route cards|
|10|RouteDetailsScreen|Provider data, analysis and directions|
|11|RoutePreviewScreen|Full-width map above launch panel|
|12|ActiveNavigationScreen|Turn banner, map puck and ETA|
|13|ActiveNavigationScreen PiP|Compact turn distance and map|
|14|NavigationNotificationHelper|Progress, exit and mute controls|
|15|ExploreHomeScreen|Search followed by photo grid|
|16|CategoryResultsScreen|Category header, filters and photo cards|
|17|DestinationDetailsScreen|Full-width photo and actions|
|18|NearbyPlacesScreen|Location selector and horizontal categories|
|19|ReportHazardScreen|Hazard grid and location controls|
|20|EmergencyScreens assistance|Red call actions and location|
|21|EmergencyScreens facilities|Filters and service cards|
|22|ProfileAndSavedScreens profile|Avatar, name and settings links|
|23|ProfileAndSavedScreens saved|Photo, route and delete actions|
|24|ProfileAndSavedScreens recent|Search history with clear action|
|25|TravelContextScreen|Purpose, companions and assistance|
|26|VehiclePreferencesScreen|Single-column vehicle choices|
|27|TravelPreferencesScreen|Route preferences and done action|
|28|SettingsDataHelpScreens settings|Appearance and map controls|
|29|SettingsDataHelpScreens offline|Storage totals and clear actions|
|30|SettingsDataHelpScreens help|Logo and privacy information|

## Reproducing host renders

Run `./gradlew testDebugUnitTest --rerun-tasks` to regenerate the 30 PNG files under `app/build/portraits`. Rerunning matters because a cached unit test result does not restore screenshot side effects. The two render tests use API 34 Robolectric native graphics. MapLibre uses its Compose inspection fallback for the host. Route preview uses an offline state. The notification uses framework RemoteViews and the PiP render shows only the constrained component.

Run `python tools/portrait_ssim.py /path/to/ContextRoute_AI_All_Screens_copy.pdf` from the project root to score the comparable portraits. Python packages are only required for this optional comparison. The catalogue is supplied separately. See [results](visual-report.md) and [architecture review](architecture-review.md). No device verification is implied.
