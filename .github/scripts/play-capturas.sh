#!/bin/bash
# Capturas para la ficha de Google Play: 1080x1920 (9:16), en español, barra de estado limpia.
# Quedan en play-capturas/*.png. Nunca hace fallar el flujo.
PKG=com.quintanillasoftware.constelia
mkdir -p play-capturas
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell settings put global hide_error_dialogs 1
adb shell wm size 1080x1920; adb shell wm density 420; sleep 2
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2100 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
W=1080; H=1920
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > ui.xml 2>/dev/null; }
center_of() {
  dump; local b
  b=$(grep -o "<node[^>]*text=\"$1\"[^>]*>" ui.xml | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  [ -z "$b" ] && return 1; set -- $b; echo "$(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))"
}
tap_text() { local p; for i in 1 2 3; do p=$(center_of "$1") && { adb shell input tap $p; return 0; }; sleep 1; done; echo "no encontré: $1"; return 1; }
snap() { sleep 1; adb exec-out screencap -p > "play-capturas/$1.png"; echo "captura $1"; }
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; sleep 3; }
BX=0; BY=0; BW=0; BN=0; BI=0; SOL=()
read_board() {
  local b s
  for i in $(seq 1 20); do
    b=$(adb logcat -d -s ConsteliaDemo:I | grep " board " | tail -1)
    s=$(adb logcat -d -s ConsteliaDemo:I | grep " solution " | tail -1)
    [ -n "$b" ] && [ -n "$s" ] && break; sleep 0.5
  done
  read BX BY BW BN BI < <(echo "$b" | sed 's/.* board //')
  IFS=',' read -r -a SOL < <(echo "$s" | sed 's/.* solution [0-9]* //')
}
cx() { echo $(( BX + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
cy() { echo $(( BY + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
star() { adb shell input tap "$(cx $2)" "$(cy $1)"; }
x_row() { adb shell input swipe "$(cx 0)" "$(cy $1)" "$(cx $((BN-1)))" "$(cy $1)" 700; }

adb shell pm clear $PKG
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am start -W -n $PKG/com.tuestudio.constelia.MainActivity >/dev/null
sleep 10
tap_text "Saltar ›" || true; sleep 2
tap_text "Nombre de jugador" || true
adb shell input text "Aldo"; adb shell input keyevent 111
tap_text "Empezar" || true; sleep 2
snap 02-tutorial
tap_text "Ya sé jugar" || true; sleep 4
link "progreso=1"; sleep 2
snap 01-inicio

adb logcat -c
link "demo=7,2026,MEDIO"; sleep 2
read_board
star 0 "${SOL[0]}"; sleep 0.8; x_row 0; sleep 0.8
star 1 "${SOL[1]}"; sleep 0.8; star 2 "${SOL[2]}"; sleep 0.8
snap 03-partida
P=$(center_of "Pista") && { adb shell input tap $P; sleep 3; snap 04-pista; adb shell input keyevent 4; sleep 1; }
for r in $(seq 3 $((BN-1))); do star $r "${SOL[$r]}"; sleep 0.8; done
sleep 6; snap 05-revelada-a
sleep 8; snap 05-revelada-b

adb shell input keyevent 4; sleep 2
adb logcat -c
link "especial=egipcia"; sleep 1
snap 06-ancestral-aviso
tap_text "Comenzar ✦" || true; sleep 4
read_board
for r in $(seq 0 $((BN-2))); do star $r "${SOL[$r]}"; sleep 0.7; done
snap 07-ancestral-tablero
link "pantalla=mapa"; sleep 3; snap 08-mapa
link "pantalla=logros"; snap 09-logros
link "pantalla=estadisticas"; snap 10-estadisticas
ls -la play-capturas
exit 0
