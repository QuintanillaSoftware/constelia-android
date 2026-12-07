#!/bin/bash
# Recorre la app en el emulador y saca capturas de pantalla (para revisar el diseño).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
mkdir -p capturas
read W H < <(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr 'x' ' ')
shot() { sleep 2; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
tap_text() {
  for intento in 1 2 3; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb shell cat /sdcard/ui.xml > ui.xml 2>/dev/null
    b=$(grep -o "<node[^>]*text=\"$1\"[^>]*>" ui.xml | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    if [ -n "$b" ]; then
      set -- $b
      adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 ))
      return 0
    fi
    adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*40/100)) 300
    sleep 1
  done
  echo "no encontré: $1"
  return 1
}
rawshot() { adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
sleep 7; rawshot 00-video-primera-vez
tap_text "Saltar ›" || true
shot 01-perfil
tap_text "Nombre de jugador" || true
adb shell input text "Aldo"
adb shell input keyevent 111 # cerrar teclado
tap_text "Empezar" || true
shot 02-tutorial
tap_text "Siguiente ›" || true
shot 03-tutorial-regla1
tap_text "‹ Atrás" || true
tap_text "Ya sé jugar" || true
shot 04-inicio
for k in 1 2 3 4 5; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 250; sleep 0.5; done
shot 04b-inicio-abajo
tap_text "Ajustes" && shot 04c-ajustes && adb shell input keyevent 4 && sleep 1
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 250; sleep 0.5; done
tap_text "Jugar" || true
sleep 4
shot 05-juego
tap_text "✕ Marca X" || true
adb shell input tap $((W*20/100)) $((H*25/100))
adb shell input tap $((W*40/100)) $((H*25/100))
tap_text "✦ Estrella" || true
adb shell input tap $((W*70/100)) $((H*35/100))
adb shell input tap $((W*75/100)) $((H*40/100))
shot 06-juego-marcas
tap_text "Verificar" || true
shot 07-juego-verificar
# Niveles especiales (Cielos ancestrales), abiertos con el enlace de prueba.
for c in azteca egipcia arabe hindu polinesia nordica; do
  adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?especial=$c" >/dev/null
  sleep 3; shot "10-especial-$c"
  tap_text "Comenzar ✦" || true
  sleep 4
  adb shell input tap $((W*30/100)) $((H*28/100)); adb shell input tap $((W*62/100)) $((H*44/100))
  shot "11-tablero-$c"
done
# Rescate de la última estrella (enlace de prueba: 5×5 con una estrella por poner).
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?rescate=1" >/dev/null
sleep 3; shot 15-rescate-aviso
tap_text "✦ Muéstrame cómo" || tap_text "▶ Ver cómo (vídeo)" || true
sleep 3; shot 15-rescate-pista
tap_text "Siguiente paso" || true
shot 15-rescate-siguiente
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 2
for k in 1 2; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*30/100)) 250; sleep 0.5; done
shot 12-inicio-culturas
# Video de introducción desde "Cómo se juega"
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 250; sleep 0.4; done
tap_text "Cómo se juega" || true
sleep 2
tap_text "▶ Ver el video" || true
last=0
for s in 1.5 4.5 8.5 10.5 12.5 17.4 20.4 23.5 26.5; do
  sleep $(awk "BEGIN{print $s - $last}"); last=$s
  rawshot "13-video-${s}s"
done
# Opening de marca al abrir la app
adb shell am force-stop com.tuestudio.constelia
adb shell am start -n com.tuestudio.constelia/.MainActivity >/dev/null
sleep 1.4; rawshot 14-opening-a
sleep 0.5; rawshot 14-opening-b
sleep 0.5; rawshot 14-opening-c
exit 0
