# Constelia: Puzle de Estrellas · v1.0.0

**Novedades de la v1.10.2 (el tamaño y la dificultad los decide el jugador):**
- Lo elegido en Cielo libre se guarda (`core/FreeChoice.kt`) y solo cambia cuando el jugador lo cambia.
- Volver a jugar un Cielo ancestral usa esa elección. Antes era siempre 7×7 Medio.
- La elección ya no se pierde al salir de la portada sin jugar.
- En pantallas pequeñas, los avisos del tablero ya no empujan «Verificar» fuera de la vista.
- Tras dos cielos rápidos, subir de dificultad es una propuesta aparte. El botón principal es siempre «Siguiente cielo» y no la cambia.

**Novedades de la v1.10.1 (observaciones de los testers):**
- **Misiones de la noche corregidas.** Solo contaban los cielos resueltos después de crearse la lista del día: si el Cielo del día o uno rápido ya estaban hechos (por ejemplo, antes de actualizar), su misión se quedaba en 0. Ahora el avance sale de los cielos guardados de hoy (`Missions.sync`) y nunca resta.
- **Cifras siempre al día.** Leer `vm.data` desde una pantalla la suscribe a los cambios, así que ninguna tarjeta queda con datos viejos. Si pasa la medianoche con el juego abierto, cambian solos el Cielo del día, las misiones y el calendario.
- **Un solo formato** (`ui/Panels.kt`, `ui/Lists.kt`): Archivo, Mejores tiempos, Logros, Ajustes, Cielos ancestrales, Cómo se juega, la constelación de un tiempo y las fichas usan los mismos recuadros, márgenes y columnas que Estadísticas.
- Archivo: resueltos y por resolver, por meses y con filtro. Mejores tiempos: un resumen y los 10 primeros. Logros: tres pestañas (Logros, Rango y Eventos).

**Novedades de la v1.10.0 (pistas con Lucero, estrellas fugaces, misiones, constelaciones vivas y tres culturas):**
- **Verificar se activa con estrellas fugaces.** Empieza dormido. Cada 5 estrellas fugaces atrapadas dan un uso (`core/SkyEvents.kt`, `VerifyPower`). Lo atrapado y los usos (máximo 5) se guardan entre cielos. El segundo toque, que señala la casilla, va incluido en el mismo uso. El botón muestra el avance en un anillo de cinco tramos.
- **Pasan solas:** la primera a los 5–8 s de juego y luego una cada 10–16 s, además de las que salen al cerrar una zona (hasta 2 por cielo). No pasan encima de una pista, del rescate ni de una ventana. Con TalkBack se atrapan solas.
- **Las estrellas fugaces ya no dan pistas.** Las pistas guardadas ☄ salen de los cofres y de los cielos Difícil y Experto sin pistas. Las que ya se tenían se conservan.
- **Explicación:** página nueva con animación en *Cómo se juega* y en la introducción, y un aviso único para quien ya jugaba o se saltó las reglas.
- **Pantallas ordenadas** (`ui/Panels.kt`): Estadísticas en tres pestañas; el final del cielo en *Tu resultado*, *Tus recompensas* y *La constelación*; Acerca de con cuatro accesos, y Créditos en su propia pantalla. Mismos márgenes y textos largos justificados.
- **Página web** de Quintanilla Software como estrella central de la constelación de redes, en la portada y en Acerca de.
- Prueba en emulador: `.github/scripts/fugaces.sh` atrapa 5 estrellas con toques reales y usa Verificar.
- **Pistas nuevas con Lucero** (`core/Hints.kt`, `ui/HintGuide.kt`). Una estrella con cara enseña cada pista en dos o tres escenas cortas sobre el tablero: dónde mirar, por qué y qué tocar. El jugador hace el movimiento. «↺» repite y «Hazlo tú» lo hace por él. Frases cortas, sin tecnicismos, y un truco al final. La prueba `HintStoryTest` resuelve cielos completos solo con pistas.
- **Racha con cualquier cielo**, no solo con el del día (`Rewards.nextStreak`).
- **Misiones de la noche** (`core/Missions.kt`, `ui/MissionsUi.kt`): tres metas que cambian a medianoche. El premio es 1 pista ☄, 1 Verificar y 2 estrellas del mapa; con un vídeo opcional se duplica.
- **Constelaciones vivas** (`ui/Creatures.kt`, `ui/Awakening.kt`): al completar una constelación en el mapa, despierta convertida en criatura de luz. Luego pasea por el cielo de la portada. Con movimiento reducido se quedan quietas.
- **Cielos maya, inca y chino**: 12 constelaciones con estrellas reales, sus historias, tablero y emblema propios. Ya son 9 culturas. Las fuentes están anotadas en `tools/gen.py`.
- Capturas a tamaño de teléfono: `.github/scripts/novedades.sh` (carpeta `capturas/novedades` de la rama `apk-pruebas`).

**Novedades de la v1.9.2 (solo la empresa):**
- Acerca de y la política de privacidad (4 idiomas) nombran únicamente a Quintanilla Software, sin personas.
- El enlace para compartir un cielo usa ahora `quintanillasoftware.github.io/constelia-cielo/`. La página vive en el repositorio del sitio.

**Novedades de la v1.9.1 (avisos de Play Console):**
- **androidx.fragment 1.9.2.** Los SDK de Google traían la 1.1.0, que Play Console marca como obsoleta. Se sube con una restricción en `app/build.gradle.kts`.
- **Google Play Juegos encendido:** inicio de sesión automático con el ID del proyecto en `games-ids.xml`. Las clasificaciones y el guardado en la nube siguen ocultos hasta crear los 7 marcadores en Play Console. Con el APK de prueba no conecta, porque su firma no está registrada.
- Política de privacidad actualizada en los 4 idiomas.
- **Aviso del último minuto.** Un aviso que tocaba al final de su franja (como las 8:50 p. m.) podía no sonar, porque Android entrega la alarma justo cuando la franja acaba. Ahora el margen termina 5 minutos antes (`TAIL_MIN`).

**Novedades de la v1.9.0 (avisos temáticos):**
- **Hasta 3 avisos al día, a horas sorpresa:** uno entre las 6 y las 11, otro entre las 12 y las 18 y otro entre las 18 y las 21, en la hora local de cada teléfono y siempre con 4 horas o más entre uno y otro (`notify/Notices.kt`, `NoticeClock`). Cada teléfono sortea sus propias horas.
- **Qué dicen:** efemérides de la fecha, día de la semana, Luna real, eventos de `AstroEvents` y su víspera, ciudades donde en ese momento ya es de noche (se calcula la altura del Sol), constelaciones de la temporada, mitos, estrellas con nombre, adivinanzas, trucos y el progreso del jugador. En español, inglés, portugués y francés (`notify/NoticeTexts.kt` y `notify/NoticePlaces.kt`). Un texto no se repite mientras queden otros sin usar: la prueba simula un año completo sin repeticiones.
- **Icono grande dibujado al momento:** la constelación de la que habla el aviso, o la Luna con su fase real.
- **Encendidos por defecto.** En Android 13 o más hace falta el permiso: se ofrece una sola vez en la portada, tras el 2.º cielo. Quien antes dijo que no quería avisos no los recibe sin volver a aceptar. Se apagan en Ajustes.
- Reemplazan al recordatorio diario y a los avisos de eventos (que siguen disponibles si se apagan los temáticos), para no pasar de 3 al día.
- Sin servidor: alarmas inexactas del teléfono. No suenan con el juego en pantalla. Algunos teléfonos con ahorro de batería agresivo pueden retrasarlos o saltarlos; si uno ya no cabe en su franja, se omite.
- Prueba en emulador (flujo **Probar avisos**): `.github/scripts/avisos.sh` adelanta el reloj dos días y comprueba horas y separación.

