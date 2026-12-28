#!/bin/bash
# v1.9.0: avisos temáticos en el emulador.
#  1) la portada ofrece los avisos y Android concede el permiso;
#  2) capturas de un aviso de mañana, de tarde y de noche;
#  3) alarmas de verdad: se adelanta el reloj hasta cada aviso, durante dos días, y se
#     comprueba que cada uno cae en su franja y a 4 horas o más del anterior.
# Falla la compilación si un aviso no suena o no respeta el horario.
mkdir -p capturas
PKG=com.quintanillasoftware.constelia
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null; }
link() { adb shell am start -W -a android.intent.action.VIEW -d "constelia://cielo?$1" >/dev/null; }
shot() { adb exec-out screencap -p > "capturas/$1.png"; }
tap() {
  for _ in 1 2 3 4 5 6; do
    b=$(dump | grep -o "<node[^>]*text=\"$1\"[^>]*>" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; fi
    sleep 1
  done
  echo "AVISOS: no encontré '$1'"; dump | grep -o 'text="[^"]\+"' | head -20; return 1
}

adb root >/dev/null; adb wait-for-device; sleep 3
# Pantalla de un teléfono común (la del emulador es diminuta).
adb shell wm size 1080x2340; adb shell wm density 420; sleep 2
# Sin animaciones: con el cielo moviéndose, uiautomator no logra leer la pantalla.
adb shell settings put global animator_duration_scale 0
adb logcat -c
link "progreso=1"; sleep 12; link "progreso=1"; sleep 5
shot 40-oferta-avisos
if tap "✦ Sí, avísame"; then sleep 3; shot 41-permiso; tap "Allow"; sleep 2; fi
if ! adb shell dumpsys package $PKG | grep -q "POST_NOTIFICATIONS: granted=true"; then
  echo "AVISOS: la ventana de la portada no consiguió el permiso"; exit 1
fi
link "pantalla=ajustes"; sleep 3
for _ in 1 2 3 4 5 6 7 8; do dump | grep -q "Uno por la mañana, uno por la tarde" && break; adb shell input swipe 500 1700 500 900 300; sleep 1; done
shot 42-ajustes-avisos

for s in 0 1 2; do
  link "aviso=$s"; sleep 2
  adb shell cmd statusbar expand-notifications; sleep 3
  shot "43-aviso-$s"
  adb shell cmd statusbar collapse; sleep 1
done

adb shell input keyevent 3; sleep 2
adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0
adb shell cmd alarm set-timezone America/El_Salvador; sleep 6
# Con la zona nueva la app vuelve a programar; si aún no lo hizo, se abre y se cierra.
adb shell am force-stop $PKG; link "pantalla=inicio"; sleep 5; adb shell input keyevent 3; sleep 2
prev=0
for k in 1 2 3 4 5 6; do
  next=$(adb logcat -d -s ConsteliaAvisos | grep -o 'proximo=[0-9]*' | tail -1 | cut -d= -f2)
  [ -n "$next" ] || { echo "AVISOS: no hay ninguno programado"; exit 1; }
  # Casi al final de los 10 minutos de margen de la alarma: si tocaba a las 20:50, todavía no son las 21:00.
  adb shell cmd alarm set-time $(( next + 585000 )) >/dev/null
  shown=""
  for _ in $(seq 1 30); do
    shown=$(adb logcat -d -s ConsteliaAvisos | grep -o 'mostrado=[0-9]* id=.*' | tail -1)
    at=$(echo "$shown" | grep -o 'mostrado=[0-9]*' | cut -d= -f2)
    [ -n "$at" ] && [ "$at" -ge "$next" ] && break
    shown=""; sleep 2
  done
  [ -n "$shown" ] || { echo "AVISOS: el n.º $k no sonó (tocaba $next)"; adb logcat -d -s ConsteliaAvisos | tail; adb shell dumpsys alarm | grep -A4 NoticeReceiver | head -30; exit 1; }
  adb shell dumpsys notification --noredact | grep -q "pkg=$PKG" || { echo "AVISOS: el n.º $k no quedó en la barra"; exit 1; }
  hm=$(TZ=America/El_Salvador date -d "@$(( at / 1000 ))" +%H%M); min=$(( 10#${hm:0:2} * 60 + 10#${hm:2:2} ))
  if ! { [ $min -ge 360 ] && [ $min -le 660 ]; } && ! { [ $min -ge 720 ] && [ $min -le 1260 ]; }; then echo "AVISOS: el n.º $k salió fuera de franja ($hm)"; exit 1; fi
  if [ $prev -gt 0 ] && [ $(( at - prev )) -lt 14400000 ]; then echo "AVISOS: menos de 4 horas entre el $((k-1)) y el $k"; exit 1; fi
  echo "AVISOS: n.º $k a las ${hm:0:2}:${hm:2:2}, $(( prev > 0 ? (at - prev) / 60000 : 0 )) min después del anterior, ${shown#* }"
  prev=$at
  sleep 3
done
adb shell cmd statusbar expand-notifications; sleep 3; shot 44-aviso-real
echo "AVISOS: bien, 6 avisos seguidos en su horario"
