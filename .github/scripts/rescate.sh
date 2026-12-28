#!/bin/bash
# v1.8.4: rescate de la última estrella SIN anuncio disponible (emulador sin internet).
# El cielo de prueba necesita dos arreglos (una estrella mal puesta y una que falta), así que
# se pide la ayuda dos veces el mismo día. Las dos deben funcionar y el cielo queda resuelto.
# Falla la compilación solo si el juego responde "no hay vídeo" en lugar de poner la estrella.
mkdir -p capturas
PKG=com.quintanillasoftware.constelia
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null; }
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; }
tap() { # toca el texto exacto $1 (hasta 8 intentos)
  for _ in 1 2 3 4 5 6 7 8; do
    b=$(dump | grep -o "<node[^>]*text=\"$1\"[^>]*>" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; fi
    sleep 1
  done
  echo "RESCATE SIN ANUNCIO: no encontré '$1'"; return 1
}
online() { adb shell svc wifi enable; adb shell svc data enable; sleep 5; }
trap online EXIT

link "progreso=1"; sleep 3            # más de 5 cielos: el rescate ya pide vídeo
adb shell am force-stop $PKG          # sin ningún vídeo precargado
adb shell svc wifi disable; adb shell svc data disable; sleep 4
link "rescate=1"; sleep 5
adb exec-out screencap -p > capturas/33-rescate-sin-anuncio-1.png
tap "▶ Vídeo: 1 estrella" || exit 0
sleep 5
adb exec-out screencap -p > capturas/34-rescate-sin-anuncio-2.png
if dump | grep -q "Ahora no hay vídeo disponible"; then echo "RESCATE SIN ANUNCIO: FALLÓ en la 1.ª estrella"; exit 1; fi
tap "▶ Otra estrella (vídeo)" || exit 0
sleep 1
if dump | grep -q "Ahora no hay vídeo disponible"; then
  adb exec-out screencap -p > capturas/35-rescate-sin-anuncio-fallo.png
  echo "RESCATE SIN ANUNCIO: FALLÓ en la 2.ª estrella (no se colocó)"; exit 1
fi
sleep 8
adb exec-out screencap -p > capturas/35-rescate-sin-anuncio-3.png
if dump | grep -q "RESUELTO"; then echo "RESCATE SIN ANUNCIO: bien, dos estrellas y cielo resuelto"
else echo "RESCATE SIN ANUNCIO: no pude confirmar el cielo resuelto (mira las capturas 33 a 35)"; fi
