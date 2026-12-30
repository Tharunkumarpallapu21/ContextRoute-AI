# Native implementation review

The source is based on Android main at 29ab17a. The existing feature branch added splash changes in 6308f71. The source map in docs/fidelity.md covers the 30 reference states. The initial inventory covered 119 Kotlin source and test files, 59 WebP assets and the Android resources. This was a structural scan with targeted code review. It did not establish a passing pre-change baseline or a line-by-line certification of the whole repository.

## Scope of changes

- Compose retains the Home and Explore navigation graphs and Report tab. The shared headers, light palette, bottom tabs and wizard reuse the app typography, drawables and premium illustration registry.
- The wizard continues to use RoutePlannerUiState and the existing route selection and search callbacks. Direct GPS and map actions invoke the native workflows. The step body scrolls independently of its actions. A compact mode hides artwork at short heights or large font scales.
- Route details now surface the provider suitability reasons and preference caveats. The loading caption no longer assumes OSRM. The providers, route scoring, GPS calculations and map renderers were left in place.
- The non-exported foreground service handles a second PendingIntent for voice control. An in-process StateFlow synchronizes the notification with speech during navigation. Speech stops on mute. Exit remains available. The service scope is cancelled at destruction. Process death, background restrictions and Android 16 notification behavior need device coverage.
- Profile edits use the existing save callback. Travel and vehicle options preserve their selection callbacks and test tags. The report flow, photo handling, emergency dialer, sharing and trusted contact actions remain connected. Real emergency calls were not made.
- No schema, backend, Gradle dependency, permission or credential changes. The wrapper was made executable. Test fixtures live in the unit test source set.

## Risks and limits

The existing large multi-screen files remain. Profile offers both inline editing and the existing dialog. The app still has separate map implementations for navigation and preview. System insets, keyboard handling, configuration changes, font scaling, talkback, process restoration and performance require device checks. Preservation of handlers does not establish behavioral equivalence. No sign-off on production safety or visual fidelity is implied.