**Novedades de la v1.8.4 (recompensas aunque no haya anuncio):**

- **Rescate de la última estrella.** Si AdMob no tiene vídeo o el vídeo no se puede mostrar, el juego arregla la estrella igual y gratis, todas las veces que haga falta. Antes solo lo hacía una vez al día; desde la segunda, el aviso se cerraba y la estrella no se colocaba. Si el jugador cierra antes del final un vídeo que sí se mostró, todo sigue como antes.
- **Las demás recompensas por vídeo, igual.** Pistas, cofres, cielo despejado, racha, archivo, fichas y cielos ancestrales: sin anuncio se dan gratis, ya sin el tope de una vez al día por tipo.
- **Prueba en el emulador** (`.github/scripts/rescate.sh`): sin internet, pide dos estrellas seguidas y comprueba que el cielo se completa.

**Novedades de la v1.8.3 (francés):**

- **Nuevo idioma: Français.** Se elige en Ajustes › IDIOMA, o sale solo si el teléfono está en francés. Todo el juego está traducido a mano (`core/I18nFr.kt`, 1.244 textos: menús, pistas, constelaciones y sus historias, culturas, logros, eventos, avisos y política de privacidad), con el widget en francés (`values-fr`) y la opción en Ajustes de Android 13+.

**Novedades de la v1.8.2 (toques fiables y avisos del cielo):**

- **Toques en Redes y bordes de la pantalla.** El "rebote" de Android al llegar al final de una lista (overscroll) deformaba la pantalla y dejaba los toques fuera de lugar hasta volver a desplazar. Se desactiva en toda la app (`LocalOverscrollFactory provides null`) y los enlaces de Redes usan un toque propio (`Modifier.reliableTap`) que no se pierde aunque haya animaciones o desplazamientos.
- **Avisos (Progreso › AVISOS).** Cielo diario a la hora elegida (mañana, tarde o noche: 7, 8, 12, 18, 19, 20, 21 o 22 h) y avisos de eventos especiales (lluvias de estrellas, eclipses, solsticios): la víspera y el mismo día, según el calendario ya programado (`core/AstroEvents.kt`, `notify/Reminders.kt`: `EventAlerts`). Tras 2 cielos resueltos se pregunta una sola vez, con una ventana temática, si quiere recibirlos.

**Novedades de la v1.8.1 (botones que responden al primer toque):**

- **Arreglado: los botones a veces no respondían hasta desplazar la pantalla.** Las animaciones de entrada (la pantalla que llega desde la profundidad y las tarjetas que suben en cascada) y el "hundirse" al tocar movían el contenido con capas gráficas (`graphicsLayer`), que también cambian dónde Android busca el toque. Si esa transformación no se actualizaba, el toque caía fuera del botón hasta que un desplazamiento volvía a acomodar todo. Ahora esos movimientos se hacen solo al dibujar (`drawWithContent` con `translate`/`scale`): se ven igual, el cielo vivo y las animaciones siguen, y la zona táctil de cada botón está siempre en su lugar real (`ui/Cosmos.kt`: `cosmicEnter`, `cosmicCard`, `cosmicButton`; `ui/Screens.kt`: entrada de pantallas).

**Novedades de la v1.8.0 (recompensas por nivel, cielo despejado de 15 min y una estrella por vídeo):**

- **Recompensas por dificultad y tamaño** (`core/SkyRewards.kt`). Cada cielo resuelto enciende en el Mapa estelar (y sube el rango): Fácil ✦1, Medio ✦2, Difícil ✦3, Experto ✦4, y +1 en cuadrículas de 8×8 o más. Difícil y Experto resueltos sin pistas dan además **☄ 1 pista guardada** (máximo 3). Se ve antes de jugar (tarjeta y selector de Cielo libre, con la tabla completa) y en la revelación ("Ganaste ✦3 estrellas en tu mapa").

  | Tamaño | Fácil | Medio | Difícil | Experto |
  |---|---|---|---|---|
  | 5×5 a 7×7 | ✦1 | ✦2 | ✦3 ☄ | ✦4 ☄ |
  | 8×8 a 10×10 | ✦2 | ✦3 | ✦4 ☄ | ✦5 ☄ |
- **Niveles del Cielo libre que se desbloquean.** Antes estaban abiertos todos los tamaños y dificultades desde el inicio. Ahora empiezan abiertos 5×5, 6×6 y Fácil; ganar un cielo de un tamaño abre el siguiente, y ganar una dificultad abre la siguiente (los bloqueados muestran 🔒 y qué hay que ganar). Quien ya jugaba conserva lo que ya ganó (se calcula de sus récords) y su mapa (1 estrella por cielo ya resuelto).
- **Cielo despejado de 15 minutos como máximo.** El vídeo da 15 min (antes 1 h) y el cielo del día sin pistas 15 min (antes 30), y nunca se acumulan más de 15 min por delante. Un tiempo guardado de versiones anteriores se recorta al abrir.
- **Una estrella por vídeo, como las pistas de Añil.** El rescate ya no resuelve el cielo entero: cada vídeo arregla una estrella (si hay una mal puesta la quita y enciende la buena de su fila; si no, enciende una que falta). Si aún no sale, el aviso ofrece **▶ Otra estrella (vídeo)** o **Sigo yo**, hasta completar el cielo. En los primeros 5 cielos sigue siendo gratis.
- **Cofres estelares** (`core/Chests.kt`). Cada 3 cielos resueltos se gana un cofre; su tipo lo da la dificultad más alta de esos 3 cielos y su contenido se ve antes de abrirlo (sin azar). Se abren desde la portada (🧰 Cofres estelares) con un vídeo opcional, gratis en los primeros 5 cielos. Se guardan hasta 3, nunca caducan, y si el vídeo falla va por nuestra cuenta (una vez al día).

  | Cofre | Se gana con | Trae |
  |---|---|---|
  | 🧰 Polvo de estrellas | Fácil | ☄1 pista |
  | 🌙 Luna | Medio | ☄1 pista · ✦2 estrellas |
  | ☀ Sol | Difícil | ☄2 pistas · ✦3 estrellas |
  | ☄ Cometa | Experto | ☄2 pistas · ✦5 estrellas · 15 min sin anuncios |
