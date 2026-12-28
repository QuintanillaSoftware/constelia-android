package com.tuestudio.constelia.notify

/** Más textos de los avisos (v1.9.0): ciudades reales, constelaciones y progreso del jugador. */
internal object NoticePlaces {

    /** id | zona horaria | latitud | longitud | nombre es, en, pt, fr | frase es, en, pt, fr */
    const val CITIES = """
tokio|Asia/Tokyo|35.7|139.7|Tokio|Tokyo|Tóquio|Tokyo|Los neones de Shibuya compiten con ellas, y van perdiendo.|Shibuya's neon is competing with them, and losing.|Os neons de Shibuya competem com elas, e estão perdendo.|Les néons de Shibuya leur font concurrence, et ils perdent.
seul|Asia/Seoul|37.6|127.0|Seúl|Seoul|Seul|Séoul|El río Han se llena de reflejos.|The Han River is filling up with reflections.|O rio Han se enche de reflexos.|Le fleuve Han se remplit de reflets.
pekin|Asia/Shanghai|39.9|116.4|Pekín|Beijing|Pequim|Pékin|Su antiguo observatorio lleva casi seis siglos mirando hacia arriba.|Its ancient observatory has been looking up for almost six centuries.|Seu antigo observatório olha para cima há quase seis séculos.|Son observatoire ancien regarde en l'air depuis près de six siècles.
singapur|Asia/Singapore|1.35|103.8|Singapur|Singapore|Singapura|Singapour|A un paso del ecuador se ven estrellas de los dos hemisferios.|One step from the equator, you get stars from both hemispheres.|A um passo do equador, veem-se estrelas dos dois hemisférios.|À deux pas de l'équateur, on voit les étoiles des deux hémisphères.
bangkok|Asia/Bangkok|13.75|100.5|Bangkok|Bangkok|Bangcoc|Bangkok|El Templo del Amanecer espera al Sol en compañía de ellas.|The Temple of Dawn waits for the Sun in their company.|O Templo do Amanhecer espera o Sol na companhia delas.|Le Temple de l'Aube attend le Soleil en leur compagnie.
bali|Asia/Makassar|-8.4|115.2|Bali|Bali|Bali|Bali|Una vez al año la isla apaga sus luces por el Nyepi, y el cielo se queda con todo.|Once a year the island goes dark for Nyepi and the sky takes over.|Uma vez por ano a ilha apaga as luzes no Nyepi, e o céu toma conta.|Une fois par an, l'île éteint tout pour Nyepi, et le ciel prend toute la place.
sidney|Australia/Sydney|-33.9|151.2|Sídney|Sydney|Sydney|Sydney|La Cruz del Sur brilla arriba y también en su bandera.|The Southern Cross shines overhead and on the flag too.|O Cruzeiro do Sul brilha lá em cima e também na bandeira.|La Croix du Sud brille là-haut, et aussi sur le drapeau.
tekapo|Pacific/Auckland|-44.0|170.5|el lago Tekapo|Lake Tekapo|Lago Tekapo|Lac Tekapo|Es una reserva de cielo oscuro de Nueva Zelanda: allá cuidan la noche.|It's a dark-sky reserve in New Zealand: they protect the night there.|É uma reserva de céu escuro da Nova Zelândia: lá cuidam da noite.|C'est une réserve de ciel étoilé en Nouvelle-Zélande : là-bas, on protège la nuit.
uluru|Australia/Darwin|-25.3|131.0|Uluru|Uluru|Uluru|Uluru|La gran roca roja se apagó y se encendió la Vía Láctea.|The great red rock has gone dark and the Milky Way has switched on.|A grande rocha vermelha se apagou e a Via Láctea se acendeu.|Le grand rocher rouge s'est éteint, la Voie lactée s'est allumée.
delhi|Asia/Kolkata|28.6|77.2|Nueva Delhi|New Delhi|Nova Délhi|New Delhi|Allá construyeron en piedra un observatorio gigante: el Jantar Mantar.|They built a giant observatory out of stone there: the Jantar Mantar.|Lá construíram em pedra um observatório gigante: o Jantar Mantar.|On y a bâti un observatoire géant en pierre : le Jantar Mantar.
katmandu|Asia/Kathmandu|27.7|85.3|Katmandú|Kathmandu|Katmandu|Katmandou|Las cumbres del Himalaya casi las tocan.|The Himalayan peaks almost touch them.|Os picos do Himalaia quase as tocam.|Les sommets de l'Himalaya les touchent presque.
dubai|Asia/Dubai|25.2|55.3|Dubái|Dubai|Dubai|Dubaï|En el desierto, las caravanas viajaban guiadas por ellas.|In the desert, caravans used to travel by their light.|No deserto, as caravanas viajavam guiadas por elas.|Dans le désert, les caravanes voyageaient grâce à elles.
samarcanda|Asia/Samarkand|39.65|66.97|Samarcanda|Samarkand|Samarcanda|Samarcande|Hace seis siglos, el príncipe Ulugh Beg catalogó allí unas mil.|Six centuries ago, Prince Ulugh Beg cataloged about a thousand of them there.|Há seis séculos, o príncipe Ulugh Beg catalogou ali cerca de mil.|Il y a six siècles, le prince Ulugh Beg y en catalogua un millier.
cairo|Africa/Cairo|30.0|31.2|El Cairo|Cairo|Cairo|Le Caire|Las pirámides llevan unas 1,6 millones de noches bajo ellas.|The pyramids have spent some 1.6 million nights beneath them.|As pirâmides já passaram cerca de 1,6 milhão de noites sob elas.|Les pyramides ont passé environ 1,6 million de nuits sous elles.
nairobi|Africa/Nairobi|-1.3|36.8|Nairobi|Nairobi|Nairóbi|Nairobi|En la sabana, la Vía Láctea parece un río de luz.|Out on the savanna, the Milky Way looks like a river of light.|Na savana, a Via Láctea parece um rio de luz.|Dans la savane, la Voie lactée ressemble à un fleuve de lumière.
capetown|Africa/Johannesburg|-33.9|18.4|Ciudad del Cabo|Cape Town|Cidade do Cabo|Le Cap|Su Montaña de la Mesa tiene constelación propia: Mensa.|Its Table Mountain has a constellation of its own: Mensa.|Sua Montanha da Mesa tem constelação própria: Mensa.|Sa montagne de la Table a sa propre constellation : la Table.
marrakech|Africa/Casablanca|31.6|-8.0|Marrakech|Marrakesh|Marrakech|Marrakech|En las montañas del Atlas, los telescopios ya abrieron los ojos.|Up in the Atlas Mountains, the telescopes have opened their eyes.|Nas montanhas do Atlas, os telescópios já abriram os olhos.|Dans l'Atlas, les télescopes ont déjà ouvert les yeux.
atenas|Europe/Athens|38.0|23.7|Atenas|Athens|Atenas|Athènes|Perseo, Andrómeda y Orión vuelven a contar sus historias.|Perseus, Andromeda and Orion have stories to tell again.|Perseu, Andrômeda e Órion voltam a contar suas histórias.|Persée, Andromède et Orion ont encore des histoires à raconter.
roma|Europe/Rome|41.9|12.5|Roma|Rome|Roma|Rome|Por el ojo del Panteón se cuela un pedacito de cielo.|A little piece of sky slips in through the eye of the Pantheon.|Pelo olho do Panteão entra um pedacinho de céu.|Par l'œil du Panthéon se glisse un petit morceau de ciel.
paris|Europe/Paris|48.85|2.35|París|Paris|Paris|Paris|Su observatorio las estudia desde 1667.|Its observatory has studied them since 1667.|Seu observatório as estuda desde 1667.|Son observatoire les étudie depuis 1667.
madrid|Europe/Madrid|40.4|-3.7|Madrid|Madrid|Madri|Madrid|"De Madrid, al cielo", dicen. Tú puedes ir directo.|"From Madrid to heaven," the saying goes. You can go straight there.|"De Madri ao céu", dizem por lá. Você pode ir direto.|« De Madrid au ciel », dit-on là-bas. Toi, vas-y directement.
lapalma|Atlantic/Canary|28.7|-17.9|La Palma|La Palma|La Palma|La Palma|Sobre las nubes de la isla hay uno de los mayores telescopios del mundo.|Above the island's clouds sits one of the world's largest telescopes.|Acima das nuvens da ilha há um dos maiores telescópios do mundo.|Au-dessus des nuages de l'île veille l'un des plus grands télescopes du monde.
londres|Europe/London|51.5|0.0|Londres|London|Londres|Londres|En Greenwich, donde empieza la longitud cero, ya es noche cerrada.|In Greenwich, where longitude begins, it's fully dark.|Em Greenwich, onde começa a longitude zero, já é noite fechada.|À Greenwich, là où commence la longitude zéro, il fait nuit noire.
islandia|Atlantic/Reykjavik|64.1|-21.9|Islandia|Iceland|Islândia|Islande|Con suerte, una aurora verde les hace compañía.|With luck, a green aurora is keeping them company.|Com sorte, uma aurora verde faz companhia a elas.|Avec de la chance, une aurore verte leur tient compagnie.
hawai|Pacific/Honolulu|19.8|-155.5|Hawái|Hawaii|Havaí|Hawaï|Los navegantes polinesios encontraban las islas leyéndolas.|Polynesian navigators found the islands by reading them.|Os navegadores polinésios encontravam as ilhas lendo-as.|Les navigateurs polynésiens trouvaient les îles en les lisant.
atacama|America/Santiago|-22.9|-68.2|el desierto de Atacama|the Atacama Desert|Deserto do Atacama|Désert d'Atacama|Es uno de los cielos más limpios del planeta.|It's one of the clearest skies on the planet.|É um dos céus mais limpos do planeta.|C'est l'un des ciels les plus purs de la planète.
baires|America/Argentina/Buenos_Aires|-34.6|-58.4|Buenos Aires|Buenos Aires|Buenos Aires|Buenos Aires|Su planetario se llama Galileo Galilei, cómo no.|Its planetarium is named after Galileo Galilei, naturally.|Seu planetário se chama Galileo Galilei, claro.|Son planétarium s'appelle Galileo Galilei, évidemment.
rio|America/Sao_Paulo|-22.9|-43.2|Río de Janeiro|Rio de Janeiro|Rio de Janeiro|Rio de Janeiro|Su cielo está pintado en la bandera de Brasil, con 27 estrellas.|Its sky is painted on Brazil's flag, with 27 stars.|Seu céu está pintado na bandeira do Brasil, com 27 estrelas.|Son ciel est peint sur le drapeau du Brésil, avec 27 étoiles.
"""

