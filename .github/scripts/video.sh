#!/bin/bash
# Graba partidas reales en el emulador para el video promocional.
# Los toques son reales (adb); el juego solo informa en el registro dónde está
# el tablero y cuál es la solución (solo en la versión de prueba).
# Deja los clips en video/*.mp4 y capturas de control en video/*.png.
mkdir -p video
read W H < <(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr 'x' ' ')
echo "Pantalla ${W}x${H}"

# Animaciones normales (el emulador de pruebas las apaga) y toques visibles.
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell settings put system show_touches 1
# Sin avisos de "La app no responde" del sistema (el lanzador tarda en el emulador recién encendido).
adb shell settings put global hide_error_dialogs 1
adb shell settings put global anr_show_background 0
sleep 25
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1

dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > ui.xml 2>/dev/null; }
# Centro del elemento con ese texto ("x y"), sin desplazar la pantalla.
center_of() {
  dump
  local b
  b=$(grep -o "<node[^>]*text=\"$1\"[^>]*>" ui.xml | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  [ -z "$b" ] && return 1
  set -- $b
  echo "$(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))"
}
tap_text() {
  local p
  for intento in 1 2 3; do
    p=$(center_of "$1") && { adb shell input tap $p; return 0; }
    sleep 1
  done
  echo "no encontré: $1"; return 1
}
snap() { adb exec-out screencap -p > "video/$1.png"; }

REC=""
rec_start() { REC=$1; adb shell rm -f "/sdcard/$1.mp4"; adb shell screenrecord --bit-rate 16000000 --time-limit 170 "/sdcard/$1.mp4" & sleep 1.2; }
rec_stop() { sleep 0.5; adb shell pkill -INT screenrecord; sleep 3; adb pull "/sdcard/$REC.mp4" "video/$REC.mp4"; ls -la "video/$REC.mp4"; }

# Datos del tablero en pantalla (los escribe el juego en el registro).
BX=0; BY=0; BW=0; BN=0; BI=0; SOL=()
read_board() {
  local b s
  for i in $(seq 1 20); do
    b=$(adb logcat -d -s ConsteliaDemo:I | grep " board " | tail -1)
    s=$(adb logcat -d -s ConsteliaDemo:I | grep " solution " | tail -1)
    [ -n "$b" ] && [ -n "$s" ] && break
    sleep 0.5
  done
  read BX BY BW BN BI < <(echo "$b" | sed 's/.* board //')
  IFS=',' read -r -a SOL < <(echo "$s" | sed 's/.* solution [0-9]* //')
  echo "Tablero x=$BX y=$BY ancho=$BW n=$BN margen=$BI solución=${SOL[*]}"
}
cx() { echo $(( BX + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
cy() { echo $(( BY + BI + ( (BW - 2*BI) * (2*$1 + 1) ) / (2*BN) )); }
star() { adb shell input tap "$(cx $2)" "$(cy $1)"; }
x_row() { adb shell input swipe "$(cx 0)" "$(cy $1)" "$(cx $((BN-1)))" "$(cy $1)" 700; }
x_col() { adb shell input swipe "$(cx $1)" "$(cy 0)" "$(cx $1)" "$(cy $((BN-1)))" 700; }

# ---------- Jugador nuevo ----------
adb shell pm clear com.quintanillasoftware.constelia
adb shell am start -W -n com.quintanillasoftware.constelia/com.tuestudio.constelia.MainActivity >/dev/null
sleep 8
tap_text "Saltar ›" || true; sleep 2
tap_text "Nombre de jugador" || true
adb shell input text "Aldo"; adb shell input keyevent 111
tap_text "Empezar" || true; sleep 2
tap_text "Ya sé jugar" || true; sleep 3
snap 00-inicio

# ---------- Clip 1: pantalla de inicio ----------
rec_start 01-inicio
sleep 3
adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*45/100)) 900; sleep 2
adb shell input swipe $((W/2)) $((H*45/100)) $((W/2)) $((H*75/100)) 900; sleep 2
rec_stop

# ---------- Clip 2: una partida completa (7×7) ----------
adb logcat -c
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?demo=7,2026,MEDIO" >/dev/null
sleep 5
read_board
PISTA=$(center_of "Pista")
snap 02-partida-inicio
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
rec_start 02-partida
sleep 2
star 0 "${SOL[0]}"; sleep 1.0
x_row 0; sleep 0.9
star 1 "${SOL[1]}"; sleep 1.0
x_col "${SOL[1]}"; sleep 0.9
# Un error a propósito: estrella pegada a otra (se pone roja) y se quita.
c=$(( SOL[1] + 1 )); [ $c -ge $BN ] && c=$(( SOL[1] - 1 ))
star 2 $c; sleep 1.6
star 2 $c; sleep 0.9
# Pedir una pista.
[ -n "$PISTA" ] && { adb shell input tap $PISTA; sleep 3.2; }
snap 02-partida-pista
for r in $(seq 2 $((BN-1))); do
  star $r "${SOL[$r]}"; sleep 0.9
  [ $r -eq 3 ] && { x_row 3; sleep 0.8; }
done
sleep 17
snap 02-partida-revelada
rec_stop

# ---------- Clip 3: un Cielo ancestral (Egipto) ----------
adb shell input keyevent 4; sleep 2
adb logcat -c
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?especial=egipcia" >/dev/null
sleep 4
COMENZAR=$(center_of "Comenzar ✦")
snap 03-ancestral-aviso
rec_start 03-ancestral
sleep 2.5
[ -n "$COMENZAR" ] && adb shell input tap $COMENZAR
sleep 4
read_board
for r in $(seq 0 $((BN-1))); do
  star $r "${SOL[$r]}"; sleep 0.8
done
sleep 16
snap 03-ancestral-revelado
rec_stop

ls -la video
exit 0