- **Pistas que se ven y se entienden.** Lo que señala la pista ya no es un dorado tenue: las casillas parpadean alternando claro y oscuro con un borde grueso amarillo/negro, y la casilla exacta tiene un anillo que crece y se encoge (1,4 veces por segundo, seguro para fotosensibles; con movimiento reducido el anillo no cambia de tamaño). Los textos dejan los nombres de técnicas: nivel 1 "👀 Mira lo que parpadea: la fila 3 y la columna 5", nivel 2 "¿Por qué?" explicado fácil, nivel 3 "⭐ Pon una estrella en la casilla que late (fila 3, columna 5)" o "✖ Márcala con X". Además, las zonas ahora se nombran por el color con que se ven (antes "la zona dorada" podía estar pintada de azul).
- **Ventanas temáticas** (`ui/CosmicDialog.kt`). "¿Otra pista?", los Cofres estelares, el Cielo despejado y los avisos de recompensa dejan el cuadro gris del sistema: son un pedazo de cielo con estrellas que titilan y una fugaz, borde dorado, título en Cinzel con brillo, textos en Lexend, botones dorados y un dibujo animado arriba (telescopio que apunta a una constelación, cofre que deja escapar luz, sol que aparta las nubes, estrella en órbita). Al tocar el dibujo estalla en chispas. Con movimiento reducido queda quieto.
- **La dificultad sube sola.** Dos cielos libres seguidos de la misma dificultad, sin pistas y por debajo del tiempo de referencia (2,4 s por casilla, +60 % por nivel: 6×6 Fácil = 1:26, 7×7 Medio = 3:08) hacen que el botón diga **Subir a Medio ⚡**; también aparece **Quedarme en Fácil**. Las pistas guardadas ☄ ahora llegan hasta 5.

**Novedades de la v1.7.0 (AdMob listo para Play y Firebase):**

- **IDs de AdMob en un solo lugar.** Los APK de prueba usan siempre los IDs de prueba de Google (nunca se tocan los anuncios reales). El AAB de Play toma los reales de `gradle.properties`: `admob.appId`, `admob.interstitial`, `admob.rewarded` y `admob.banner`. Si aún no están, sigue con los de prueba.
- **Firebase Analytics y Crashlytics.** Eventos anónimos: `level_start` y `level_end` (modo, tamaño, dificultad, segundos, pistas), `pista` (gratis o estrella fugaz), `video_recompensa` (pista, rescate, cielo despejado o recompensa; completo, cerrado o sin video) y `anuncio_entre_cielos` (tras el cielo o antes; visto o no), más el idioma. Crashlytics manda los cierres inesperados con el tipo de cielo.
- **Se enciende solo con `app/google-services.json`** (se baja de la consola de Firebase). Sin ese archivo el juego compila y funciona igual, sin mandar nada.
- **Política de privacidad y Acerca de al día** en los 3 idiomas y en `web/privacidad.html`.
- Las ramas de trabajo compilan su APK en la rama `apk-pruebas`; `apk` queda solo para main.

**Novedades de la v1.0.0 (un cielo que se mueve contigo):**
- **El cielo gira con la hora real.** El fondo es una bóveda que gira alrededor del polo celeste 15° por hora, como el cielo de verdad, según el reloj del teléfono (sin ubicación ni permisos). De día se aclara y las estrellas casi desaparecen; al amanecer el horizonte se tiñe de dorado y al atardecer de rosa; de noche las estrellas brillan más y sale la **Luna en su fase real**. La portada dice en qué momento está el cielo ("🌙 Noche · luna creciente…"). Se puede apagar en *Ajustes → Cielo según la hora real* (`core/SkyClock.kt`, `ui/Space.kt`).
- **Tu mapa estelar.** Cada cielo resuelto enciende una estrella real del firmamento. Las 88 constelaciones oficiales están en su lugar verdadero (767 estrellas). El viaje empieza en la Cruz del Sur (se completa en 4 cielos), sigue con Casiopea, la Lira y Orión, y luego salta siempre a la vecina más cercana. En cada figura se enciende primero la estrella más brillante y luego las unidas por una línea, así la figura se dibuja sola. El mapa se arrastra, se pellizca para acercar y se toca una figura para ver cuánto le falta. Al abrir, las estrellas nuevas se encienden una por una con su campanita. En la portada hay una tarjeta con la constelación en curso, y la revelación dice qué estrella encendiste ("Encendiste Rigel, en Orión"). Quien ya jugaba encuentra su mapa avanzado: cuenta los cielos ya resueltos (`ui/StarMap.kt`, `ui/StarMapScreen.kt`, datos en `ui/SkyMapData.kt` generados por `tools/gen_map.py`).
- **El tablero reacciona.** Estrella bien puesta: sale un anillo de luz y las 8 casillas vecinas titilan en ronda. Estrella que rompe una regla: una nube pasa sobre las estrellas que chocan. **Zona cerrada** (su estrella sin conflicto y todas las demás casillas con X): cruza una **estrella fugaz**; si la tocas antes de que se vaya, ganas una **pista guardada** (máximo 3, se usan antes de pedir vídeo; el botón muestra "Pista ☄2"). Máximo 2 estrellas fugaces por cielo, y no se compara con la solución, así que no delata nada (`ui/BoardFx.kt`, `core/SkyEvents.kt`).
- Los efectos solo se animan mientras hay alguno en pantalla, para no gastar batería.
- Pruebas nuevas en `SkyTest.kt`: hora local, giro de 15° por hora, fase real de la Luna, zonas cerradas y el mapa completo.

**Novedades de la v0.9.1 (primera subida a Google Play):**
- **Acerca de:** muestra *Soporte* (`quintanillasoftware@gmail.com`, abre el correo con el asunto "Constelia 0.9.1") y *Sitio web* (`quintanillasoftware.github.io`), los dos tocables.
- Nuevo botón **Ver la política en la web ›**, y en la pantalla de privacidad la dirección web ahora es un enlace que se abre.
- Une el trabajo del video promocional (v0.9.0): grabación de partidas reales en el emulador y montaje 16:9 de 30 s. Esas herramientas solo funcionan en la versión de prueba.
- **Identificador definitivo en Google Play:** `com.quintanillasoftware.constelia` (en `app/build.gradle.kts`, `applicationId`). Una vez subido ya no se puede cambiar. El paquete interno del código sigue siendo `com.tuestudio.constelia`; no lo ve nadie y no hace falta tocarlo.
- Por el cambio de identificador, el teléfono la trata como **otra app**: quien tenga una versión de prueba anterior (0.9.0 o menos) verá dos Constelias. Hay que desinstalar la vieja una vez; el progreso de la vieja no pasa a la nueva.
- La página de enlaces compartidos (`web/index.html`) abre el nuevo identificador.
- Arreglada la prueba en emulador del flujo **Compilar AAB**: cada línea del script corre en su propia consola (la variable con el paquete llegaba vacía) y el registro de cierres ahora solo cuenta los de Constelia, no los del sistema del emulador.
- **Anuncios:** siguen los IDs de prueba de Google. Para la prueba cerrada está bien (y es lo seguro). Antes de producción hay que crear la app y sus bloques en AdMob y poner los IDs reales (sección 7).