    /** Avisos de ciudad: {c} ciudad, {h} hora de allá (en punto), {l} su frase. */
    const val CITY_NOTICES = """
c1|✨ En {c} ya brillan las estrellas|Allá pasan de las {h}. {l} Busca tu constelación.|✨ The stars are already out in {c}|It's past {h} there. {l} Go find your constellation.|✨ {c}: as estrelas já brilham|Lá já passa das {h}. {l} Encontre sua constelação.|✨ {c} : les étoiles brillent déjà|Là-bas, il est plus de {h}. {l} Trouve ta constellation.
c2|🌏 En {c} ya es de noche|{l} Adelántate a tu noche con un cielo.|🌏 It's already night in {c}|{l} Get a head start on your own night with a sky.|🌏 {c}: lá já é noite|{l} Adiante a sua com um céu.|🌏 {c} : là-bas, c'est déjà la nuit|{l} Prends de l'avance sur la tienne avec un ciel.
c3|📍 Escala nocturna: {c}|Hora local: más de las {h}. {l} Tu tablero es la ventanilla.|📍 Night stop: {c}|Local time: past {h}. {l} Your board is the window seat.|📍 Escala noturna: {c}|Hora local: mais de {h}. {l} Seu tabuleiro é a janelinha.|📍 Escale de nuit : {c}|Heure locale : plus de {h}. {l} Ta grille, c'est le hublot.
c4|📻 Radio Constelia, en directo desde {c}|{l} Reportan cielo estrellado y ganas de jugar.|📻 Radio Constelia, live from {c}|{l} Reports of starry skies and a mood to play.|📻 Rádio Constelia, ao vivo: {c}|{l} Relatos de céu estrelado e vontade de jogar.|📻 Radio Constelia, en direct : {c}|{l} On signale un ciel étoilé et une envie de jouer.
"""

