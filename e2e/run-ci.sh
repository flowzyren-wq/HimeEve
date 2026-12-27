#!/usr/bin/env bash
set +e

mkdir -p e2e-artifacts
APK_PATH=$(ls "$PWD"/apk/*.apk | head -n 1)
if [ -z "$APK_PATH" ] || [ ! -f "$APK_PATH" ]; then
  echo "ERROR: APK not found under $PWD/apk/"
  ls -la "$PWD/apk" || true
  exit 2
fi

echo "=== Installing $APK_PATH ==="
adb install -r -g "$APK_PATH" 2>&1 | tee e2e-artifacts/install.log
if [ "${PIPESTATUS[0]}" -ne 0 ]; then
  echo "ERROR: adb install failed"
  exit 2
fi

echo "=== Clearing logcat & launching HimeEve ==="
adb logcat -c
adb shell am start -W -n com.himeeve.app/.MainActivity 2>&1 | tee e2e-artifacts/am-start.log
sleep 8

PID=$(adb shell pidof com.himeeve.app | tr -d '\r')
echo "=== PID after 8s: '$PID' ==="
adb exec-out screencap -p > e2e-artifacts/launch-8s.png || true
adb logcat -d -s AndroidRuntime:E ActivityManager:E System.err:W libc:F DEBUG:F cr_Crash:E > e2e-artifacts/crash-logcat.txt
adb logcat -d > e2e-artifacts/full-logcat.txt

echo "=== FATAL / ERROR LOGS ==="
cat e2e-artifacts/crash-logcat.txt

echo "=== Running @e2e-dev/mobile tests ==="
cd e2e
E2E_APK_PATH="$APK_PATH" npx e2e run --target android --reporter list,json > ../e2e-artifacts/e2e-output.txt 2>&1
E2E_EXIT=$?
cd ..
cat e2e-artifacts/e2e-output.txt

echo "=== Post-e2e screenshot & crash tail ==="
adb exec-out screencap -p > e2e-artifacts/post-e2e.png || true
adb logcat -d -s AndroidRuntime:E > e2e-artifacts/post-e2e-crash.txt
cat e2e-artifacts/post-e2e-crash.txt

echo "E2E_EXIT=$E2E_EXIT PID=$PID" > e2e-artifacts/summary.txt
if [ -z "$PID" ]; then
  echo "CRASH DETECTED: app process died within 8s of launch!"
  exit 1
fi
exit $E2E_EXIT