**Novedades de la v0.9.0 (lista para Google Play):**
- **Datos reales del estudio:** correo `quintanillasoftware@gmail.com`, web `https://quintanillasoftware.github.io` y política de privacidad en `https://quintanillasoftware.github.io/constelia/privacidad.html` (en `ui/About.kt`, objeto `Studio`, y en `tools/privacy.py`). El botón "Reportar cielo o anuncio" ya usa el correo real.
- **Paquete para Google Play (AAB):** nuevo flujo de GitHub **Compilar AAB** (pestaña Actions → *Compilar AAB* → *Run workflow*). Firma con la llave de subida, compila también el APK de publicación, lo abre en un emulador para comprobar que la versión reducida por R8 no se cierra y deja `constelia-v0.9.0.aab` en la rama `aab`.
- La llave de subida **no** está en el repositorio: el flujo la toma de 4 secretos de GitHub (ver *Publicar en Google Play*, abajo).
- El `versionCode` de cada AAB es el número de ese flujo + 1000, así siempre sube.

## Publicar en Google Play

1. En GitHub: *Settings → Secrets and variables → Actions → New repository secret*, crea estos 4 secretos: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD`, `UPLOAD_KEY_ALIAS` y `UPLOAD_KEY_PASSWORD`.
2. *Actions → Compilar AAB → Run workflow*.
3. Descarga `constelia-vX.Y.Z.aab` de la rama `aab` y súbelo en Play Console → *Prueba cerrada*. Acepta **Play App Signing** (Google guarda la llave final; si pierdes la de subida, se puede restablecer).
4. Guarda la llave de subida y sus claves en un lugar seguro fuera de GitHub.


**Novedades de la v0.8.1 (Acerca de e identidad del estudio):**
- **Pantalla "Acerca de"**, desde la portada (*Versión 0.8.1 · Acerca de ›*, al final) y desde **Ajustes → Acerca de Constelia**. Muestra:
  - El juego: estrella de Constelia, nombre, "Puzle de estrellas", **versión y número de compilación**, y una línea de qué es.
  - **Un juego de Quintanilla Software (QS)** en una tarjeta con la identidad del Manual de marca v1.1: fondo Grafito Núcleo (#101827), borde Azul Pulso (#3458F5), acento Lima Vector (#D1F53A), texto Blanco Niebla (#F4F7FC) y tipografía **Inter** (SIL OFL). Lema "Ideas que cobran vida.", giro del estudio, El Salvador y el fundador.
  - **Tu privacidad** (sin cuentas ni servidores; anuncios de Google AdMob con consentimiento).
  - **Créditos y licencias** (música y arte propios, d3-celestial, Cinzel/Lexend/Inter, AdMob/UMP) y © 2026 Quintanilla Software.
- **Logotipo QS:** se usa la versión para fondo oscuro (Q lima, S y nombre en blanco), sin deformarlo y a más de 220 dp de ancho, como pide el manual. El logo está en `res/drawable-nodpi/qs_logo.png`; si faltara, la tarjeta muestra la firma en texto con Inter. El manual de marca **no** forma parte del proyecto.
- **Política de privacidad** (nueva), pensada para cumplir la política de *Datos del usuario* de Google Play: quién es el desarrollador y cómo contactarlo, qué datos se guardan (solo en el teléfono), qué recoge Google AdMob y para qué, consentimiento (UMP), lo que el jugador decide compartir, seguridad, cuánto se guardan y cómo borrarlos, menores y cambios. Está **dentro del juego** (Acerca de → *Leer la política de privacidad completa*, y Ajustes → *Política de privacidad*) y como **página pública** lista para subir: `web/privacidad.html`. Ambas salen de una sola fuente: `tools/privacy.py`.
- Los datos del estudio viven en un solo lugar (`ui/About.kt`, objeto `Studio`). **Supuestos hasta la versión final:** correo `soporte@quintanillasoftware.com`, web `https://quintanillasoftware.com` y URL de la política `https://quintanillasoftware.com/constelia/privacidad`. Cámbialos en `Studio` y en `tools/privacy.py` (y vuelve a ejecutarlo). El botón "Reportar cielo o anuncio" usa ese correo.
- Pie de la portada: "Un juego de Quintanilla Software".

**Novedades de la v0.8.0 (4 recompensas nuevas por vídeo opcional):**
Ninguna quita nada a quien no ve vídeos: todas suman algo extra. En los primeros 5 cielos son gratis, y si el vídeo falla, la recompensa va por nuestra cuenta (siempre, desde la v1.8.4).
1. **Salvar la racha.** Si ayer no jugaste el Cielo del día, en la tarjeta del Cielo del día aparece *"Ayer no jugaste: tu racha de N días se va a perder"* con **▶ Salvar mi racha**. Funciona si solo te perdiste un día, y una vez por semana. Después resuelve el cielo de hoy y la racha sigue creciendo. (La racha que se muestra ahora es la real: si ya se rompió, marca 0.)
2. **Revivir más cielos pasados.** El Archivo sigue teniendo gratis los últimos 30 días. Al final aparece **Revive más cielos: ▶ +30 días**, que desbloquea 30 días más hacia atrás, para siempre, hasta un año.
3. **Estilo de una cultura por 24 horas.** En Cielos ancestrales, al tocar una cultura desbloqueada se elige entre **Jugar un nivel especial** o **Usar su estilo por 24 h**: tus cielos libres, del día y retos usan su marco, sus colores de borde y la forma de sus estrellas (también en la revelación). La tarjeta muestra cuántas horas quedan y se puede quitar.
4. **Ficha completa de la constelación.** Al resolver un cielo (y en Mejores tiempos) aparece **▶ Ficha completa**. Se desbloquea una vez y queda para siempre. Incluye:
   - **Historia y mito** (88 constelaciones oficiales y 19 de las culturas, textos propios en español, `tools/myths_es.py`).
   - **Estrellas principales**: las 3 más brillantes de la figura, con su nombre y magnitud (datos de d3-celestial).
   - **Cuándo y dónde verla**: el mes en que está más alta hacia las 9 de la noche y desde qué hemisferio se ve mejor.
   - La ficha la genera `tools/gen.py` en `ui/SkyFactsData.kt`.