    /** Constelación visible esta temporada, de noche: {c} nombre, {p} apodo, {m} mes, {k} nota. */
    const val TONIGHT = """
t1|🌟 Esta noche: {c}|En {m} está en lo más alto hacia las 9. {k}|🌟 Tonight: {c}|In {m} it's at its highest around 9 p.m. {k}|🌟 Esta noite: {c}|Em {m} fica no ponto mais alto por volta das 21h. {k}|🌟 Ce soir : {c}|En {m}, au plus haut vers 21 h. {k}
t2|🔭 Sal un momento y busca {c}|{k} Si las nubes no te dejan, en Constelia siempre está despejado.|🔭 Step outside and look for {c}|{k} If it's cloudy, the sky is always clear in Constelia.|🔭 Saia um instante e procure: {c}|{k} Se as nuvens atrapalharem, no Constelia o céu está sempre limpo.|🔭 Sors un instant et cherche : {c}|{k} S'il y a des nuages, dans Constelia le ciel est toujours dégagé.
"""

    /** Cita para la noche, por la tarde. */
    const val LATER = """
l1|📅 Tienes una cita esta noche|Con {c}, que en {m} luce en lo alto. {k} Practica antes en Constelia.|📅 You have a date tonight|With {c}, high in the sky in {m}. {k} Practice first in Constelia.|📅 Você tem um encontro esta noite|Com esta constelação: {c}, no alto do céu em {m}. {k} Treine antes no Constelia.|📅 Tu as rendez-vous ce soir|Avec cette constellation : {c}, bien haute en {m}. {k} Entraîne-toi dans Constelia.
"""

