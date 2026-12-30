# Reference comparison

Mean SSIM was 0.5977 across 23 scored screens. No screen reached 0.98. Live map, PiP and notification surfaces (02, 08, 09, 11–14) were excluded from scoring. The comparisons include all 30 renders.

Robolectric native graphics on API 34. These are isolated Compose renders with test fixtures. Device and system UI validation remains open for every screen. Both portraits are resized to 390 × 844 with Lanczos. Full-frame luminance SSIM uses an 11 × 11 Gaussian window, sigma 1.5, population moments, 8-bit range and a five-pixel crop at each edge. The score includes content differences and is not a measure of functional correctness.

|ID|Screen|SSIM|Observation|
|---|---|---|---|
|01|Splash|0.9307|Logo and progress bar visible. Wordmark weight and progress timing vary.|
|02|Home map|-|MapLibre inspection surface. No live tiles, GPS permission flow or actual viewport.|
|03|Journey locations|0.6594|Both location fields visible. Starting point is unset and the next action is disabled.|
|04|Journey context|0.4694|Illustration and daily commute selection shown. Stage spacing and card heights differ.|
|05|Journey vehicle|0.4958|Car selected. Artwork, vehicle labels and wrapping differ.|
|06|Road preferences|0.4674|Smooth roads selected. Choice descriptions affect row heights.|
|07|Route priorities|0.4786|Summary uses test locations. Priority descriptions and scroll position differ.|
|08|Finding routes|-|Loading overlay on inspection map. No live provider request or traffic data.|
|09|Route alternatives|-|One route fixture on inspection map. No live traffic comparison.|
|10|Route details|0.5877|One test maneuver. Suitability notes and hazard sections depend on provider data.|
|11|Route preview|-|Offline vector surface without cached tiles. Geometry and summary content differ.|
|12|Active navigation|-|Inspection map without live GPS, rotation, speed or arrival updates.|
|13|Picture in picture|-|Compact navigation component only. Android controls window placement and home backdrop.|
|14|Navigation notification|-|Expanded RemoteViews in a test frame. Simulated clock reads “in 57y”. No system shade.|
|15|Explore|0.3080|Local category photos. Profile glyph, header artwork and navigation spacing differ.|
|16|Category results|0.3391|Local temple collection. Featured destination order and filter layout differ.|
|17|Destination details|0.5834|Taj Mahal photo. Destination tags, title position and details differ.|
|18|Nearby places|0.5201|No GPS fix. Empty state replaces the reference location and nearby list.|
|19|Report hazard|0.5924|Unselected category grid. Labels and location controls differ.|
|20|Emergency assistance|0.5315|No GPS fix. Location access and helpline layout differ.|
|21|Emergency facilities|0.6376|No selected city. Filters visible without the reference facility results.|
|22|Profile|0.6407|Default local profile. Avatar, statistics and menu density differ.|
|23|Saved places|0.8858|First local temple record. Photo, title and action placement differ.|
|24|Recent searches|0.9060|One test record. Relative time and history count differ.|
|25|Travel context|0.5130|Selected daily commute. Extra save and vehicle controls retained.|
|26|Vehicle preferences|0.6766|Car selected. Vehicle descriptions and bottom actions differ.|
|27|Route preferences|0.6881|Better road quality selected. Current vehicle shortcut retained.|
|28|Settings|0.6193|Appearance and map options shown. Permission management remains available.|
|29|Offline data|0.6791|Empty storage fixture. Counts, cache scope and clear controls differ.|
|30|Help and about|0.5372|Additional help sections, version details and attribution retained.|