**Novedades de la v0.7.2 (rescate de la última estrella):**
- **Rescate de la última estrella.** Si solo te falta una estrella y llevas un buen rato sin avanzar, aparece un aviso discreto dentro del panel (no es una ventana que tape el juego): *"¿Se te resiste la última estrella?"*. Con **▶ Ver cómo (vídeo)** ves un vídeo opcional y te mostramos paso a paso cómo resolverla; con **No, gracias** desaparece.
  - **Cuánto es "un buen rato"** (tiempo de juego desde que te quedaste con una sola estrella por poner; crece con el tamaño y la dificultad): base de 40 s en 5×5 y 10 s más por cada fila extra, multiplicada por 1 (Fácil), 1,5 (Medio), 2 (Difícil) o 2,5 (Experto).

    | Tablero | Fácil | Medio | Difícil | Experto |
    |---|---|---|---|---|
    | 5×5 | 0:40 | 1:00 | 1:20 | 1:40 |
    | 6×6 | 0:50 | 1:15 | 1:40 | 2:05 |
    | 7×7 | 1:00 | 1:30 | 2:00 | 2:30 |
    | 8×8 | 1:10 | 1:45 | 2:20 | 2:55 |
    | 10×10 | 1:30 | 2:15 | 3:00 | 3:45 |
  - Qué recibes: se resalta la fila y la columna que faltan, se marca la celda exacta y se explica por qué la última estrella va ahí. Si alguna estrella está mal puesta, primero te dice cuál (casi siempre es la razón de que la última "no quepa"). Después queda activo el **modo rescate**: el botón **Pista** da pistas completas gratis hasta terminar ese cielo.
  - Respeta el contrato de anuncios: se ofrece **una sola vez por cielo**, nunca interrumpe, es voluntario, en los primeros 5 cielos es **gratis** (sin vídeo) y si el vídeo falla la ayuda va por nuestra cuenta (siempre, desde la v1.8.4). Cuenta como pista en tu resultado.

**Novedades de la v0.7.1 (banda sonora épica y video más ágil):**
- **Banda sonora épica propia** para el video (~30 s): tambores de guerra tipo taiko, metales graves, cuerdas en ostinato, coro "ah/oh", olas del mar al inicio, campanas de estrellas y un gran crescendo que termina en un acorde triunfal (de Re menor a Re mayor). Tema: los navegantes y guerreros que se guiaban por las estrellas en el mar.
  - Es síntesis propia hecha con código (`tools/soundtrack.py`), sin muestras de terceros: **libre de derechos, no requiere créditos**. Archivos: `res/raw/promo_theme.ogg` (430 KB) y `res/raw/opening_sting.ogg` (50 KB).
  - La música va sincronizada con las escenas (120 pulsos por minuto): cada estrella del tablero cae en un tiempo musical, el golpe de platillo llega cuando se forma la constelación, cada cultura entra con un tambor, y el redoble del reloj desemboca en el final triunfal.
- **Opening con sintonía épica:** las campanitas se cambiaron por viento que sube, campanas, y en el destello un golpe de tambor con metales y coro. Las estrellas ahora giran en espiral al juntarse y el destello lanza rayos.
- **Video más ágil (de ~44 s a ~30 s) y en movimiento continuo:**
  - Fondo de estrellas que viaja todo el tiempo y se convierte en "salto a la velocidad de la luz" durante el crescendo.
  - Transiciones cruzadas con acercamiento entre escenas (sin cortes ni pausas) y un zoom lento dentro de cada escena.
  - Nueva escena del cielo: Orión se traza sobre un barco que navega entre olas.
  - El tablero cae en cascada, las estrellas aparecen al ritmo y vuelan en curva hasta la constelación, que gira despacio con una onda de luz.
  - Las 6 culturas pasan a un ritmo de 1 segundo cada una; el reloj late y se acelera; el final es un estallido de luz con anillo de estrellas.
  - Los textos entran deslizándose. Si la app pasa a segundo plano, el video y la música se pausan juntos.
  - La música respeta el ajuste de **Sonido** (si está apagado, el video es silencioso).

**Novedades de la v0.7.0 (opening de marca y video de introducción):**
- **Opening de marca (2,6 s) cada vez que se abre la app:** estrellas dispersas se juntan en el centro y forman la estrella de Constelia, hay un destello y el nombre CONSTELIA se enciende letra por letra, con un arpegio de campanas que sube. Se salta con un toque. No aparece al girar la pantalla.
- **Video de introducción (~44 s), animado dentro de la app** (no es un archivo de video: pesa casi nada y se ve nítido en cualquier pantalla). Escenas:
  1. Logo y nombre.
  2. "Cada cielo esconde una constelación": Orión se dibuja con sus estrellas reales.
  3. Un tablero 5×5 se resuelve estrella por estrella (con la regla resaltada), las estrellas palpitan, vuelan y forman una constelación con su nombre, significado y dato curioso.
  4. "Cielos ancestrales": desfilan los emblemas de las 6 culturas con una de sus constelaciones y sus estrellas propias.
  5. "Tu reto: el menor tiempo posible", con un reloj.
  6. "¿Listo para encender el cielo?" → botón **Ver cómo se juega** → reglas → cielo guiado → juego.
  - Tiene barra de progreso, botón **Saltar** y música de fondo con campanas sincronizadas.
  - Sale solo **la primera vez** (también una vez a quien actualiza desde una versión anterior). Después se ve en **Cómo se juega → ▶ Ver el video**.

**Novedades de la v0.6.1:**
- Portada: los accesos ya no se repiten. Arriba quedan **Cómo se juega** y **Mejores tiempos**; al final quedan **Archivo** y **Ajustes**.

**Novedades de la v0.6.0 (88 constelaciones y Cielos ancestrales):**
- **Las 88 constelaciones oficiales de la Unión Astronómica Internacional.** Sus figuras salen de las posiciones reales de sus estrellas (líneas de d3-celestial, © Olaf Frohn, licencia BSD-3), con nombre en español, significado y un dato curioso. Al resolver, el juego elige una constelación con al menos tantas estrellas como el tablero, para que cada estrella vuele a la suya.
- **Cielos ancestrales (nivel especial de bono).** Cada 4.º cielo libre se convierte en un nivel especial bajo el cielo de una cultura antigua. Antes de empezar aparece un aviso de **NIVEL ESPECIAL** con su emblema y su historia. El tablero cambia: marco decorado, colores y estrellas con la forma de esa cultura. Al resolverlo, la cultura queda **desbloqueada**.
  - **Azteca:** Tianquiztli (el mercado, las Pléyades), Mamalhuaztli (los palos de fuego), Citlalcolotl (el alacrán) y Citlalxonecuilli (la estrella torcida). Estrellas como "ojos de estrella" de los códices; marco de greca escalonada.
  - **Egipcia:** Sah (Orión, alma de Osiris), Sopdet (Sirio, Isis) y Meskhetyu (la pata del toro). Estrellas de cinco brazos como el jeroglífico sba.
  - **Árabe:** Banāt Naʿsh (las hijas del féretro), Al-Thurayyā (las Pléyades), Al-ʿAqrab (el escorpión) y Al-Jabbār (el gigante). Estrellas de ocho puntas; emblema de astrolabio.
  - **Hindú:** Saptarishi (los siete sabios), Krittika (las Pléyades) y Mriga (el ciervo). Estrellas de pétalos; emblema de loto.
  - **Polinesia:** Ka Makau Nui o Māui (el anzuelo de Māui), Matariki (las Pléyades) y Nā Hiku (los Siete). Estrellas de brújula; canoa y rosa de estrellas; marco de dientes de tiburón.
  - **Nórdica:** Karlavagnen (el carro) y Friggerock (la rueca de Frigg). Estrellas de seis brazos; barco vikingo.
