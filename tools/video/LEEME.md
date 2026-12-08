# Video promocional

1. Grabar clips reales: el flujo `.github/workflows/video-promo.yml` instala el APK de prueba en un teléfono virtual y ejecuta `.github/scripts/video.sh` (toques reales con adb; el juego solo informa en el registro dónde está el tablero y la solución, únicamente en la versión de prueba). Los clips quedan en `video/`.
2. Montar: `python3 tools/video/compose.py video app/src/main/res/raw/promo_theme.ogg constelia-promo-vX.Y.Z.mp4 app/src/main/res/font`
   Los cortes y los textos están en `tools/video/timeline.json`.
