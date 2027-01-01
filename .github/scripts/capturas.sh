#!/bin/bash
# Recorre la app en el emulador y saca capturas de pantalla (para revisar el diseño).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
mkdir -p capturas
read W H < <(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr 'x' ' ')
shot() { sleep 2; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
tap_text() {
  for intento in 1 2 3 4 5; do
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
adb shell input text "Luna"
adb shell input keyevent 111 # cerrar teclado
tap_text "Empezar" || true
shot 02-tutorial
tap_text "Siguiente ›" || true
shot 03-tutorial-regla1
tap_text "‹ Atrás" || true
tap_text "Ya sé jugar" || true
shot 04-inicio
# v1.1.0: fotogramas y video corto del cielo vivo (toque, estela del dedo y salto entre pantallas).
for f in 1 2 3; do sleep 1.3; rawshot "04-cosmos-$f"; done
adb shell input tap $((W/2)) $((H*12/100)); sleep 0.25; rawshot 04-cosmos-toque
(adb shell screenrecord --time-limit 14 --bit-rate 6000000 /sdcard/cosmos.mp4 || true) &
REC=$!
sleep 2
adb shell input tap $((W*30/100)) $((H*12/100)); sleep 1
adb shell input tap $((W*70/100)) $((H*20/100)); sleep 1
adb shell input swipe $((W*15/100)) $((H*10/100)) $((W*85/100)) $((H*22/100)) 1200; sleep 1.5
# Solo se vuelve atrás si de verdad se abrió (si no, se saldría de la app).
tap_text "Mejores tiempos" && { sleep 2.5; adb shell input keyevent 4; }; sleep 4
wait $REC || true
sleep 1; adb pull /sdcard/cosmos.mp4 capturas/cosmos-video.mp4 || true
for k in 1 2 3 4 5; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 250; sleep 0.5; done
shot 04b-inicio-abajo
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 250; sleep 0.5; done
tap_text "⚙" && shot 04c-ajustes && adb shell input keyevent 4 && sleep 1
# v1.3.0: lo que salió de la portada (pantalla de culturas y ventanas cortas).
tap_text "Cielos ancestrales" && shot 04d-ancestrales && adb shell input keyevent 4 && sleep 1
tap_text "Cambiar ›" && shot 04e-cielo-libre && adb shell input keyevent 4 && sleep 1
tap_text "Reto a un amigo" && shot 04f-reto && adb shell input keyevent 4 && sleep 1
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 250; sleep 0.5; done
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=inicio" >/dev/null; sleep 2
tap_text "Jugar" || true
sleep 4
# v1.10: la primera vez explica las estrellas fugaces.
shot 05-aviso-fugaces
tap_text "¡A atraparlas!" || true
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
for c in maya azteca inca egipcia china arabe hindu polinesia nordica; do
  adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?especial=$c" >/dev/null
  sleep 3; shot "10-especial-$c"
  tap_text "Comenzar ✦" || true
  sleep 4
  adb shell input tap $((W*30/100)) $((H*28/100)); adb shell input tap $((W*62/100)) $((H*44/100))
  shot "11-tablero-$c"
done
# Acerca de (identidad del estudio)
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?acerca=1" >/dev/null
shot 20-acerca-de
adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 400; sleep 1
shot 20-acerca-de-2
adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 400; sleep 1
shot 20-acerca-de-3
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=creditos" >/dev/null; shot 21-creditos
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=privacidad" >/dev/null; shot 21-privacidad
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 1
# v1.6.0: redes del estudio («Síguenos entre las estrellas») al pie de la portada.
for k in 1 2 3 4 5; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*20/100)) 250; sleep 0.4; done
shot 22-redes-portada
tap_text "Instagram" && { sleep 0.2; rawshot 22-redes-destello; }
sleep 4; adb shell input keyevent 4; sleep 2
# v1.4.0: progreso de ejemplo (solo versión de prueba), logros, estadísticas, ajustes y juego en horizontal.
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?progreso=1" >/dev/null
sleep 3; shot 22-inicio-rango-evento
for k in 1 2; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*30/100)) 300; sleep 0.5; done
shot 22b-inicio-evento-accesos
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=logros" >/dev/null
shot 23-logros
for k in 1 2; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 400; sleep 0.6; done
shot 23b-logros-2
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=estadisticas" >/dev/null
shot 24-estadisticas
tap_text "Calendario" || true; shot 24b-estadisticas-calendario
tap_text "Tiempos" || true; shot 24c-estadisticas-tiempos
# v1.10: final del cielo en recuadros.
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?resuelto=1" >/dev/null
sleep 16; rawshot 36-final-1
for k in 2 3; do adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*35/100)) 500; sleep 1; rawshot 36-final-$k; done
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?pantalla=ajustes" >/dev/null
sleep 1
for k in 1 2 3; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 400; sleep 0.6; done
shot 25-ajustes-recordatorio
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 300; sleep 0.4; done
shot 25b-ajustes-borrar
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?demo=7,2026,MEDIO" >/dev/null
sleep 3
adb shell settings put system accelerometer_rotation 0 || true
adb shell settings put system user_rotation 1 || true
sleep 3; shot 26-juego-horizontal
adb shell settings put system user_rotation 0 || true
sleep 2
adb shell input keyevent 4; sleep 1
# v1.5.0: selector de idioma y el juego en inglés y portugués.
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; sleep 2; }
link pantalla=ajustes
shot 27-ajustes-idioma
for L in en pt fr; do
  link idioma=$L; sleep 2
  link pantalla=inicio
  shot 28-$L-inicio
  for k in 1 2; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*30/100)) 300; sleep 0.5; done
  shot 28-$L-inicio-2
  link pantalla=logros
  shot 28-$L-logros
  link pantalla=estadisticas
  shot 28-$L-estadisticas
  link pantalla=ajustes
  shot 28-$L-ajustes
  link acerca=1; shot 28-$L-acerca
  link resuelto=1; sleep 14; rawshot 28-$L-final
  link demo=7,2026,MEDIO; sleep 2
  shot 28-$L-juego
  adb shell input keyevent 4; sleep 1
