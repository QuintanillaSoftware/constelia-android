#!/bin/bash
# v1.10.0: capturas de las novedades a tamaño de teléfono real (1080×1920).
# Nunca hace fallar la compilación.
mkdir -p capturas/novedades
adb shell wm size 1080x1920; adb shell wm density 420; sleep 3
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; }
foto() { adb logcat -d -b crash | grep -q constelia && { echo "CIERRE antes de $1"; adb logcat -d -b crash | head -30; adb logcat -b crash -c; touch novedades-cierre; }; adb exec-out screencap -p > "capturas/novedades/$1.png"; echo "novedad $1"; }
toca() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b; b=$(adb shell cat /sdcard/ui.xml | grep -o "<node[^>]*text=\"$1\"[^>]*>" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  [ -n "$b" ] || { echo "no encontré: $1"; return 1; }
  set -- $b; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 ))
}
bajar() { adb shell input swipe 540 1250 540 500 500; sleep 1; }
# Progreso de ejemplo y misiones de la noche.
link progreso=1; sleep 5
link pantalla=inicio; sleep 3; foto 01-inicio
bajar; foto 02-inicio-misiones
link misiones=1; sleep 4; bajar; foto 03-misiones-cumplidas
toca "[^\"]*Abrir mi premio" && { sleep 2; foto 04-misiones-premio; adb shell input keyevent 4; sleep 1; }
# Pistas con Lucero: la ventana y las tres escenas.
link pistaextra=0; sleep 7; foto 05-pista-ventana
link progreso=1; sleep 3
for k in 1 2 11 12 13 21 22 23; do link pistaextra=$k; sleep 5; foto "06-pista-escena-$k"; done
# Constelaciones vivas: despertar en el mapa y paseo en la portada.
link despierta=Leo; sleep 2.5; foto 07-despierta-a; sleep 2; foto 07-despierta-b; sleep 2; foto 07-despierta-c
link despierta=Cyg; sleep 9; foto 08-despierta-cisne
link despierta=Leo,portada; sleep 2
for k in 1 2 3 4 5 6; do sleep 3; foto "09-paseo-$k"; done
# Tres culturas nuevas.
for c in maya inca china; do
  link especial=$c; sleep 4; foto "10-$c-presentacion"
  link especial=$c,jugar; sleep 6; foto "11-$c-tablero"
done
for f in may-tzab inc-nawi chi-zhinu; do link ficha=$f; sleep 4; foto "12-ficha-$f"; adb shell input keyevent 4; sleep 1; done
# Lo de la primera parte, a este tamaño.
link pantalla=estadisticas; sleep 3; foto 13-estadisticas
link acerca=1; sleep 3; foto 14-acerca
link resuelto=1; sleep 16; foto 15-final; bajar; foto 15-final-2; bajar; foto 15-final-3
# v1.10.1: las pantallas ordenadas en recuadros.
link pantalla=archivo; sleep 3; foto 16-archivo; toca "Por resolver" && { sleep 1; foto 16-archivo-pendientes; }
link pantalla=tiempos; sleep 3; foto 17-tiempos; toca "7×7" && { sleep 1; foto 17-tiempos-7; }
link pantalla=logros; sleep 3; foto 18-logros; toca "Rango" && { sleep 1; foto 18-logros-rango; }; toca "Eventos" && { sleep 1; foto 18-logros-eventos; }
link pantalla=ajustes; sleep 3; foto 19-ajustes; bajar; foto 19-ajustes-2; bajar; foto 19-ajustes-3
link pantalla=culturas; sleep 3; foto 20-culturas
link pantalla=comojugar; sleep 3; foto 21-como-se-juega
link pantalla=estadisticas; sleep 3; toca "Calendario" && { sleep 1; foto 22-calendario; }
link pantalla=tiempos; sleep 3; adb shell input tap 540 1050; sleep 4; foto 23-tiempo-constelacion
link pantalla=inicio; sleep 3; bajar; bajar; foto 24-inicio-abajo
# v1.10.2: el Cielo ancestral respeta el tamaño y la dificultad elegidos.
link eleccion=8,EXPERTO; sleep 4; foto 25-eleccion-aviso; toca "Comenzar ✦" && { sleep 7; foto 25-eleccion-tablero; }
link pantalla=inicio; sleep 3; bajar; foto 25-eleccion-inicio
link pantalla=culturas; sleep 3; toca "polinesio"; sleep 2; foto 25-eleccion-ventana; adb shell input keyevent 4; sleep 1
adb shell wm size reset; adb shell wm density reset; sleep 3
exit 0