    /** Una constelación cualquiera: {c} nombre, {p} apodo, {k} nota. */
    const val NOTE = """
k1|💡 ¿Sabías esto de {c}?|{k} Hay cielos esperándote.|💡 Did you know this about {c}?|{k} There are skies waiting for you.|💡 Você sabia? {c}|{k} Há céus esperando por você.|💡 Le savais-tu ? {c}|{k} Des ciels t'attendent.
k2|🗂 Ficha estelar: {c}|{k} ¿Cuál constelación se esconde en tu próximo cielo?|🗂 Star file: {c}|{k} Which constellation is hiding in your next sky?|🗂 Ficha estelar: {c}|{k} Qual constelação se esconde no seu próximo céu?|🗂 Fiche stellaire : {c}|{k} Quelle constellation se cache dans ton prochain ciel ?
"""

    /** La historia real de una constelación: {c} nombre, {k} historia. */
    const val STORY = """
s1|📖 La historia de {c}|{k}|📖 The story of {c}|{k}|📖 A história por trás: {c}|{k}|📖 Toute une histoire : {c}|{k}
"""

    /** Estrella con nombre propio: {s} estrella, {c} constelación. */
    const val STAR = """
e1|⭐ Te presento a {s}|Es la estrella más brillante de la figura de {c}. Ven a encender las tuyas.|⭐ Meet {s}|It's the brightest star in the figure of {c}. Come light up your own.|⭐ Conheça esta estrela: {s}|É a mais brilhante da figura. Constelação: {c}. Venha acender as suas.|⭐ Voici une étoile : {s}|La plus brillante de sa figure. Constellation : {c}. Viens allumer les tiennes.
"""

