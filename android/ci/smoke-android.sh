#!/usr/bin/env bash
# Run only on a disposable GitHub runner. Never target a connected phone.
set -euo pipefail
[[ "${GITHUB_ACTIONS:-}" == true && "${RUNNER_ENVIRONMENT:-}" == github-hosted ]]
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image='system-images;android-36;google_apis;x86_64'
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
mkdir -p "$ANDROID_AVD_HOME"
sdkmanager 'emulator' 'platform-tools' "$image" > "$RUNNER_TEMP/android-sdk.log"
avd="$ANDROID_AVD_HOME/samsung_smoke.avd"
avdmanager create avd -n samsung_smoke -k "$image" -p "$avd" -d pixel_6
test -s "$avd/config.ini"
if [[ ! -s "$ANDROID_AVD_HOME/samsung_smoke.ini" ]]; then
    printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-36\n' "$avd" > "$ANDROID_AVD_HOME/samsung_smoke.ini"
fi
emulator -list-avds | grep -x samsung_smoke
if [[ ! -w /dev/kvm ]]; then
    sudo chown "$(id -u)" /dev/kvm
fi
emulator -avd samsung_smoke -port 5554 -no-snapshot -no-window -no-boot-anim -no-audio \
    -gpu swiftshader -no-metrics -camera-back none -camera-front none \
    > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
device() { adb -s emulator-5554 "$@"; }
for ((i=0; i<150; i++)); do
    if ! kill -0 "$pid" 2>/dev/null; then tail -40 "$RUNNER_TEMP/emulator.log"; exit 1; fi
    if [[ "$(device shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
    sleep 2
done
[[ "$(device shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
device shell input keyevent KEYCODE_WAKEUP
device shell wm dismiss-keyguard
pkg=com.skyphone.overlay.samsung.debug
component="$pkg/com.skyphone.overlay.MainActivity"
device install app/build/outputs/apk/debug/app-debug.apk
for action in MAIN ASSIST; do
    device shell am force-stop "$pkg"
    device shell am start -W -a "android.intent.action.$action" -n "$component" | tee "$RUNNER_TEMP/start.log"
    grep -q 'Status: ok' "$RUNNER_TEMP/start.log"
    sleep 2
    device shell pidof "$pkg"
    device shell dumpsys activity activities > "$RUNNER_TEMP/activity.txt"
    grep -E "(mResumedActivity|topResumedActivity|ResumedActivity).*\b$pkg/" "$RUNNER_TEMP/activity.txt"
    device shell dumpsys activity services "$pkg" > "$RUNNER_TEMP/services.txt"
    if grep -q 'ServiceRecord.*OverlayService' "$RUNNER_TEMP/services.txt"; then
        echo 'Unexpected screen sharing service on a fresh installation'
        exit 1
    fi
    echo "API 36 $action passed without starting screen sharing" | tee -a "$GITHUB_STEP_SUMMARY"
done
