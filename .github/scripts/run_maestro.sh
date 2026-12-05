#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"

mkdir -p maestro-artifacts

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
  export PATH="$HOME/.maestro/bin:$PATH"
fi

maestro --version

# Prevent background system ANR dialogs (e.g. Pixel Launcher) and immersive tip overlays from stealing focus on CI emulators
adb shell settings put secure anr_show_background 0 || true
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p io.appfactory.snapindex -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect named screenshots into maestro-artifacts/
find . -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/ \; || true
find .maestro -maxdepth 1 -name '*.png' -exec mv -f {} maestro-artifacts/ \; || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -INT screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

exit "$MAESTRO_EXIT"