    /** Otras estrellas con nombre propio de la figura: {s} estrella, {c} constelación. */
    const val STAR_MORE = """
e2|🌟 {s} también tiene nombre|Forma parte de la figura de {c}. Dilo en voz alta y ven a encender otra.|🌟 {s} has a name too|It's part of the figure of {c}. Say it out loud, then come light another.|🌟 Esta estrela se chama {s}|Faz parte da figura. Constelação: {c}. Diga o nome em voz alta e venha acender outra.|🌟 Cette étoile s'appelle {s}|Elle fait partie de la figure. Constellation : {c}. Dis son nom tout haut et viens en allumer une autre.
"""

    /** Cuándo y dónde ver una constelación: {k} cuándo, {w} desde dónde. */
    const val WHEN = """
v1|🗓 Agenda del cielo: {c}|{k} {w}|🗓 Sky calendar: {c}|{k} {w}|🗓 Agenda do céu: {c}|{k} {w}|🗓 Agenda du ciel : {c}|{k} {w}
"""

    /** Adivinanza: {p} apodo de la constelación, {c} nombre. */
    const val RIDDLE = """
q1|🔮 Adivina: {p}|¿Qué constelación es? Pista: su nombre empieza por {f}. La respuesta está en el cielo: {c}.|🔮 Riddle: {p}|Which constellation is it? Hint: it starts with {f}. The answer is written in the sky: {c}.|🔮 Adivinhe: {p}|Que constelação é? Dica: o nome começa com {f}. A resposta está no céu: {c}.|🔮 Devinette : {p}|Quelle constellation est-ce ? Indice : son nom commence par {f}. La réponse est dans le ciel : {c}.
q2|🗝 Acertijo del cielo: {p}|Su nombre empieza por {f}. ¿Ya la tienes? Es {c}. Hay más estrellas esperándote.|🗝 Sky riddle: {p}|The name starts with {f}. Got it? It's {c}. More stars are waiting for you.|🗝 Charada do céu: {p}|O nome começa com {f}. Já sabe qual é? Resposta: {c}. Há mais estrelas esperando por você.|🗝 Énigme du ciel : {p}|Son nom commence par {f}. Tu l'as ? Réponse : {c}. D'autres étoiles t'attendent.
"""

    /** Consejos para resolver cielos. */
    const val TIPS = """
p1|🧠 Truco: empieza por la zona más chica|Con pocas casillas hay pocas opciones. La primera estrella suele estar ahí.|🧠 Tip: start with the smallest region|Fewer cells, fewer options. The first star is often there.|🧠 Dica: comece pela menor zona|Poucas casas, poucas opções. A primeira estrela costuma estar ali.|🧠 Astuce : commence par la plus petite zone|Peu de cases, peu d'options. La première étoile s'y cache souvent.
p2|✕ Las X valen tanto como las estrellas|Saber dónde NO va una estrella es medio cielo resuelto. Pruébalo.|✕ X marks matter as much as stars|Knowing where a star can't go is half the sky solved. Try it.|✕ Os X valem tanto quanto as estrelas|Saber onde NÃO vai uma estrela é meio céu resolvido. Experimente.|✕ Les X comptent autant que les étoiles|Savoir où une étoile ne va PAS, c'est la moitié du ciel. Essaie.
p3|📐 Truco: mira las filas completas|Si una zona cabe entera en una fila, el resto de esa fila queda libre de estrellas.|📐 Tip: check whole rows|If a region fits entirely in one row, no other star can go in that row.|📐 Dica: olhe as linhas inteiras|Se uma zona cabe toda em uma linha, o resto dessa linha fica sem estrelas.|📐 Astuce : regarde les lignes entières|Si une zone tient toute dans une ligne, le reste de la ligne n'a pas d'étoile.
p4|🙅 Las estrellas son tímidas|Nunca se tocan, ni en diagonal. Al poner una, descarta las 8 casillas de alrededor.|🙅 Stars are shy|They never touch, not even diagonally. Place one and rule out the 8 cells around it.|🙅 As estrelas são tímidas|Nunca se tocam, nem na diagonal. Ao colocar uma, descarte as 8 casas em volta.|🙅 Les étoiles sont timides|Elles ne se touchent jamais, même en diagonale. Une étoile posée élimine les 8 cases autour.
p5|✎ ¿Dudas? Anota|El modo Nota guarda tus sospechas sin comprometerte. Detective de estrellas, al caso.|✎ Not sure? Take a note|Note mode keeps your hunches without committing. Star detective, you're on the case.|✎ Em dúvida? Anote|O modo Nota guarda suas suspeitas sem compromisso. Detetive de estrelas, ao caso.|✎ Un doute ? Note-le|Le mode Note garde tes soupçons sans t'engager. Détective des étoiles, à toi de jouer.
p6|🔍 Nunca hay que adivinar|Todo cielo de Constelia sale con pura lógica. Si te atoras, falta mirar otra zona.|🔍 You never have to guess|Every sky in Constelia yields to pure logic. If you're stuck, look at another region.|🔍 Nunca é preciso adivinhar|Todo céu do Constelia sai com pura lógica. Se travar, falta olhar outra zona.|🔍 Jamais besoin de deviner|Chaque ciel de Constelia se résout par la logique. Si tu bloques, regarde une autre zone.
"""

