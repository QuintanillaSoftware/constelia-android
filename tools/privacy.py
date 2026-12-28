#!/usr/bin/env python3
"""
Política de privacidad de Constelia (una sola fuente de verdad).
Genera:
  app/src/main/java/com/tuestudio/constelia/ui/PrivacyText.kt  (pantalla dentro del juego)
  web/privacidad.html                                         (página pública para Google Play)

Cubre lo que exige la política de Datos del usuario de Google Play: quién es el
desarrollador y cómo contactarlo, qué datos se usan, recogen o comparten y con
quién, para qué, cómo se protegen, cuánto se guardan y cómo borrarlos.
Correo y web reales desde la v0.9.0 (cámbialos en STUDIO si cambian).
"""
import html, os

STUDIO = {
    "name": "Quintanilla Software",
    "owner": "Aldo Moisés Quintanilla Quintanilla",
    "country": "El Salvador",
    "email": "quintanillasoftware@gmail.com",
    "url": "https://quintanillasoftware.github.io/constelia/privacidad.html",
}
UPDATED = "27 de diciembre de 2026"

S = STUDIO
SECTIONS = [
    ("Quiénes somos", [
        f"Constelia: Puzle de estrellas (en adelante, «Constelia» o «el juego») es una aplicación de {S['name']}, estudio independiente de "
        f"{S['owner']}, con sede en {S['country']}. Esta política explica qué datos usa el juego, para qué y qué opciones tienes.",
        f"Contacto para cualquier pregunta sobre privacidad: {S['email']}.",
    ]),
    ("Resumen", [
        "Constelia no tiene cuentas, ni registro, ni servidores propios. No pedimos tu correo, tu teléfono, tus contactos, tu ubicación precisa, tus fotos ni tu micrófono.",
        "Tu progreso se guarda solo en tu teléfono. Lo que sale del dispositivo son los datos que necesita Google para mostrar anuncios, estadísticas de juego anónimas e informes de cierres (explicados abajo), y lo que tú decidas compartir.",
    ]),
    ("Datos que se guardan solo en tu teléfono", [
        "El nombre de jugador que escribes (puede ser un apodo), tus cielos resueltos y en curso, tiempos, récords, rachas, culturas y fichas desbloqueadas y tus ajustes.",
        "Se guardan en un archivo interno de la app. No los enviamos a ningún servidor ni los vemos. Pueden entrar en la copia de seguridad automática de Android de tu cuenta de Google si la tienes activada; esa copia la gestiona Google según tu configuración.",
    ]),
    ("Anuncios (Google AdMob)", [
        "El juego muestra anuncios de Google AdMob para poder ser gratuito, con reglas claras: ningún anuncio en los primeros 5 cielos, nunca mientras juegas y vídeos con recompensa siempre opcionales.",
        "Para mostrar y medir anuncios, el SDK de Google Mobile Ads puede recoger y enviar a Google: el identificador de publicidad del dispositivo, la dirección IP (de la que se deduce una ubicación aproximada), datos técnicos del dispositivo y de la app, e interacciones con los anuncios, además de diagnósticos de fallos del propio SDK.",
        "Estos datos se transmiten cifrados y los trata Google como responsable conforme a sus propias políticas: https://policies.google.com/privacy y https://policies.google.com/technologies/partner-sites",
        "Si estás en el Espacio Económico Europeo, el Reino Unido, Suiza u otra región que lo requiera, el juego te pide tu consentimiento con la herramienta de Google (UMP) antes de anuncios personalizados. Puedes cambiar tu elección cuando quieras en Ajustes → Opciones de privacidad.",
        "Puedes restablecer o eliminar tu identificador de publicidad, o pedir que no se use para anuncios personalizados, en los ajustes de Android (Google → Anuncios).",
        "Sin conexión a internet no se cargan anuncios y el juego funciona igual.",
    ]),
    ("Estadísticas de juego e informes de cierres (Firebase)", [
        "Para saber qué cielos cuestan demasiado y arreglar errores, Constelia usa dos herramientas de Google Firebase.",
        "Google Analytics para Firebase anota eventos de juego anónimos: tipo, tamaño y dificultad del cielo abierto, si se terminó, en cuánto tiempo y con cuántas pistas, y si se vio un anuncio o un vídeo con recompensa; además el idioma del juego y datos técnicos como el modelo del teléfono, la versión de Android, el país y un identificador de instalación de la app. No incluye tu nombre de jugador ni nada que escribas.",
        "Firebase Crashlytics: si el juego se cierra de golpe, manda un informe técnico (en qué parte del código falló, modelo del teléfono, versión de Android y el tipo de cielo que se jugaba).",
        "Google trata estos datos por encargo nuestro y según sus condiciones: https://firebase.google.com/support/privacy",
    ]),
    ("Lo que tú decides compartir", [
        "Si usas «Compartir / Retar», el juego prepara un texto con tu nombre de jugador, tu tiempo y el código del cielo, y tú eliges con qué app enviarlo. No pasa por nuestros servidores.",
        "Si usas «Reportar cielo o anuncio», se abre tu app de correo con un mensaje que incluye el código del cielo, la hora y la pantalla. Solo se envía si tú lo mandas; usamos ese correo únicamente para responderte y resolver el problema.",
    ]),
    ("Recordatorio, widget e idioma", [
        "Constelia puede mostrar hasta tres notificaciones al día, con temas del cielo, para invitarte a jugar. En Android 13 o más solo lo hace si le das permiso. Se preparan y se programan en tu teléfono, sin servidores, y puedes apagarlas cuando quieras en Ajustes. El widget del Cielo del día y el idioma que elijas también se guardan solo en tu teléfono.",
    ]),
    ("Google Play Juegos (opcional)", [
        "Si tienes un perfil de Google Play Juegos con la conexión automática activada, Google te conecta con él al abrir el juego, sin que toques nada. Google recibe entonces tu perfil de jugador y que juegas a Constelia. Si usas las clasificaciones, recibe también tus mejores tiempos y tu total de cielos resueltos, y solo cuando tocas «Guardar mi progreso en la nube», una copia de tu progreso que queda en tu cuenta. Google trata esos datos según su política: https://policies.google.com/privacy",
        "Es opcional: puedes apagar la conexión automática o borrar tus datos de Play Juegos en los ajustes de Google Play Juegos. Sin él, el juego funciona igual.",
    ]),
    ("Para qué usamos los datos", [
        "Para que el juego funcione (guardar tu partida y tus récords), para mostrar anuncios que lo financian, para entender cómo se juega y arreglar errores, y para atender tus mensajes de soporte. No vendemos datos personales ni los usamos para otros fines.",
    ]),
    ("Seguridad", [
        "Tus datos de juego no salen del teléfono, salvo las estadísticas anónimas y los informes de cierres de Firebase y lo que guardes en Google Play Juegos si lo conectas. Las comunicaciones con Google usan cifrado HTTPS. El juego no pide permisos sensibles: solo internet, el estado de la red, el identificador de publicidad (que usa el SDK de anuncios), mostrar notificaciones y volver a programarlas cuando el teléfono se reinicia.",
    ]),
    ("Cuánto tiempo se guardan y cómo borrarlos", [
        "Los datos del juego se guardan en tu teléfono mientras tengas la app instalada. Para borrarlos todos: Ajustes de Android → Aplicaciones → Constelia → Almacenamiento → Borrar datos, o desinstala el juego.",
        "También puedes borrarlo todo desde el juego: Ajustes → Borrar mi progreso.",
        "Firebase guarda las estadísticas de juego hasta 14 meses y los informes de cierres hasta 90 días.",
        "Los datos que recibe Google por los anuncios se conservan según la política de Google. Los correos de soporte se conservan solo el tiempo necesario para atender tu caso; puedes pedir que los borremos escribiendo a " + S['email'] + ".",
    ]),
    ("Niñas, niños y adolescentes", [
        "Constelia es un puzle para todo público, pero no está dirigido a menores de 13 años y no recogemos a sabiendas datos de menores. Si crees que un menor nos envió datos por correo, escríbenos y los eliminaremos.",
    ]),
    ("Tus derechos", [
        "Puedes pedirnos información, corrección o eliminación de cualquier dato que nos hayas enviado por correo, y retirar tu consentimiento de anuncios personalizados en cualquier momento desde el juego o desde Android.",
    ]),
    ("Cambios a esta política", [
        "Si cambia la forma en que el juego usa los datos, actualizaremos esta política y la fecha de abajo, y lo indicaremos en las novedades de la versión.",
    ]),
]

