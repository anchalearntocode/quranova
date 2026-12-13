#!/bin/bash
export MSYS_NO_PATHCONV=1
ADB=/c/Users/alkha/AppData/Local/Android/Sdk/platform-tools/adb
D="-s 8aed41fc"
QADIR=/c/Users/alkha/Documents/Qoder/2026-11-18/1bb3b8ac/quranova/shots/qa
mkdir -p "$QADIR"

dump() { $ADB $D shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1; $ADB $D shell cat /data/local/tmp/ui.xml 2>/dev/null; }
texts() { dump | grep -o 'text="[^"]\+"' | sed 's/text="//;s/"$//'; }
shot() { $ADB $D exec-out screencap -p > "$QADIR/$1.png"; }

xy_of() {
  dump | LABEL="$1" python -c "
import sys,re,os
x=sys.stdin.read(); lbl=os.environ['LABEL']
for m in re.finditer(r'<node[^>]*>',x):
    s=m.group(0); t=re.search(r'text=\"([^\"]*)\"',s)
    if t and t.group(1)==lbl:
        b=re.search(r'bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',s)
        if b: print((int(b.group(1))+int(b.group(3)))//2,(int(b.group(2))+int(b.group(4)))//2); break
"
}
tap_text() { local xy=$(xy_of "$1"); if [ -n "$xy" ]; then $ADB $D shell input tap $xy; else echo "NOTFOUND:$1"; fi; }

edit_xy() {
  dump | IDX="$1" python -c "
import sys,re,os
x=sys.stdin.read(); idx=int(os.environ['IDX']); i=0
for m in re.finditer(r'<node[^>]*EditText[^>]*>',x):
    s=m.group(0); b=re.search(r'bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',s)
    if i==idx: print((int(b.group(1))+int(b.group(3)))//2,(int(b.group(2))+int(b.group(4)))//2)
    i+=1
"
}
clear_focus() { $ADB $D shell input keyevent 123; for i in $(seq 1 45); do $ADB $D shell input keyevent 67; done; }

keyboard_state() { $ADB $D shell dumpsys input_method | grep -o 'mInputShown=[a-z]*' | head -1; }

login() {
  local u="$1" p="$2"
  $ADB $D shell input keyevent 111; sleep 1
  local f=$(edit_xy 0); local x=$(echo $f|awk '{print $1}'); local y=$(echo $f|awk '{print $2}')
  $ADB $D shell input tap $x $y; sleep 2
  clear_focus; $ADB $D shell input text "$u"; sleep 2
  $ADB $D shell input keyevent 111; sleep 2
  f=$(edit_xy 1); x=$(echo $f|awk '{print $1}'); y=$(echo $f|awk '{print $2}')
  $ADB $D shell input tap $x $y; sleep 2
  clear_focus; $ADB $D shell input text "$p"; sleep 2
  $ADB $D shell input keyevent 111; sleep 2
  local m=$(xy_of "Masuk"); $ADB $D shell input tap $m; sleep 13
}

logout() {
  $ADB $D shell input tap 1150 220; sleep 2
  $ADB $D shell input swipe 600 2300 600 300 300; sleep 1
  $ADB $D shell input swipe 600 2300 600 300 300; sleep 1
  local xy=$(xy_of "Keluar dari akun"); echo "logout@${xy:-none}"
  [ -n "$xy" ] && $ADB $D shell input tap $xy; sleep 10
}

tab() { tap_text "$1"; sleep 4; }
