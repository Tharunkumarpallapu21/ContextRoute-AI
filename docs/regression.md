# Android verification

The debug build uses the project Gradle 9.3.1 wrapper, JDK 21, Android SDK 36.1 and build tools 36.0.0. The application targets API 36 with minimum API 24. The SDK, JDK and dependencies were provisioned locally. An earlier compiler run exhausted JVM code cache. The final run allocated 512 MB of code cache.

## Execution

|Task|Result|
|---|---|
|assembleDebug|APK generated and signature verified with apksigner v2. Installation untested.|
|testDebugUnitTest|134 tests, 0 errors, 0 failures and 0 skipped.|
|lintDebug|0 errors, 102 warnings.|
|connectedDebugAndroidTest|Failed before execution. Android DeviceException reported no connected devices. ADB returned an empty list and the host lacks /dev/kvm.|

The combined Gradle invocation used --continue. Its nonzero exit includes the connected-test failure. The pre-change test command failed during toolchain setup. Regression comparison against a passing untouched build remains unavailable.

## Coverage limits

Unit tests address route state, caches, parsers, traffic, navigation, emergency contacts, search, map picker, avatar logic, bottom tab dispatch, map shortcuts, wizard gating, and notification labels. Portrait rendering is a smoke test. These checks do not establish the 98% visual goal or exercise all actions.

Device checks remain open for permission prompts, actual GPS and MapLibre, provider connectivity, offline transitions, speech and foreground service lifecycle, PiP and notification shade behavior, Android storage persistence across process restarts, camera, location sharing, emergency dialer intents, accessibility and performance. No live emergency calls were placed.

## Unit suites

|Class|Tests|Failures or errors|
|---|---:|---:|
|ContextRouteFullTest|8|0|
|ExampleRobolectricTest|1|0|
|ExampleUnitTest|1|0|
|ExploreHomeTest|10|0|
|MapPickerViewModelTest|16|0|
|NotificationRenderTest|1|0|
|PdfLayoutTest|3|0|
|PipEligibilityTest|2|0|
|PortraitRenderTest|1|0|
|RouteSnappingTest|3|0|
|CacheKeyNormalizerTest|6|0|
|CachedRouteDaoTest|4|0|
|CachedRouteRepositoryTest|14|0|
|DemoRoutePreCacherTest|3|0|
|PolylineDecoderTest|6|0|
|BackendRoutingProviderTest|3|0|
|OsrmRoutingProviderTest|3|0|
|ValhallaRoutingProviderTest|3|0|
|PlaceImageResolverTest|5|0|
|UnifiedSearchTest|4|0|
|NavigationNotificationTest|4|0|
|SearchCategoryVisualTest|8|0|
|RouteRendererBoundsTest|4|0|
|TrafficOverlayTest|5|0|
|RoutePlannerViewModelCacheTest|6|0|
|ValhallaRoutingIsolationTest|5|0|
|AvatarGenderTest|5|0|

## Lint findings

The manifest declares picture-in-picture. MainActivity sets auto-entry during navigation on Android 12 and later, but does not provide a source rectangle for the transition. The portrait test constrains the compact component independently of the activity’s 16:9 system window. Other warnings include dependency versions and drawable placement. See the original lint report for locations.

|Issue|Warnings|
|---|---:|
|GradleDependency|24|
|IconLocation|17|
|UnusedResources|15|
|NewerVersionAvailable|10|
|IconLauncherShape|10|
|UseKtx|8|
|IconDuplicates|5|
|InlinedApi|3|
|LogNotTimber|3|
|AndroidGradlePluginVersion|2|
|ObsoleteSdkInt|2|
|PictureInPictureIssue|1|
|RedundantLabel|1|
|TypographyEllipsis|1|

## APK SHA-256

a2f59f79a26344385386ff2dee17e1a8097b5e8977d530b98533015de6d07534