    /** Eventos reales de AstroEvents: {i} icono, {c} evento, {k} explicación. La víspera y el día. */
    const val EVENT = """
eve|{i} Mañana: {c}|{k} Mañana habrá un cielo especial en Constelia.|{i} Tomorrow: {c}|{k} There'll be a special sky in Constelia tomorrow.|{i} Amanhã: {c}|{k} Amanhã haverá um céu especial no Constelia.|{i} Demain : {c}|{k} Demain, un ciel spécial t'attend dans Constelia.
day|{i} Hoy: {c}|{k} El cielo especial del evento ya está en Constelia.|{i} Today: {c}|{k} The event's special sky is live in Constelia.|{i} Hoje: {c}|{k} O céu especial do evento já está no Constelia.|{i} Aujourd'hui : {c}|{k} Le ciel spécial de l'événement est déjà dans Constelia.
"""

    /** Racha viva y Cielo del día sin resolver: {n} días. */
    const val STREAK = """
r1|🔥 {n} días seguidos mirando al cielo|El Cielo del día está listo para que sean {n1}.|🔥 {n} days in a row watching the sky|The Daily Sky is ready to make it {n1}.|🔥 {n} dias seguidos olhando o céu|O Céu do dia está pronto para chegar a {n1}.|🔥 {n} jours d'affilée les yeux au ciel|Le Ciel du jour est prêt pour passer à {n1}.
r2|🔗 Tu racha es una constelación de {n} días|No dejes que le falte la estrella de hoy.|🔗 Your streak is a {n}-day constellation|Don't let today's star go missing.|🔗 Sua sequência é uma constelação de {n} dias|Não deixe faltar a estrela de hoje.|🔗 Ta série est une constellation de {n} jours|Ne laisse pas manquer l'étoile d'aujourd'hui.
"""

    /** Cielo del día sin resolver. */
    const val DAILY = """
d1|🗓 El Cielo del día está servido|El mismo para todos, solo por hoy. ¿Quién lo enciende antes?|🗓 The Daily Sky is served|The same one for everyone, today only. Who'll light it first?|🗓 O Céu do dia está servido|O mesmo para todos, só por hoje. Quem acende primeiro?|🗓 Le Ciel du jour est servi|Le même pour tous, aujourd'hui seulement. Qui l'allumera en premier ?
d2|🔔 Toc, toc. Soy el cielo de hoy|Traigo una constelación y no sé dónde ponerla. ¿Me abres?|🔔 Knock, knock. It's today's sky|I brought a constellation and I don't know where to put it. Let me in?|🔔 Toc, toc. Sou o céu de hoje|Trago uma constelação e não sei onde colocá-la. Abre para mim?|🔔 Toc, toc. C'est le ciel d'aujourd'hui|J'apporte une constellation et je ne sais pas où la poser. Tu m'ouvres ?
d3|🌠 El cielo de hoy caduca a medianoche|Después queda en el Archivo, pero recién salido sabe mejor.|🌠 Today's sky changes at midnight|After that it goes to the Archive, but fresh is better.|🌠 O céu de hoje muda à meia-noite|Depois vai para o Arquivo, mas fresquinho é melhor.|🌠 Le ciel du jour change à minuit|Ensuite il file aux Archives, mais tout frais, c'est mieux.
"""