- **Colección "Cielos ancestrales"** en la portada: muestra las 6 culturas, cuáles tienes y cuáles faltan. Toca una desbloqueada para volver a jugarla viendo un **vídeo opcional** (en tus primeros 5 cielos no hay anuncios, así que es gratis). Si el vídeo falla, va por nuestra cuenta.
- El Cielo del día y los Retos nunca se vuelven bono, para que todos jueguen lo mismo.
- **Enlaces compartidos** ahora guardan qué constelación es (también las de las culturas). Los enlaces viejos siguen abriendo su constelación. La página web (`web/index.html`) ya conoce las 107 figuras.
- Los emblemas, marcos y estrellas de cada cultura están dibujados con código (`ui/Cultures.kt`), sin imágenes de terceros.
- `tools/gen.py` regenera el catálogo (`ui/SkyData.kt` y `tools/sky.json`) a partir de los datos de d3-celestial.

**Novedades de la v0.5.2 (botones que caben y se tocan fácil):**
- **Accesos rápidos en cuadrícula 2×2** (Cómo se juega, Mejores tiempos, Archivo y Ajustes): botones grandes del mismo tamaño, con ícono. Están arriba de la portada y también al final, así no hay que volver a subir. Antes el tercer botón ("Ajustes") quedaba aplastado con una letra por línea.
- **Áreas de toque más grandes:** los botones principales miden al menos 54 dp de alto; en el juego, todo el bloque de Deshacer / Rehacer / Pista / Verificar (círculo y nombre) responde al toque, y "Borrar mis X" / "Borrar notas" ocupan media fila cada uno.
- Al final de la portada hay aire extra para que lo último no quede pegado al borde.
- En la constelación final, "Compartir / Retar" y "Siguiente cielo" tienen el mismo ancho y no se aplastan.

**Novedades de la v0.5.1 (textos más grandes y legibles):**
- **Fuentes nuevas incluidas en la app** (licencia libre SIL OFL, archivos en `app/src/main/res/font`, licencias en `assets/`):
  - **Lexend** para todos los textos: diseñada para leerse con facilidad, incluso con baja visión.
  - **Cinzel** para los títulos: letras clásicas, como las de los mapas antiguos del cielo.
- **Todo más grande:** los textos pequeños subieron entre 2 y 3 puntos (por ejemplo, de 12 a 15 y de 13 a 16). El texto normal pasa de 16 a 18 y los botones de 14 a 17.
- **Más contraste:** el gris azulado de los textos secundarios ahora es mucho más claro.
- En el juego, el tablero conserva su tamaño: el panel de abajo ocupa como máximo el 42 % de la pantalla (en teléfonos muy pequeños se desliza). Los botones Estrella / Marca X / Nota se reparten el ancho y su texto ya no se parte. Se quitó la línea "¿Qué hace tu toque?" (los botones ya lo dicen).
- En la portada, las tres cajas (cielos, racha y mejor tiempo) se reparten el ancho y no se desbordan con letra grande.
- GitHub ahora recorre la app en el emulador y guarda capturas de pantalla en la rama `apk` (carpeta `capturas/`) para revisar el diseño en cada versión.

**Novedades de la v0.5.0:**
- **Mejores tiempos → constelación:** al tocar cualquier tiempo de la lista se abre esa constelación en el espacio, con el tiempo en grande, tamaño, dificultad, pistas, fecha y hora, su puesto en la lista y el modo (Cielo libre, del día o Reto). Suena su música de fondo. "‹ Mejores tiempos" regresa a la lista.
- **Zonas del tablero mucho más distintas:**
  - Nueva paleta de 10 colores bien separados (azul, naranja, verde, magenta, cian, lima, violeta, plata, café y vino). No usa amarillo (es el de las estrellas) ni coral (es el del error).
  - Los colores se reparten según el tablero: las zonas vecinas reciben tonos lejanos (una prueba automática revisa cientos de tableros).
  - Relleno más intenso y dibujos más grandes y claros (puntos, diagonales, cruces, ondas, rayas verticales, anillos, cuadros, triángulos, estrellitas y rayas horizontales). Cada zona tiene su propio dibujo, así se distingue también sin ver colores.
  - Bordes dorados más gruesos entre zonas, y sombra detrás de cada estrella para que resalte sobre cualquier color.

**Novedades de la v0.4.2:**
- **Casillas con X más visibles:** la casilla marcada se pone con fondo negro y la X en blanco, más grande y gruesa. El tutorial usa el mismo estilo.
- **Sonido de error rehecho:** el de la v0.4.1 era muy grave (110 a 230 Hz) y el parlante de un celular casi no reproduce esos graves, por eso no se distinguía. Ahora es un "¡uh-oh!" de dos notas que bajan (Si → Fa), áspero y corto, en la zona que el parlante sí suena fuerte. La campanita (estrella bien puesta) es pura, aguda y larga. Una prueba automática comprueba que el error tenga su energía en esa zona y que suene distinto a la campana.

**Novedades de la v0.4.1:**
- **Sonido de error:** si pones una estrella donde no puede ir (queda en rojo), ya no suena la campanita: suena un zumbido grave que cae, como una estrella que se apaga. La campanita queda solo para las estrellas bien puestas.
- En el tutorial, el "✗ Así no" también suena con el error y el "✓ Así sí" con la campanita.

**Novedades de la v0.4.0 (más movimiento y sonido):**
- **Cielo vivo en todas las pantallas:** tres capas de estrellas que se desplazan a distinta velocidad (sensación de profundidad), nebulosas que respiran, la Vía Láctea que ondula, constelaciones tenues que cruzan el cielo girando despacio y estrellas fugaces cada pocos segundos. En el tablero y en la constelación final el cielo va más tranquilo para no distraer. El título "CONSTELIA" tiene un brillo que lo recorre.
- **Tutorial animado:** las estrellas amarillas titilan siempre. En las reglas 1 a 4, el mini tablero empieza mal ("✗ Así no", en rojo), la estrella se desliza a su lugar y termina bien ("✓ Así sí", con destello y campanita). En el objetivo las estrellas se encienden una a una con un reloj corriendo; en el truco las X aparecen una a una.
- **El reto es el tiempo:** el tutorial, la portada y el juego dicen que la meta es resolver en el menor tiempo posible. El reloj del juego se ve en dorado junto a tu récord del tamaño; al ganar aparece "¡NUEVO RÉCORD!" o tu récord para intentar bajarlo.
- **Sonido (todo generado por la app, sin archivos ni derechos de terceros):**
  - Cada estrella que colocas suena como una campanita de cristal.
  - Al ganar, cada estrella que se enciende toca una nota (escala que sube) y, cuando empiezan a palpitar, suena la **"activación"**: un barrido luminoso que sube dos octavas y termina en un acorde de campanas.
  - Mientras se muestra la constelación suena de fondo **"la música de las esferas"**: un acorde suave que respira, con destellos de campanitas al azar, como si las estrellas estuvieran vivas. Se apaga con un desvanecido al salir.
  - Todos los sonidos usan la escala pentatónica de La, así nunca desafinan entre sí. Se pueden apagar en Ajustes → "Sonidos y música de las estrellas". Se silencian al salir de la app.


