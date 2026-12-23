#!/bin/bash
# Subscribes to Cloud Blogger and takes the store pictures at the Fold 7's cover and inner screen sizes.
P=com.imtrinity94.hingetimes; mkdir -p shots
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell wm size 1080x2520; adb shell wm density 420; sleep 3
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
bar() { demo enter; demo clock -e hhmm 0830; demo battery -e level 100 -e plugged false; demo network -e wifi show -e level 4 -e fully true; demo network -e mobile hide; demo notifications -e visible false; }
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
where() { dump | grep "text=\"$1" | head -1 | grep -oE 'bounds="[^"]*"' | tr -c '0-9\n' ' ' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'; }
tap() { XY=$(where "$1"); [ -n "$XY" ] && adb shell input tap $XY || echo "No \"$1\" on screen"; sleep 3; }
shot() { sleep 2; adb exec-out screencap -p > shots/$1.png; dump | grep -oE 'text="[^"]+" .*bounds="[^"]*"' | sed -E 's/" .*bounds=/" /' > shots/$1.txt; }
adb shell am start -W -a android.intent.action.SEND -t text/plain -e android.intent.extra.TEXT https://cloudblogger.co.in -n $P/.MainActivity
sleep 20; shot 0-share; tap Subscribe; sleep 25
adb shell am force-stop $P; bar; adb shell am start -W -n $P/.MainActivity; sleep 25; bar; shot a-front-cover
tap "READ TODAY"; shot b-page1
W() { adb shell input tap 980 1300; sleep 3; }
W; shot c-page2; W; shot d-page3; W; shot d-page4
adb shell input keyevent BACK; sleep 2
adb shell am force-stop $P; adb shell wm size 1968x2184; sleep 4; bar; adb shell am start -W -n $P/.MainActivity; sleep 20; shot e-front-open
tap Aa; shot f-settings; adb shell input keyevent BACK; sleep 2; tap Sources; shot g-sources; adb shell input keyevent BACK; sleep 2
adb shell input swipe 980 1900 980 300 200; sleep 1; adb shell input swipe 980 1900 980 300 200; sleep 1; adb shell input swipe 980 1900 980 300 200; sleep 1; adb shell input swipe 980 1900 980 300 200; sleep 2; shot h-end
tap "READ TODAY"; shot i-spread1
V() { adb shell input tap 1850 1200; sleep 3; }
V; shot i-spread2; V; shot i-spread3; V; shot i-spread4; V; shot i-spread5
adb logcat -d -b crash > shots/crash.txt; exit 0
