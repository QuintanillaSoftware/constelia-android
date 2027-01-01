#!/bin/bash
# v1.10.0: las estrellas fugaces activan «Verificar», con toques reales sobre el tablero.
#  1) Verificar empieza dormido (0/5) y al tocarlo lo dice, sin revisar nada.
#  2) Se atrapan 5 estrellas de las que pasan solas: se activa.
#  3) Se usa una vez y vuelve a 0/5.
# El juego escribe en el registro (solo en la versión de prueba) por dónde pasa cada estrella.
mkdir -p capturas
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null; }
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; }
tap() {
  # Con animaciones en pantalla, uiautomator a veces no responde a la primera.
  for _ in 1 2 3 4 5; do
    b=$(dump | grep -o "<node[^>]*text=\"$1\"[^>]*>" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    [ -n "$b" ] && break; sleep 1
  done
  [ -n "$b" ] || { echo "FUGACES: no encontré '$1'"; return 1; }
  set -- $b; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
}
fail() { adb exec-out screencap -p > capturas/40-fugaces-fallo.png; adb logcat -d -s ConsteliaDemo:I | tail -20; echo "FUGACES: FALLÓ ($1)"; exit 1; }
adb shell am force-stop com.quintanillasoftware.constelia
adb shell am start -W -n com.quintanillasoftware.constelia/com.tuestudio.constelia.MainActivity >/dev/null; sleep 6
adb logcat -c
link "fugaces=0"; sleep 4
tap "Verificar" || fail "sin botón"
sleep 0.5
dump | grep -q "Verificar está dormido" || fail "no avisa que está dormido"
adb exec-out screencap -p > capturas/40-fugaces-dormido.png
read BX BY BW BN BI < <(adb logcat -d -s ConsteliaDemo:I | grep " board " | tail -1 | sed 's/.* board //')
[ -n "$BW" ] || fail "sin datos del tablero"
echo "Tablero $BX $BY $BW"
last=""; got=0; end=$((SECONDS + 200))
while [ $SECONDS -lt $end ] && [ $got -lt 5 ]; do
  l=$(adb logcat -d -s ConsteliaDemo:I | grep -E " star " | tail -1)
  if [ -n "$l" ] && [ "$l" != "$last" ]; then
    last="$l"
    # Punto al 70 % del camino (en milésimas del tablero): se toca hasta que la estrella llega ahí.
    read SX SY < <(echo "$l" | sed 's/.* star //')
    X=$(( BX + BI + (BW - 2*BI) * SX / 1000 )); Y=$(( BY + BI + (BW - 2*BI) * SY / 1000 ))
    # Tarda ~2,5 s en llegar ahí y el teléfono virtual es lento: se toca sin parar durante 4 s.
    adb shell "end=\$((\$(date +%s)+4)); while [ \$(date +%s) -lt \$end ]; do input tap $X $Y; done"
    got=$(adb logcat -d -s ConsteliaDemo:I | grep -c " caught ")
    echo "atrapadas: $got"
    [ $got -eq 3 ] && adb exec-out screencap -p > capturas/41-fugaces-tres.png
  fi
  sleep 0.2
done
[ $got -ge 5 ] || fail "solo atrapó $got"
sleep 0.5; adb exec-out screencap -p > capturas/42-fugaces-activado.png
# Algo que revisar: una marca en la casilla del centro.
adb shell input tap $(( BX + BW / 2 )) $(( BY + BW / 2 )); sleep 0.5
tap "Verificar"; sleep 0.5
adb exec-out screencap -p > capturas/43-fugaces-verificado.png
adb logcat -d -s ConsteliaDemo:I | grep -q " verify used" || fail "Verificar no se usó"
echo "FUGACES: bien, 5 atrapadas, Verificar activado y usado"
link "fugaces=2"; sleep 1.2; adb exec-out screencap -p > capturas/44-fugaces-pasando.png
link "pantalla=comojugar"; sleep 2
for k in 1 2 3 4 5 6; do tap "Siguiente ›"; sleep 0.7; done
sleep 3; adb exec-out screencap -p > capturas/45-regla-fugaces.png
sleep 4; adb exec-out screencap -p > capturas/46-regla-fugaces-activado.png
link "pantalla=inicio"; sleep 1
