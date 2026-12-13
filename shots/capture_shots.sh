#!/usr/bin/env bash
# Capture fresh screenshots (light mode) from device 8aed41fc.
set -u
export MSYS_NO_PATHCONV=1
ADB=/c/Users/alkha/AppData/Local/Android/Sdk/platform-tools/adb
DEV="-s 8aed41fc"
OUT="/c/Users/alkha/Documents/Qoder/2026-11-18/1bb3b8ac/quranova/shots/fitur"
PKG=id.quranova.app
mkdir -p "$OUT"

shot() { # $1 filename, $2 optional max scroll swipes
  local name="$1" swipes="${2:-0}"
  for _ in $(seq 1 "$swipes" 2>/dev/null); do $ADB $DEV shell input swipe 600 2100 600 900 250; sleep 0.8; done
  sleep 0.6
  $ADB $DEV exec-out screencap -p > "$OUT/$name.png"
  echo "shot $name"
}

texts() {
  $ADB $DEV shell uiautomator dump /data/local/tmp/ui.xml >/dev/null
  $ADB $DEV shell cat /data/local/tmp/ui.xml > /tmp/ui.xml
  grep -o 'text="[^"]*" [^>]*bounds="[^"]*"' /tmp/ui.xml \
    | grep -v 'text=""' | sed 's/ resource-id.*bounds=/ bounds=/'
}

# tap by exact visible label via uiautomator bounds center
tap_text() {
  local label="$1"
  texts > /tmp/t.txt
  local b
  b=$(grep -F "text=\"$label\"" /tmp/t.txt | head -1 | grep -o 'bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"')
  if [ -z "$b" ]; then echo "NOTFOUND $label"; return 1; fi
  local x1 y1 x2 y2
  read x1 y1 x2 y2 < <(echo "$b" | sed -E 's/.*\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\].*/\1 \2 \3 \4/')
  $ADB $DEV shell input tap $(( (x1+x2)/2 )) $(( (y1+y2)/2 ))
  sleep 1.4
}

login() { # $1 nim/email, $2 password
  $ADB $DEV shell am force-stop $PKG
  $ADB $DEV shell am start -n $PKG/.MainActivity >/dev/null
  sleep 4
  # NIM field sits ~80px above the password label at rest.
  tap_text "Kata sandi" >/dev/null
  $ADB $DEV shell input tap 600 990; sleep 0.6
  $ADB $DEV shell input text "$1"; sleep 0.6
  $ADB $DEV shell input tap 600 1140; sleep 0.6
  $ADB $DEV shell input text "$2"; sleep 0.6
  $ADB $DEV shell input keyevent 111  # ESC hides keyboard
  sleep 0.8
  tap_text "Masuk" >/dev/null
  sleep 9
}

logout() {
  $ADB $DEV shell input tap 1150 220; sleep 1.8
  $ADB $DEV shell input swipe 600 2200 600 600 400; sleep 1.2
  tap_text "Keluar dari akun" >/dev/null
  sleep 4
}

open_sheet() { $ADB $DEV shell input tap 1150 220; sleep 1.8; }

"$@"