**Novedades de la v0.3.0:**
- **Final animado:** al resolver, cada estrella se enciende una por una, todas palpitan unos 3 segundos, vuelan a la constelación y se quedan brillando suavemente. Fondo de espacio exterior con nebulosas y estrellas que titilan.
- **Nombre de jugador:** se pide la primera vez (y se cambia en Ajustes). Se guarda solo en el teléfono.
- **Compartir con enlace:** el mensaje incluye un enlace. Al tocarlo, se abre Constelia en una pantalla de espacio a pantalla completa con la constelación, quién la compartió, el tiempo, la fecha y la hora; solo tiene "Volver" e "Ir a mi inicio". Si la otra persona no tiene la app, la misma página muestra la constelación en el navegador. No usa servidor: los datos van dentro del enlace y la página es gratuita en GitHub Pages (carpeta `web/`, publicada en el sitio del estudio, carpeta `constelia-cielo/`).
- **Portada más clara:** cielos resueltos, racha diaria y mejor tiempo arriba. La racha solo sube con el Cielo del día (ahora se explica en la tarjeta).
- **Mejores tiempos:** nueva pantalla con tiempo, constelación, tamaño, dificultad, modo, fecha y hora; filtro por tamaño.
- Los tamaños del cielo libre ya no se cortan ("10×10").


**Novedades de la v0.2.2:**
- Cada entrega lleva la versión en el nombre: `constelia-vX.Y.Z.apk`, `constelia-vX.Y.Z.zip` y `LEEME-vX.Y.Z.md`. La versión también se ve al pie de la portada.
- GitHub ahora comprueba en un teléfono virtual que el APK nuevo **se instala encima** del anterior y que la app abre sin cerrarse.
- Si vienes de la 0.2.0 o de una versión anterior, desinstálala una última vez (tenía otra firma). Desde la 0.2.2, cada APK se instala encima.

**Novedades de la v0.2.0:**

**Novedades de la v0.2.0 (para que el juego se entienda):**
- **Tutorial obligatorio la primera vez:** 7 pantallas con dibujos que enseñan una regla a la vez, y después un **cielo 5×5 guiado paso a paso** (el juego te dice dónde va cada estrella y por qué).
- Botón **"¿Cómo se juega?"** en la portada y **"?"** en la pantalla de juego.
- Contador **"✦ 3 de 9 estrellas"** y un mensaje que dice qué falta o qué regla se rompe.
- Controles más simples: se quitó "Ciclo". Quedan **✦ Estrella**, **✕ Marca X** ("aquí NO va estrella") y **✎ Nota** ("quizá aquí"), con una frase que explica el modo elegido.
- Verificar ahora dice "Vas bien: nada está mal. Faltan N estrellas".
- Los jugadores nuevos (menos de 3 cielos) reciben un cielo del día de 6×6 Fácil; el calendario semanal ya no llega a Experto.
- **Actualizar sin desinstalar:** desde esta versión todos los APK de prueba llevan la misma firma (llave de depuración fija en `app/debug.keystore`) y un número de versión que sube solo. Hay que desinstalar UNA última vez la versión anterior; después cada APK nuevo se instala encima.
- **v0.2.1:** corregido el cierre al abrir la app por primera vez. Cada compilación de GitHub ahora abre la app en un emulador y falla si se cierra sola.
- Para volver a ver el tutorial: Ajustes del teléfono → Apps → Constelia → Borrar datos.


Proyecto Android nativo en **Kotlin + Jetpack Compose**, listo para abrir en **Android Studio**.

## 1. Qué incluye este corte

| Área | Estado |
|---|---|
| Tablero 5×5 a 10×10, reglas 1★ | ✔ |
| **Validación por reglas** (nunca contra una respuesta guardada; el orden no importa) | ✔ |
| Generador con **solución única** + **Garantía de lógica** (solver humano T1-T5, sin adivinar) | ✔ |
| Dificultad real medida por técnica (Fácil, Medio, Difícil, Experto) | ✔ |
| Ningún cielo libre se repite, ni girado ni en espejo (8 simetrías) | ✔ |
| Controles: ciclo vacía→X→estrella, **selector de modo** (estrella / X / lápiz), arrastrar para marcar o borrar X, **deshacer/rehacer ilimitados**, borrar mis X, borrar lápiz, auto-X opcional, estrella con pulsación larga opcional | ✔ |
| **Modo lápiz** (notas) | ✔ |
| Resaltado de fila, columna y región | ✔ |
| **Verificar** gratis (1.er toque cuenta errores; 2.º toque señala la celda) | ✔ |
| **Pistas graduales** (zona → técnica → celda con explicación), nunca automáticas | ✔ |
| **Guardado automático** en cada toque, escritura atómica; sobrevive al cierre de la app | ✔ |
| Cielo del día con **fecha local**, racha, **archivo de 30 días** | ✔ |
| Cielo libre y **reto a un amigo por código** (`CNST-XXXX-XX`), compartir resultado | ✔ |
| Revelación animada de la constelación (10 constelaciones con forma aproximada) | ✔ (provisional) |
| Tema **Noche**, regiones con color + textura (apto para daltonismo), icono | ✔ |
| **AdMob con IDs de prueba** y el **contrato de 9 puntos** | ✔ |
| "Cielo despejado", recompensa garantizada, anuncios en silencio, consentimiento UMP tras el cielo 5 | ✔ |
| Atlas de 88, "¿Dónde está esta noche?", temas Alba y Alto contraste, inglés, código de respaldo, Academia, sonidos | Siguientes cortes |

## 2. Qué necesitas

- **Android Studio** actualizado (la versión estable de diciembre de 2026 o más nueva). Descarga: <https://developer.android.com/studio>
- Unos 8 GB de RAM en la computadora y conexión a internet la primera vez (Android Studio descarga Gradle y las librerías).
- Un teléfono Android 7.0 o superior con cable USB, **o** el emulador de Android Studio.

## 3. Abrir el proyecto (paso a paso)

