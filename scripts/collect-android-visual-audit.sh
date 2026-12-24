#!/usr/bin/env bash
# Keep each native screenshot test isolated so a crash cannot prevent the
# other screens from being rendered. Preserve files before the next test.
set -euo pipefail
mkdir -p visual-audit/logs
./gradlew -Dorg.gradle.java.home="$JAVA_HOME" :app:assembleDebug :app:assembleDebugAndroidTest
app_apk=app/build/outputs/apk/debug/ContextRouteAI-debug.apk
test_apk=$(find app/build/outputs/apk/androidTest/debug -type f -name '*.apk' -print -quit)
test -f "$app_apk"
test -n "$test_apk"
adb install -r -t "$app_apk"
adb install -r -t "$test_apk"
package=com.aistudio.contextroute.kxmpzq
runner=$(adb shell pm list instrumentation | tr -d '\r' | sed -n "s/^instrumentation:\([^ ]*\) (target=$package)$/\1/p" | head -n 1)
if [ -z "$runner" ]; then
    adb shell pm list instrumentation
    exit 1
fi
methods=(
    screen00Splash screen01Home screen02LocationSearch screen03SelectDestination
    screen04TravelContext screen05Alternatives screen06Details screen07Preview
    screen08LiveNavigation screen09Assistance screen10Emergency screen11Facilities
    screen12Explore screen13Category screen14Destination screen15Nearby
    screen16Hazard screen17Profile screen18Saved screen19Recent
    screen20Vehicle screen21Preferences screen22Settings screen23Offline screen24Help
    wizardStep01 wizardStep02 wizardStep03 wizardStep04 wizardStep05
    routeLoadingState routeOfflineState
)
status=0
for method in "${methods[@]}"; do
    echo "Running $method"
    adb logcat -c || true
    if ! adb shell am instrument -w -e class "com.example.ScreenScreenshotAuditTest#$method" "$runner" | tee "visual-audit/logs/$method.txt"; then
        status=1
    fi
    if ! grep -Eq 'OK \(1 test\)' "visual-audit/logs/$method.txt"; then
        echo "::warning::Native screen test did not pass: $method"
        adb logcat -d > "visual-audit/logs/$method-logcat.txt" || true
        status=1
    fi
    adb pull "/sdcard/Android/data/$package/files/visual-audit/." visual-audit/ >/dev/null || true
done
count=$(find visual-audit -maxdepth 1 -type f -name '*.png' | wc -l)
echo "Native PNG count: $count"
if [ "$count" -ne 32 ]; then status=1; fi
exit "$status"
