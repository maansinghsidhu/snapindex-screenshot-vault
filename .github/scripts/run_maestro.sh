#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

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

FOSS_APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$FOSS_APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
FOSS_APP_ID="io.appfactory.snapindex"
echo "Installing FOSS Debug APK: $FOSS_APK ($FOSS_APP_ID)..."
adb install -r "$FOSS_APK"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --test-output-dir maestro-artifacts/raw-maestro \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "ERROR: No .maestro/*.yaml flows found."
  MAESTRO_EXIT=1
fi

PLAY_APK=$(find app/build/outputs/apk/play/debug -name "*.apk" | head -n 1 || true)
if [ -n "$PLAY_APK" ] && [ -d ".maestro/play" ] && [ -n "$(find .maestro/play -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  echo "Installing Play Debug APK: $PLAY_APK (com.snapindex)..."
  adb install -r "$PLAY_APK"
  maestro test .maestro/play/ \
    --format junit \
    --output maestro-artifacts/maestro-play-report.xml \
    --test-output-dir maestro-artifacts/raw-maestro-play \
    --debug-output maestro-artifacts/debug-play || MAESTRO_EXIT=$?
fi

# Collect button screenshots into maestro-artifacts/buttons/
find . -path './maestro-artifacts/buttons' -prune -o -name '[0-9][0-9]_*.png' -exec cp -f {} maestro-artifacts/buttons/ \; || true
if [ -d "$HOME/.maestro/tests" ]; then
  find "$HOME/.maestro/tests" -name '[0-9][0-9]_*.png' -exec cp -f {} maestro-artifacts/buttons/ \; || true
fi
BTN_COUNT=$(find maestro-artifacts/buttons -name '*.png' | wc -l)
echo "Collected button screenshots: $BTN_COUNT"
if [ "$BTN_COUNT" -eq 0 ]; then
  echo "ERROR: Zero button screenshots collected!"
  MAESTRO_EXIT=1
fi

# 13-language real emulator screenshot sweep on FOSS Debug APK (io.appfactory.snapindex)
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_EXIT=0

find_nav_settings_center() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || return 1
  python3 -c '
import re, sys, xml.etree.ElementTree as ET
tree = ET.parse("/tmp/ui.xml")
for node in tree.iter("node"):
    if node.attrib.get("resource-id") == "nav_settings":
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
sys.exit(1)
'
}

echo "Starting 13-locale screenshot sweep for $FOSS_APP_ID..."
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Locale sweep: $LOCALE ==="
  adb logcat -c || true
  adb shell am force-stop "$FOSS_APP_ID"
  adb shell cmd locale set-app-locales "$FOSS_APP_ID" --locales "$LOCALE"
  adb shell am start -W -n "$FOSS_APP_ID/io.appfactory.snapindex.MainActivity" >/dev/null
  sleep 4

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  if COORDS=$(find_nav_settings_center); then
    X=$(echo "$COORDS" | awk '{print $1}')
    Y=$(echo "$COORDS" | awk '{print $2}')
    adb shell input tap "$X" "$Y"
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "WARNING: Could not locate nav_settings bounds for $LOCALE"
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat during locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_EXIT=1
  fi
done

# Reset app locale override
adb shell cmd locale set-app-locales "$FOSS_APP_ID" --locales "" || true

# Generate visual contact sheets (while preserving all individual full-res PNGs)
if ! python3 -c "import PIL" 2>/dev/null; then
  sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil || \
    python3 -m pip install --break-system-packages --quiet pillow
fi

python3 - <<'PYEOF'
import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont


def make_contact_sheet(pattern: str, out_path: str, cols: int = 4) -> None:
    paths = sorted(glob.glob(pattern))
    if not paths:
        print(f"No screenshots found for {pattern}")
        return
    thumb_w, thumb_h = 360, 800
    label_h = 36
    pad = 16
    rows = math.ceil(len(paths) / cols)
    sheet = Image.new(
        "RGB",
        (cols * thumb_w + (cols + 1) * pad, rows * (thumb_h + label_h) + (rows + 1) * pad),
        (245, 242, 235),
    )
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, p in enumerate(paths):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(p) as im:
            im_rgb = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(im_rgb, (x, y + label_h))
        label = os.path.basename(p)
        draw.text((x + 4, y + 10), label, fill=(24, 24, 27), font=font)
    sheet.save(out_path)
    print(f"Saved contact sheet: {out_path} ({len(paths)} images)")


make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
PYEOF

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -INT screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

if [ "$MAESTRO_EXIT" -ne 0 ]; then
  exit "$MAESTRO_EXIT"
fi
exit "$I18N_EXIT"