root = os.path.join(os.path.dirname(__file__), "..")

# ---- Kotlin
def q(s): return '"' + s.replace('\\', '\\\\').replace('"', '\\"').replace('$', '\\$') + '"'
kt = ["package com.tuestudio.constelia.ui", "",
      "// ARCHIVO GENERADO por tools/privacy.py: no editar a mano.", "",
      "internal object PrivacyText {",
      f"    const val UPDATED = {q(UPDATED)}",
      "    val sections: List<Pair<String, List<String>>> = listOf("]
for t, ps in SECTIONS:
    kt.append(f"        {q(t)} to listOf(" + ", ".join(q(p) for p in ps) + "),")
kt += ["    )", "}"]
open(os.path.join(root, "app/src/main/java/com/tuestudio/constelia/ui/PrivacyText.kt"), "w").write("\n".join(kt) + "\n")

# ---- HTML (página pública; colores del juego)
body = []
for t, ps in SECTIONS:
    body.append(f"<h2>{html.escape(t)}</h2>")
    for p in ps:
        e = html.escape(p)
        for u in ("https://policies.google.com/privacy", "https://policies.google.com/technologies/partner-sites", "https://firebase.google.com/support/privacy"):
            e = e.replace(u, f'<a href="{u}">{u}</a>')
        e = e.replace(S['email'], f'<a href="mailto:{S["email"]}">{S["email"]}</a>')
        body.append(f"<p>{e}</p>")
page = f"""<!DOCTYPE html>
<html lang="es"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Política de privacidad · Constelia: Puzle de estrellas</title>
<style>
body{{margin:0;background:linear-gradient(#1B2452,#0B1026) fixed;color:#E8ECFF;font:17px/1.6 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}}
main{{max-width:760px;margin:0 auto;padding:32px 20px 60px}}
h1{{color:#F2C14E;font-size:28px;letter-spacing:.04em;margin:0 0 4px}}
h2{{color:#F2C14E;font-size:19px;margin:28px 0 6px;letter-spacing:.03em}}
.sub{{color:#C9D0F0}} a{{color:#F2C14E}}
footer{{margin-top:36px;color:#C9D0F0;font-size:15px;border-top:1px solid #2A3570;padding-top:14px}}
</style></head><body><main>
<h1>Política de privacidad</h1>
<p class="sub">Constelia: Puzle de estrellas · {html.escape(S['name'])} · Última actualización: {UPDATED}</p>
{chr(10).join(body)}
<footer>© 2026 {html.escape(S['name'])} · {html.escape(S['country'])} · <a href="mailto:{S['email']}">{S['email']}</a></footer>
</main></body></html>
"""
os.makedirs(os.path.join(root, "web"), exist_ok=True)
open(os.path.join(root, "web/privacidad.html"), "w").write(page)
print("ok", len(SECTIONS), "secciones")