1. Descomprime `constelia-android.zip` en una carpeta sin acentos ni espacios, por ejemplo `C:\proyectos\constelia-android`.
2. Abre Android Studio → **Open** (Abrir) → elige la carpeta `constelia-android` (la que contiene `settings.gradle.kts`).
3. Si pregunta **"Trust project?"**, elige **Trust Project**.
4. Espera a que termine la **sincronización de Gradle** (barra inferior). La primera vez tarda entre 5 y 15 minutos.
5. Si aparece un aviso de que falta el **SDK de Android 37.1** (o "Android 17.1"), haz clic en el enlace **Install** del propio aviso. Jetpack Compose 1.13 lo exige para compilar; el juego sigue funcionando en teléfonos desde Android 7.0.

## 4. Ejecutar el juego

**En tu teléfono (recomendado, es lo más fiel):**

1. En el teléfono: Ajustes → Acerca del teléfono → toca 7 veces **Número de compilación** para activar las **Opciones de desarrollador**.
2. En Opciones de desarrollador, activa **Depuración por USB**.
3. Conecta el teléfono por cable y acepta el aviso "¿Permitir depuración USB?".
4. En Android Studio, elige tu teléfono en la lista de dispositivos (arriba) y pulsa el botón verde **▶ Run 'app'**.

**En el emulador:** Device Manager → **Create Virtual Device** → un teléfono (por ejemplo, Pixel 6) con una imagen de sistema reciente → **▶ Run**.

## 4 bis. Generar el APK para instalarlo en tu celular

**Opción A, en Android Studio (la más simple):** menú **Build → Build App Bundle(s) / APK(s) → Build APK(s)**. Al terminar, pulsa **locate** en el aviso. El archivo es `app/build/outputs/apk/debug/app-debug.apk`. Pásalo al celular (por cable, Drive o WhatsApp a ti mismo), ábrelo y permite "instalar apps desconocidas" cuando lo pida.

**Opción B, en GitHub y gratis, sin tu computadora:** sube esta carpeta a un repositorio de GitHub (puede ser privado). El archivo `.github/workflows/build-apk.yml` compila el APK solo en cada subida. Lo descargas en la pestaña **Actions** → la última ejecución → **Artifacts** → `constelia-debug-apk`.

El APK "debug" sirve solo para pruebas. Para Google Play se usa un AAB firmado (lo veremos al publicar).

## 5. Probar la lógica sin teléfono

Abre `app/src/test/java/com/tuestudio/constelia/core/CoreTest.kt`, haz clic derecho sobre la clase y elige **Run 'CoreTest'**. Son 11 pruebas: solución única y garantía de lógica en 90 cielos de 5×5 a 10×10, validación en cualquier orden, conflictos, deshacer y arrastre, pistas que llegan hasta el final, verificación, códigos de reto, simetrías, contrato de anuncios y cielo del día.

## 6. Cómo probar los puntos delicados

| Qué probar | Cómo |
|---|---|
| **Anuncios de prueba** | Resuelve 5 cielos (los de 5×5 Fácil son rápidos). Al terminar el 5.º se pide el consentimiento solo si la ley lo exige; desde El Salvador normalmente no aparece. Los anuncios de prueba llevan la etiqueta "Test Ad". El primer intersticial llega 3 cielos después (cielo 8), y luego como máximo 1 cada 3 cielos y cada 3 minutos. |
| **Sin anuncios en el juego** | Ni la pantalla de juego ni la portada al abrir muestran anuncios; el banner solo aparece en Archivo y Ajustes. |
| **Vídeo con recompensa** | Pide una 2.ª pista en un mismo cielo (después de 5 cielos), o usa "Cielo despejado" en la portada. Con modo avión, la recompensa se concede igual, siempre: "El anuncio falló; la recompensa va por nuestra cuenta". |
| **Guardado que sobrevive** | Opciones de desarrollador → activa **"No conservar actividades"**. Juega, sal con el botón Inicio y vuelve: la partida debe seguir igual. También: cierra la app desde Recientes y vuelve a abrirla. |
| **Sin internet** | Modo avión: el juego entero funciona; simplemente no hay anuncios. |

Para volver al estado inicial, borra los datos de la app (Ajustes del teléfono → Apps → Constelia → Almacenamiento → Borrar datos).

## 7. Antes de publicar (no lo hagas aún)

1. **Nombre del paquete:** hecho en la v0.9.1 (`com.quintanillasoftware.constelia`).
2. **IDs de AdMob reales:** cámbialos en `app/src/main/AndroidManifest.xml` y en `app/src/main/java/.../ads/AdService.kt`. Nunca toques tus propios anuncios mientras pruebas (AdMob puede suspender la cuenta): para probar con IDs reales, registra tu teléfono como dispositivo de prueba en AdMob.
3. En la consola de AdMob: clasificación máxima de anuncios **G**, bloqueo de categorías sensibles y mensaje de privacidad (UMP) para el EEE, el Reino Unido y Suiza.
4. Correo de soporte: hecho en la v0.9.0 (`quintanillasoftware@gmail.com`).
5. Sustituye las formas aproximadas de `ui/Constellations.kt` por datos reales del catálogo (sección 8.1 de la ficha).

## 8. Mapa del código

```
app/src/main/java/com/tuestudio/constelia/
  MainActivity.kt        Actividad única; guarda al pausar
  GameViewModel.kt       Estado del juego, racha, pistas, flujo al resolver
  core/                  Lógica pura (sin Android, con pruebas)
    Rules.kt             Validación por reglas y conflictos
    Solver.kt            Cuenta soluciones (unicidad)
    LogicSolver.kt       Solver humano T1-T5 (dificultad y pistas)
    Generator.kt         Generador determinista con solución única
    ChallengeCode.kt     Código de reto, cielo del día y clave de simetrías
    GameSession.kt       Toques, lápiz, arrastre, deshacer/rehacer
    Hints.kt             Verificar y pistas graduales
    AdPolicy.kt          Contrato de anuncios en código
  data/SaveStore.kt      Guardado automático (JSON atómico)
  ads/AdService.kt       AdMob Next-Gen + consentimiento UMP
    Synth.kt             Sintetizador: campanas, activación y música ambiental
  audio/SoundPlayer.kt   Reproduce y mezcla los sonidos (un hilo, se apaga solo)
  ui/                    Pantallas Compose, tablero, tema Noche, revelación
    Space.kt             Cielo vivo animado, constelaciones y título brillante
```

## 9. Versiones usadas (verificadas el 5-dic-2026)

Android Gradle Plugin 9.5.3 · Gradle 9.6.0 · Kotlin 2.2.10 (integrado en AGP 9) · Compose BOM 2026.11.01 · Activity 1.13.0 · Lifecycle 2.11.1 · Google Mobile Ads **Next-Gen SDK 1.7.0** · UMP 4.0.0 · minSdk 24 · targetSdk 36 · compileSdk 37.1.

**Si la sincronización falla:** lee el primer error en la pestaña **Build**. Si Android Studio sugiere actualizar el plugin o instalar un SDK, acepta la sugerencia. Si el error menciona la versión de Kotlin del plugin de Compose, cambia `kotlin = "2.2.10"` en `gradle/libs.versions.toml` por la versión que indique el mensaje. Y si no sale, cópiame el mensaje completo.
