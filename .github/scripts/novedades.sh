#!/bin/bash
# v1.10.0: capturas de las novedades a tamaño de teléfono real (1080×2280).
# Nunca hace fallar la compilación.
mkdir -p capturas/novedades
adb shell wm size 1080x2280; adb shell wm density 420; sleep 3
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; }
foto() { adb exec-out screencap -p > "capturas/novedades/$1.png"; echo "novedad $1"; }
bajar() { adb shell input swipe 540 1700 540 800 500; sleep 1; }
# Progreso de ejemplo y misiones de la noche.
link progreso=1; sleep 5
link pantalla=inicio; sleep 3; foto 01-inicio
bajar; foto 02-inicio-misiones
link misiones=1; sleep 4; bajar; foto 03-misiones-cumplidas
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
b=$(adb shell cat /sdcard/ui.xml | grep -o '<node[^>]*text="🎁 Abrir mi premio"[^>]*>' | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 2; foto 04-misiones-premio; adb shell input keyevent 4; sleep 1; fi
# Pistas con Lucero: la ventana y las tres escenas.
link pistaextra=0; sleep 7; foto 05-pista-ventana
for k in 1 2 3; do link pistaextra=$k; sleep 5; foto "06-pista-escena-$k"; done
# Constelaciones vivas: despertar en el mapa y paseo en la portada.
link despierta=Leo; sleep 2.5; foto 07-despierta-a; sleep 2; foto 07-despierta-b; sleep 2; foto 07-despierta-c
link despierta=Cyg; sleep 9; foto 08-despierta-cisne
link despierta=Leo,portada; sleep 2
for k in 1 2 3 4 5 6; do sleep 3; foto "09-paseo-$k"; done
# Tres culturas nuevas.
for c in maya inca china; do
  link especial=$c; sleep 4; foto "10-$c-presentacion"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  b=$(adb shell cat /sdcard/ui.xml | grep -o '<node[^>]*text="Comenzar ✦"[^>]*>' | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 5; fi
  foto "11-$c-tablero"
done
for f in may-tzab inc-nawi chi-zhinu; do link ficha=$f; sleep 4; foto "12-ficha-$f"; adb shell input keyevent 4; sleep 1; done
# Lo de la primera parte, a este tamaño.
link pantalla=estadisticas; sleep 3; foto 13-estadisticas
link acerca=1; sleep 3; foto 14-acerca
link resuelto=1; sleep 16; foto 15-final; bajar; foto 15-final-2; bajar; foto 15-final-3
adb shell wm size reset; adb shell wm density reset; sleep 3
exit 0