done
link idioma=es; sleep 2
link pantalla=inicio
# Recompensas por vídeo (v0.8.0): racha en riesgo, culturas, estilo, archivo y ficha.
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?recompensas=1" >/dev/null
sleep 2
for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 200; sleep 0.3; done
adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*45/100)) 300
shot 16-racha-en-riesgo
tap_text "✦ Salvar mi racha" || tap_text "▶ Salvar mi racha (vídeo)" || true
shot 16-racha-salvada
adb shell input keyevent 4; sleep 1
for k in 1 2; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*35/100)) 400; sleep 0.5; done
sleep 2
tap_text "Cielos ancestrales" || true
sleep 2
tap_text "▶ Elegir" || true
shot 17-cultura-elegir
tap_text "✦ Usar su estilo por 24 h" || tap_text "▶ Usar su estilo por 24 h" || true
shot 17-estilo-activado
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 1
for k in 1 2 3 4 5 6 7 8; do adb shell input swipe $((W/2)) $((H*25/100)) $((W/2)) $((H*80/100)) 200; sleep 0.3; done
tap_text "Nuevo cielo" || true
sleep 3; shot 17-tablero-con-estilo
adb shell input keyevent 4; sleep 2
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?ficha=Ori" >/dev/null
shot 18-ficha-orion
adb shell input keyevent 4; sleep 1
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?ficha=pol-matariki" >/dev/null
shot 18-ficha-matariki
adb shell input keyevent 4; sleep 1
for k in 1 2 3 4 5 6 7 8; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*25/100)) 200; sleep 0.3; done
tap_text "Archivo" || true
sleep 1
for k in 1 2 3 4 5 6 7 8 9 10; do adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*20/100)) 150; sleep 0.2; done
shot 19-archivo-revivir
tap_text "✦ +30 días de cielos" || tap_text "▶ +30 días de cielos (vídeo)" || true
shot 19-archivo-ampliado
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 1
# Rescate de la última estrella (enlace de prueba: 5×5 con una estrella por poner).
adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?rescate=1" >/dev/null
sleep 3; shot 15-rescate-aviso
tap_text "✦ Termínalo por mí" || tap_text "▶ Ver vídeo y terminar" || true
sleep 1; rawshot 15-rescate-moviendo
sleep 3; rawshot 15-rescate-moviendo-2
sleep 6; shot 15-rescate-resuelto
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
adb shell am force-stop com.quintanillasoftware.constelia
adb shell am start -n com.quintanillasoftware.constelia/com.tuestudio.constelia.MainActivity >/dev/null
sleep 1.4; rawshot 14-opening-a
sleep 0.5; rawshot 14-opening-b
sleep 0.5; rawshot 14-opening-c
exit 0
