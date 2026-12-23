#!/usr/bin/env bash
set -u
mkdir -p visual-audit
status=0
./gradlew -Dorg.gradle.java.home="$JAVA_HOME" :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.ScreenScreenshotAuditTest || status=$?
adb pull /sdcard/Android/data/com.aistudio.contextroute.kxmpzq/files/visual-audit/. visual-audit/ || status=1
count=$(find visual-audit -type f -name '*.png' | wc -l)
echo "Native PNG count: $count"
if [ "$count" -ne 25 ]; then status=1; fi
exit "$status"
