#!/bin/bash
# v1.8.1: ¿los botones de la portada responden al primer toque justo después de volver a ella,
# sin desplazar la pantalla? Vuelve a la portada 6 veces y toca "Cambiar ›" al instante.
# Informativo: escribe el resultado y nunca hace fallar la compilación.
mkdir -p capturas
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null; }
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=inicio" >/dev/null; sleep 4
b=$(dump | grep -o '<node[^>]*text="Cambiar ›"[^>]*>' | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
if [ -z "$b" ]; then echo "PRUEBA DE TOQUES: no encontré 'Cambiar ›'"; exit 0; fi
set -- $b; X=$(( ($1 + $3) / 2 )); Y=$(( ($2 + $4) / 2 ))
ok=0
for k in 1 2 3 4 5 6; do
  adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=estadisticas" >/dev/null; sleep 1.5
  adb shell input keyevent 4; sleep 0.3
  adb shell input tap $X $Y; sleep 1.2
  if dump | grep -q 'text="Tamaño"'; then ok=$((ok+1)); else adb exec-out screencap -p > "capturas/toque-fallido-$k.png"; fi
  adb shell input keyevent 4; sleep 0.8
done
echo "PRUEBA DE TOQUES: $ok de 6 toques respondieron al primer intento"
