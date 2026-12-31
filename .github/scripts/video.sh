#!/bin/bash
# Clips verticales (9:16) para el video de 2027. Toques reales (adb) sobre la versión de prueba.
mkdir -p clips-2027
P=com.quintanillasoftware.constelia
adb shell wm size 1080x1920; adb shell wm density 400
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
adb shell settings put system show_touches 1
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
adb shell settings put global sysui_demo_allowed 1
D="adb shell am broadcast -a com.android.systemui.demo -e command"
$D enter >/dev/null; $D clock -e hhmm 1200 >/dev/null; $D battery -e level 100 -e plugged false >/dev/null; $D notifications -e visible false >/dev/null
sleep 20
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
W=1080; H=1920
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > ui.xml 2>/dev/null; }
center_of() { dump; local b; b=$(grep -o "<node[^>]*text=\"$1\"[^>]*>" ui.xml | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' '); [ -z "$b" ] && return 1; set -- $b; echo "$(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))"; }
tap_text() { local p; for i in 1 2 3; do p=$(center_of "$1") && { adb shell input tap $p; return 0; }; sleep 1; done; echo "no encontré: $1"; return 1; }
snap() { adb exec-out screencap -p > "clips-2027/$1.png"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d 'constelia://cielo?$1' $P" >/dev/null; }
REC=""
rec_start() { REC=$1; adb shell screenrecord --bit-rate 16000000 --time-limit 120 "/sdcard/$1.mp4" & sleep 1.2; }
rec_stop() { sleep 0.5; adb shell pkill -INT screenrecord; sleep 3; adb pull "/sdcard/$REC.mp4" "clips-2027/$REC.mp4"; }
read_board() {
  local b s
  for i in $(seq 1 30); do
    b=$(adb logcat -d -s ConsteliaDemo:I | grep " board " | tail -1); s=$(adb logcat -d -s ConsteliaDemo:I | grep " solution " | tail -1)
    [ -n "$b" ] && [ -n "$s" ] && break; sleep 0.5
  done
  read BX BY BW BN BI < <(echo "$b" | sed 's/.* board //')
  IFS=',' read -r -a SOL < <(echo "$s" | sed 's/.* solution [0-9]* //')
  echo "Tablero $BX $BY $BW $BN $BI ${SOL[*]}"
}
cx() { echo $(( BX + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
cy() { echo $(( BY + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
# Toques encadenados dentro del teléfono, para que la partida tenga ritmo.
play() { local c="" r; for r in "$@"; do c="$c input tap $(cx ${SOL[$r]}) $(cy $r); sleep $PAUSA;"; done; adb shell "$c"; }

adb shell pm clear $P
adb shell am start -W -n $P/com.tuestudio.constelia.MainActivity >/dev/null; sleep 8
tap_text "Saltar ›"; sleep 2
tap_text "Nombre de jugador"; adb shell input text "Luna"; adb shell input keyevent 111
tap_text "Empezar"; sleep 2; tap_text "Ya sé jugar"; sleep 2
link "progreso=1"; sleep 3; link "pantalla=inicio"; sleep 3; snap inicio
rec_start inicio; adb shell input swipe 150 260 930 420 900; sleep 1.5; adb shell input swipe 540 1450 540 700 700; sleep 2; rec_stop

partida() { # nombre, demo, orden de filas
  local n=$1 d=$2; shift 2
  adb logcat -c; link "demo=$d"; sleep 5; read_board; snap $n-0
  rec_start $n; sleep 1; PAUSA=0.25; play "$@"; sleep 9; rec_stop; snap $n-1; adb shell input keyevent 4; sleep 2
}
partida partida8 8,2027,MEDIO 3 0 6 1 5 2 7 4
partida partida10 10,27,MEDIO 4 9 0 7 2 5 1 8 3 6
for c in azteca egipcia nordica; do
  adb logcat -c; link "especial=$c"; sleep 4; B=$(center_of "Comenzar ✦"); snap esp-$c-0
  rec_start esp-$c; sleep 1.5; [ -n "$B" ] && adb shell input tap $B; sleep 3; read_board; snap esp-$c-1
  PAUSA=0.25; play $(seq 0 $((BN-1))); sleep 9; rec_stop; snap esp-$c-2; adb shell input keyevent 4; sleep 2
done
ls -la clips-2027
exit 0