    /** Mapa estelar del jugador: faltan {n} estrellas para completar {c}. */
    const val MAP = """
g1|🗺 A {n} estrellas de completar {c}|Tu mapa estelar te espera donde lo dejaste.|🗺 {n} stars away from completing {c}|Your star map is right where you left it.|🗺 Faltam {n} estrelas para completar: {c}|Seu mapa estelar espera onde você parou.|🗺 Plus que {n} étoiles pour compléter : {c}|Ta carte du ciel t'attend là où tu l'as laissée.
g2|🧩 {c} está a medio dibujar|Le faltan {n} estrellas en tu mapa. Resuelve un cielo y enciende la siguiente.|🧩 {c} is only half drawn|It needs {n} more stars on your map. Solve a sky and light the next one.|🧩 Desenho pela metade: {c}|Faltam {n} estrelas no seu mapa. Resolva um céu e acenda a próxima.|🧩 Dessin inachevé : {c}|Il manque {n} étoiles sur ta carte. Résous un ciel et allume la suivante.
"""

    /** Hace {n} días que no juega. */
    const val AWAY = """
w1|🥺 Las estrellas preguntan por ti|Hace {n} días que nadie las pone en su sitio.|🥺 The stars are asking about you|It's been {n} days since anyone put them in place.|🥺 As estrelas perguntam por você|Faz {n} dias que ninguém as põe no lugar.|🥺 Les étoiles demandent de tes nouvelles|Ça fait {n} jours que personne ne les a remises à leur place.
w2|🌌 El cielo te guardó el asiento|{n} días después, sigue en primera fila. ¿Vuelves?|🌌 The sky saved your seat|{n} days later, it's still front row. Coming back?|🌌 O céu guardou seu lugar|{n} dias depois, continua na primeira fila. Você volta?|🌌 Le ciel t'a gardé une place|{n} jours plus tard, toujours au premier rang. Tu reviens ?
"""

    /** Con su nombre de jugador: {u}. */
    const val NAME = """
u1|🌟 {u}, una estrella lleva tu nombre|Bueno, todavía no. Pero hay varias esperando que las enciendas.|🌟 {u}, there's a star with your name on it|Well, not yet. But several are waiting for you to light them.|🌟 {u}, uma estrela tem o seu nome|Bom, ainda não. Mas várias esperam que você as acenda.|🌟 {u}, une étoile porte ton nom|Enfin, pas encore. Mais plusieurs attendent que tu les allumes.
u2|📡 Llamando a {u}|Aquí el cielo. Tenemos estrellas sin colocar y pensamos en ti.|📡 Calling {u}|This is the sky. We have stars to place and we thought of you.|📡 Chamando {u}|Aqui é o céu. Temos estrelas para colocar e pensamos em você.|📡 Appel pour {u}|Ici le ciel. On a des étoiles à placer et on a pensé à toi.
u3|🎩 {u}, su mesa está lista|Vista al cielo, menú de constelaciones y servicio de estrellas.|🎩 {u}, your table is ready|Sky view, constellation menu, star service.|🎩 {u}, sua mesa está pronta|Vista para o céu, menu de constelações e serviço de estrelas.|🎩 {u}, ta table est prête|Vue sur le ciel, menu de constellations et service étoilé.
"""
}
