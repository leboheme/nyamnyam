# Nyam Nyam — Dirección técnica del remake

> **Migración arquitectónica activa:** las descripciones de entidades y servicios del prototipo en este documento son referencia de comportamiento, no requisitos de compatibilidad. El inventario, el estado real y el plan de sustitución por actores viven únicamente en [JSON_RUNTIME_MIGRATION.md](JSON_RUNTIME_MIGRATION.md). El contenido de rooms se conserva; no deben conectarse cuerpos del prototipo con actores para mantener sus funciones durante la migración.

Fuente de verdad de la **dirección arquitectónica orientativa y la autoría de contenido**, no de las reglas de producto ni del alcance inmediato. Consultar [GAME_DESIGN.md](GAME_DESIGN.md), [PROTOTYPE.md](PROTOTYPE.md) e [IDEAS.md](IDEAS.md) para esos ámbitos.

Destino: web jugable en móvil, con desktop como entorno de desarrollo. Mantener el flujo TMX legacy como comparación mientras el flujo de rooms JSON evoluciona. El contrato describe el runtime JSON actual; las comprobaciones manuales y pendientes pertenecen a PROTOTYPE.md. El diagrama objetivo sigue siendo orientativo. Verificar el código antes de modificarlo.

La referencia de escala y las convenciones de producción de arte viven en [ART_GUIDE.md](ART_GUIDE.md). Sus tamaños de canvas no cambian automáticamente las dimensiones lógicas ni las colisiones.

El plan para sustituir los residentes heredados por objetos propios del runtime JSON está en [JSON_RUNTIME_MIGRATION.md](JSON_RUNTIME_MIGRATION.md); este documento sigue describiendo el contrato implementado.

## Rooms compuestas — evolución implementada

Las reglas y medidas pertenecen a [P6](GAME_DESIGN.md#p6--runs-áreas-y-generación); la secuencia de validación, a [PROTOTYPE.md](PROTOTYPE.md#objetivo-actual--movilidad-y-terreno). Los primeros incrementos que siguen describen la evolución histórica hacia el contrato actual. El comando `split`, sus composiciones JSON y sus clases de carga se han retirado; las referencias a ellos en esta historia describen pruebas anteriores, no funcionalidad disponible. «Área» designa ahora el recinto de simulación dentro de una room, no el antiguo conjunto procedural de salas.

### Primer incremento implementado — una sola área

`RunRuntime` coordina teclado, cámara, viewport y render compartido; ya no implementa `GameplayContext`. `AreaRuntime` implementa ese contexto y posee geometría, entidades, física, combate, drops, supervivencia, focos, emisores y navegación locales. Recibe la salud compartida y la colocación actual, sin consultar `RunState` para resolver su geometría. Los servicios y residentes que dependían del runtime concreto usan ahora el contexto de área. Las ramas JSON de proyectiles reconocen ese nuevo contexto; legacy conserva su ruta.

En aquel primer incremento el comportamiento seguía siendo de una sola área con protagonista, usando la configuración y persistencia anteriores. No hay aún composición de dos piezas, transferencia de protagonista, simulación sin protagonista ni registro persistente de recompensas. La separación no implica que esos casos estén soportados. `core:compileJava` pasa; la regresión jugable está pendiente.

### Segundo incremento implementado — composición fija de depuración

En este incremento histórico, `split` sustituía temporalmente la simulación visible por dos `AreaRuntime`, con protagonista únicamente en la inferior. Las piezas independientes son `art_files/stages/rooms/experiments/lower.tmx` y `upper.tmx`, conservadas como fuentes de diseño; sus JSON experimentales ya no se distribuyen en assets. No tienen footprint ni conectores y no alteran el catálogo de mundo ni la room 7.

Ambas simulaciones se actualizan; la mitad sin protagonista no procesa recogidas ni percepción de Nyam. En derrota se evita actualizar un protagonista inexistente. La misma cámara y los renderers compartidos dibujan coordenadas locales: la pieza superior se desplaza doce tiles, compartiendo su borde inferior con el superior de la pieza inferior. Los límites se dibujan con la apariencia asignada a SOLID, provisionalmente la misma del terreno. Son contención implícita, no material añadido al TMX.

Es una prueba fija, no el formato definitivo de composición. Se deshabilitan navegación y guardado sobre el placement original mientras está activa, para no guardar los residentes experimentales en otra sala. Reiniciar o recargar una stage abandona el experimento. Los accesos múltiples siguen pendientes. Los siguientes incrementos incorporan cruce y reentrada de depuración. Las especies legacy que exigen un objetivo local no se incluyen en estas piezas; el soporte sin protagonista se comprueba aquí con el bestiario JSON actual.

### Tercer incremento implementado — cruce entre áreas

Las piezas de 18×11 aceptan cero o una boca en `portals`, usando la nomenclatura cardinal existente. El compilador y el loader rechazan varias bocas en una pieza pequeña; su boca única queda sin destino e inactiva hasta que la composición encuentra otra. Las parejas de portales en geometrías existentes conservan su validación y comportamiento. En `split`, las dos piezas se enlazan en ambos sentidos y deben tener bocas de igual longitud.

`RoomPortalService` reutiliza entrada parcial, marco, cruce del centro y proyección de velocidad; para una conexión entre contextos consulta el terreno del destino y admite únicamente `MainAvatar`. El cruce pendiente guarda la velocidad normal y se completa después de actualizar ambas simulaciones. `AreaRuntime` retira la misma instancia de su mundo, cambia su contexto y la entrega al destino. No reinicia estado, salud ni temporizadores y no actualiza a Nyam dos veces en el frame. Los demás residentes permanecen en su área. El render de entrada usa también el desplazamiento de presentación para calcular el scissor de la mitad superior.

El ejemplo conecta el lateral izquierdo inferior con el lateral derecho superior, en sus corredores bajos. Los comandos de drops y combate se dirigen al área que contiene al protagonista. No hay todavía un archivo de composición general ni navegación exterior del experimento. Build completo correcto; el usuario validó exploratoriamente el cruce tras corregir la aproximación al marco apoyado en el suelo. Esa aproximación resuelve primero el apoyo tangencial del marco, evitando que la gravedad rechace la entrada antes de tocar el plano.

### Cuarto incremento implementado — reentrada y recompensas únicas

Repetir `split` guarda los residentes de ambas áreas y reconstruye sus runtimes usando las mismas colocaciones y layouts. `RoomInstance` conserva el material y la resolución del combate; los encuentros pendientes reconstruyen sus enemigos y eliminan almas, proyectiles y burbujas transitorias. El cambio interno por portal no activa este reinicio. La prueba vuelve a colocar a Nyam en el acceso inicial inferior y conserva su salud.

Cada enemigo cargado de layout recibe su índice de spawn, reiniciado a -1 por `Enemy.init()` para no heredar identidad al reutilizar el pool. La colocación conserva un `IntSet` de evaluaciones de recompensa; `RunDropService` registra el spawn antes de sortear, incluso si no cae nada. La separación del alma conserva la instancia y su índice. El registro sobrevive a snapshots de residentes y recogidas, y pertenece a cada colocación, sin mezclar dos usos de una pieza. Los enemigos dinámicos sin índice mantienen su comportamiento previo; aún no se define persistencia de sus recompensas.

El mecanismo también protege los spawns de layout al reentrar en una room de la navegación existente. En la composición fija, los placements se conservan solo durante el experimento: `stage` y `restart` lo descartan. Esto aún no integra la composición con el mapa ni implica guardado a disco. `core:compileJava` pasa; validación jugable de reentrada pendiente.

### Quinto incremento implementado — colocación compuesta y puertas por área

`PlacedRoom` representa la casilla y contiene una o dos `PlacedArea`. Estas poseen geometría, desplazamiento de presentación, residentes, evaluaciones de recompensa y enlaces de sus propias puertas; los datos no se duplican en la room. Los métodos primarios de geometría/enlaces de `PlacedRoom` se conservan como compatibilidad del generador anterior, que sigue creando una sola área por colocación. No se ha ampliado su algoritmo ni su catálogo.

`RunRuntime` crea y actualiza un runtime por área colocada y comparte cámara y render. Guarda todas las áreas al cambiar de room. `RoomLink` identifica room y área de llegada además del slot local, y `GameScreen` resuelve el punto de entrada sobre esa geometría. `RoomNavigation` y `NavigationCollisionWorld` consultan los enlaces y el combate de `PlacedArea`; la apertura de una mitad no depende de la otra. Los huecos laterales conservan el paso de medio cuerpo antes de la transición. El renderer omite los tiles de borde en puertas declaradas; el overlay provisional rellena las cerradas y deja abiertas las enlazadas y resueltas.

Las piezas de 18×11 pueden declarar `W0` y `E0` en `connectors` sin footprint modular propio. El compilador reutiliza la validación de huecos laterales de tres tiles, alineados, despejados y orientados al perímetro. Norte/sur en piezas pequeñas siguen fuera de esta prueba. El límite de dos accesos por lateral de la composición deriva de sus dos áreas, cada una con un slot local por lado; no requiere renombrar sus puertas a W1/E1.

`RunFactory.createSplitPreview()` construye provisionalmente dos rooms compuestas reutilizando los dos archivos independientes, con estados separados por colocación. Enlaza las dos mitades derechas de la primera con las izquierdas de la segunda. El comando `split` crea ese recorrido fijo y, si ya está cargado, guarda y reconstruye la casilla actual. Los portales internos se han movido al techo inferior y suelo superior para evitar solaparlos con las puertas. El minimapa dibuja cada composición como una casilla con un color por área y división discontinua, y marca los accesos por mitad. La room actual usa dorado abajo y naranja arriba; las demás usan la paleta de depuración.

En ese incremento la selección procedural de piezas todavía no existía y el recorrido de prueba repetía las geometrías y población en ambas casillas. El siguiente apartado define el archivo de composición editable. `stage`/`restart` abandonan este recorrido. La persistencia sí se ejercita ahora mediante transiciones reales de puerta entre sus dos rooms. Build completo correcto; el usuario valida exploratoriamente puertas, transiciones y minimapa.

### Composición declarada como contenido

**Referencia fija para `split`, no catálogo del generador:** `assets/data/room-compositions/<nombre>.json` referencia las piezas compiladas mediante `areas`. Cada entrada es un objeto con `piece` (ruta relativa a `assets/data/rooms/`, sin extensión) y `layout` opcional (nombre del layer de contenido). Una entrada representa un área grande de 18×23; dos entradas representan áreas pequeñas de 18×11, ordenadas de abajo arriba. El archivo no copia geometría, layouts, medidas, offsets ni theme: esos datos pertenecen a las piezas, al formato estándar y al mundo respectivamente. Cada colocación carga instancias independientes, incluso si reutiliza el mismo archivo.

La composición experimental anterior y sus JSON `lower/upper` se han retirado de assets; los TMX permanecen como referencia de diseño. El recorrido vigente de `split` utiliza únicamente las composiciones de `world_01`. `RoomCompositionLoader` valida cantidad, rutas, dimensiones, escala común y longitud compatible cuando ambas piezas declaran boca. Dos piezas sin pareja completa no activan conexión interna.

`createSplitPreview()` conserva un recorrido fijo. La generación con seed ya no consume esos archivos ni sus parejas: selecciona áreas independientes del pool de mundo, según el contrato más abajo. No hay todavía un editor de composiciones. El layout nombrado se resuelve mediante `RoomLoader.load(path, layoutName)`; si falta o su nombre está duplicado, se rechaza el contenido. Omitirlo mantiene la selección del primer layout para los consumidores existentes. La selección queda fijada al crear la instancia y se conserva al reentrar, sin interferir con el registro de recompensas por spawn.

### Primer catálogo de áreas pequeñas para revisión

Las cuatro piezas nuevas están en `art_files/stages/rooms/world_01/1x1/`: `shelves.tmx`, `islands.tmx`, `steps.tmx` y `pockets.tmx`. Sus materiales y dos layers `content/0` y `content/1` se compilan individualmente con `make compile-world WORLD=world_01 FORCE=1`. El layout 1 está oculto inicialmente en Tiled para no superponer las poblaciones; esa visibilidad de edición no impide compilarlo. Cada mapa conserva el motivo de diseño y el stage de inspiración en sus propiedades. Los archivos anteriores de experimentación y de world_01 permanecen como referencia.

Las composiciones `world_01/shelves_islands_0`, `world_01/steps_pockets_0`, `world_01/shelves_islands_1` y `world_01/steps_pockets_1` aportan las cuatro casillas divididas del recorrido de revisión. La incorporación de la galería y sus enlaces se describe en el siguiente apartado. Las dos últimas repiten geometrías con la otra población, sin duplicar los TMX. Cada composición elige explícitamente el layout de cada pieza. Las áreas de abajo tienen una boca en el techo y las de arriba una en el suelo; `steps` incluye un emisor `Bubble_Empty_North` como apoyo de movilidad. No hay población ni selección aleatoria nuevas.

Las ocho poblaciones usan únicamente el bestiario JSON provisional y colocan a los enemigos apoyados en suelo o plataformas. Se han comprobado los archivos y las llegadas de los conectores sin lanzar el juego; el interés de los encuentros, saltos y resolubilidad requieren revisión manual. Los siguientes apartados incorporan el área grande y las composiciones sin conexión interna o sin puertas exteriores.

### Área grande y conexiones a distintas alturas

`art_files/stages/rooms/world_01/1x2/gallery.tmx` define una pieza grande de 18×23 con dos poblaciones. Las composiciones `world_01/gallery_0` y `world_01/gallery_1` seleccionan cada layout sobre instancias independientes. Tiene plataformas escalonadas y apoyos para llegar a los accesos superiores; no incluye portales internos. Compilación: `make compile-world WORLD=world_01 FORCE=1`.

En piezas de 18×23 sin footprint legacy, `W0/E0` y `W1/E1` son slots locales ordenados de abajo arriba en cada lateral, no aristas de módulos diferentes. Pueden omitirse slots. `N0/S0` conservan el acceso frontal rectangular de 2×3 tiles existente; su detección sigue siendo el cruce horizontal del centro, no un agujero físico en techo/suelo. El compilador valida huecos despejados, perímetro, alineación, no solapamiento y orden de slots laterales. El loader acepta esta numeración local sin alterar el contrato de las plantillas legacy con footprint explícito. El minimapa conserva una única área de color para la galería y separa las marcas de sus dos puertas laterales.

El tramo de revisión de la galería conserva la fila shelves/islands 0, gallery 0, steps/pockets 0, shelves/islands 1 y steps/pockets 1; gallery 1 queda encima de gallery 0. En el recorrido actual, la mitad inferior de shelves/islands 0 enlaza con `W0` de gallery 0 y la superior con `W1`; `E0` de gallery 0 lleva a la mitad inferior de steps/pockets y `E1` a la superior. La prueba anterior usaba esos enlaces cruzados; se han alineado por petición del usuario, sin restringir la capacidad de enlazar alturas distintas. `N0` de gallery 0 enlaza con `S0` de gallery 1. Los demás enlaces laterales conservan su mitad; las puertas disponibles sin enlace siguen cerradas.

La resolución del combate de gallery es única para toda esa área y gobierna todas sus puertas. No hay selección procedural ni inferencia de enlaces por altura. El build completo pasa y la inspección de datos confirma seis accesos y llegadas despejadas, incluidos los enlaces norte/sur. La sala fue validada exploratoriamente; la corrección posterior del recorrido y la reentrada de puertas necesitan comprobación jugable.

### Room dividida sin conexión interna

`world_01/1x1/terraces.tmx` añade una pieza de 18×11 sin bocas de portal, con dos poblaciones. La composición `world_01/terraces_separate` la instancia abajo con el layout 0 y arriba con el 1. Las dos áreas conservan sus puertas, combate y persistencia independientes; no se añade una excepción física ni una opción que desactive portales declarados. El comportamiento deriva de la ausencia de bocas en los datos.

Esta composición queda a la izquierda de shelves/islands 0 en `split`, precedida ahora por la zona opcional descrita más abajo. Sus dos puertas derechas enlazan con las mitades correspondientes de shelves/islands 0. Para cambiar de mitad se sale hacia esa vecina, se cruza su portal interno y se vuelve por la otra puerta izquierda. Las puertas izquierdas de terraces quedan sin enlace y cerradas. El recorrido de revisión conserva ese tramo y gallery 1 encima de gallery 0; el siguiente caso añade una casilla opcional al inicio.

La pieza se compila con `make compile-room`. Los archivos anteriores permanecen sin cambios. Build completo y llegadas inspeccionadas correctos; circulación y regresión de persistencia pendientes de prueba jugable.

### Llegada fuera de las puertas y reentrada inmediata

`RoomNavigation` ya no conserva `entrySlot` ni obliga a abandonar un radio de llegada antes de volver a detectar la puerta. `RoomEntryResolver` coloca todo el cuerpo al lado interior de la boca lateral; la condición de cruce por el centro basta para evitar retornos automáticos. En puertas frontales N/S, la llegada queda a un lado del rectángulo completo, preferentemente con apoyo, y con el cuerpo despejado de terreno. Se conserva la posibilidad de llegada aérea que ya existía para esos accesos si no hay apoyo lateral. El apoyo superior de gallery se ha ensanchado para admitir esa llegada sin caída.

El bloqueo de reentrada se elimina por geometría de llegada, sin cooldown, movimiento forzado ni excepción de input. El build completo y la inspección de llegadas pasan; pendiente de validar ida/vuelta en juego, incluidas puertas frontales.

### Área opcional sin puertas exteriores

`world_01/1x1/walkers.tmx` conserva la geometría de la antigua Alcove: pieza pequeña sin capa `connectors`, con una boca en el suelo. Sus dos layouts contienen solo Walkers sobre la plataforma central, sin comida; sirven para probar merodeo, huida y reacción al quedar acorralados. El mundo compilado se actualiza con `make compile-world WORLD=world_01 FORCE=1`.

Esta composición es la primera casilla de `split`: únicamente la puerta derecha de Steps enlaza con la mitad inferior de terraces_separate. El resto del recorrido conserva sus enlaces. La zona superior se visita y abandona solo por el portal interno, sin que su combate bloquee la salida exterior de Steps. No hay cambio de física, de persistencia ni de reglas de apertura: el caso surge de los conectores declarados y de los estados de combate por área.

La manzana es comida existente sin efecto, disponible desde el comienzo, no una recompensa nueva bloqueada por resolver el encuentro. Su recogida y los drops usan la persistencia actual; al abandonar la room se reconstruyen los encuentros pendientes, sin reponer comida recogida ni volver a sortear recompensas evaluadas. El recorrido tiene siete casillas en fila y gallery 1 encima de gallery 0. Build completo y llegadas inspeccionadas correctos; validación jugable pendiente.

### Validación topológica por áreas

`FloorConnectivityValidator.validate(floor, entryRoom, entryArea)` comprueba el recorrido antes de crear sistemas vivos. Cada área colocada es un nodo distinto, incluso cuando comparte pantalla con otra. Las puertas enlazadas crean aristas entre áreas de rooms diferentes; dentro de una room solo hay arista si ambas piezas pequeñas ofrecen bocas compatibles. `PlacedRoom.hasInternalPortalConnection()` comparte esa condición con `RunRuntime`, evitando que el validador y la simulación interpreten de forma distinta una composición. Una boca huérfana no conecta nada, y los portales de una pieza grande no crean un área adicional.

La validación revisa puertas de origen y destino, índices de destino, lados opuestos y reciprocidad de cada enlace, sin exigir igualdad de altura ni de slot. Recorre después las áreas desde la entrada indicada e informa de todas las inaccesibles con room, ruta de composición y área, usando índices desde cero. Las áreas opcionales deben ser alcanzables aunque el jugador pueda decidir no visitarlas. El cierre temporal por combate no elimina una conexión potencial del recorrido.

La comprobación se aplica a `createSplitPreview()` y a cada candidato completo del generador nuevo, después de establecer sus enlaces. El recorrido actual tiene ocho rooms y catorce áreas alcanzables. Se usan arrays temporales para recorrer los enlaces existentes; no se conserva otra copia del grafo ni se trabaja cada frame. El generador anterior no se modifica en esta iteración.

Esto valida conectividad topológica, no caminos físicos dentro de un área, saltos, colocación de enemigos, clearance de bocas ni resolución de combate. El validador no decide emparejamientos ni selecciona composiciones; el generador usa su resultado para aceptar o rechazar un candidato. `core:compileJava` pasa y la inspección de datos carga el recorrido completo con la validación activada, sin lanzar el juego.

### Motivo de la separación

La revisión inicial detectó que `RunRuntime` reunía geometría, entidades y gameplay con cámara, input y recursos de pantalla. La separación permitió simular dos recintos sin duplicar al protagonista ni mezclar sus físicas. Las referencias técnicas primarias de una sola área se mantienen para el generador antiguo retirado; no determinan el formato del nuevo recorrido. Las especies JSON actuales admiten un área sin protagonista local; las especies legacy que asumen siempre un objetivo no se incorporan por ello automáticamente al nuevo bestiario.

## Arquitectura objetivo (borrador)

Este dibujo expresa una dirección para experimentar, no un contrato que haya que implementar literalmente. La idea es que Tiled siga siendo una herramienta de edición y que el runtime use datos propios sin cargar TMX.

```mermaid
flowchart TD
    subgraph Authoring["Autoría"]
        Tiled["Tiled: room.tmx"] --> Compiler["Compilador de contenido"]
        Compiler --> RoomJson["RoomConfig JSON"]
        RunJson["RunConfig JSON<br/>floors, pools y pesos"]
    end

    subgraph Runtime["Runtime"]
        Loader["Loaders LibGDX Json"]
        RoomJson --> Loader
        RunJson --> Loader
        Loader --> Configs["Configuración tipada<br/>RoomConfig + RunConfig"]
        Configs --> Factory["RunFactory<br/>selección reproducible con seed"]
        Factory --> RunState["RunState"]
        RunState --> FloorState["FloorState<br/>salas y conexiones"]
        FloorState --> Room["RoomInstance<br/>material mutable y colisión cacheada<br/>layout y estado local"]
        Room --> Actors["Entidades de la sala<br/>Layouts de enemigos"]

        Wrapper["GameWrapper<br/>coordinador"] --> RunState
        Wrapper --> Systems["Sistemas de gameplay<br/>movimiento, combate, spawns y transiciones"]
        Systems --> Room
        Systems --> Actors
        Renderer["Renderers"] --> Room
        Renderer --> Actors
        Status["GameStatus<br/>estado legacy durante la migración"] --> Wrapper
    end
```

### Responsabilidades orientativas

- `RoomConfig` describe geometría, materiales, propiedades de sala y alternativas de layout. Cada layout combina enemigos y comidas.
- `RunConfig` describe floors, candidatos de salas, pesos de selección, pools de contenido y temas visuales.
- Los loaders convierten los JSON en datos Java tipados. Los enums representan conceptos cerrados del juego, como materiales, enemigos, comidas y tipos de conexión. Los nombres de archivo localizan contenido editable.
- `RunFactory` crea una run con una semilla. Las selecciones usan el mismo generador aleatorio para poder reproducir una run durante depuración.
- `RunState` conserva el estado que cambia durante la partida: semilla, floor actual, conexiones y sala activa.
- `RoomInstance` copia solo los datos que necesita para jugar. Conserva la cuadrícula mutable, la colisión derivada y el estado local; no guarda el `RoomConfig` original.
- `GameWrapper` coordina sistemas y render, mientras el estado de la run y de la sala vive en sus propios objetos.

`GameStatus` conserva responsabilidades legacy. Su encaje con los nuevos recursos y `RunState` debe revisarse al implementar cada incremento; no trasladar sus reglas antiguas como requisitos del remake.

En el TMX de una room, la capa `room` define el material. El grupo `content` contiene un object layer por alternativa de layout; los objetos con nombre de enum (`BOOF`, `FRUIT_APPLE`, etc.) se convierten a spawns tipados. Los objetos se alinean a la cuadrícula y usan coordenadas de tiles desde la esquina inferior izquierda en el JSON. Las imágenes de tileset son solo previews de Tiled: `make compile-world WORLD=world_01 FORCE=1` genera el paquete de runtime sin referencias a esas imágenes. `art_files/stages/rooms/everything.tmx` conserva el laboratorio independiente de funcionalidades; no se incluye en el mundo.

### Autoría modular — contrato inicial de huellas y conectores

**Contrato histórico fuera de la generación vigente:** este apartado conserva las plantillas multimódulo anteriores. El formato vigente de generación está en [catálogos](#catálogos-de-mundo-y-compilación); no usa esas huellas ni sus máscaras.

El área usa una cuadrícula **lógica**: cada sala declara su huella como módulos locales conexos y conectores disponibles en aristas exteriores, identificados por módulo local y dirección cardinal. Una sala 2×2 puede ofrecer dos conectores oeste; el generador puede enlazarlos a dos salas distintas. El enlace usa vecindad modular y direcciones opuestas; **no compara filas, columnas ni píxeles** entre las dos puertas. Así, `E0` puede enlazar con `W1` aunque estén a alturas distintas. Solo la sala activa se carga y simula; la transición entra por la geometría del conector de destino.

Cada módulo lógico tiene una superficie estándar de 20×25 tiles de mundo. El margen exterior de un tile sigue implícito, así que una huella de `ancho×alto` módulos usa un TMX de `(20×ancho−2) × (25×alto−2)` tiles editables. La plantilla histórica 1×1 mide 18×23; el laboratorio `everything.tmx` mide 38×48; las salas mayores conservan la misma escala y `GameplayCamera` las sigue con el FitViewport de referencia.

El contrato inicial toma de Isaac **forma + slots disponibles + enlaces elegidos**, sin copiar su orden de numeración. El TMX declara la huella en la propiedad de mapa `footprint`, por ejemplo `0,0;1,0;0,1` para una L. Son coordenadas enteras no negativas de módulos locales, con origen en la esquina inferior izquierda; la huella debe empezar en `x=0,y=0` y ser conexa. El compilador acepta nombres de room alfanuméricos, además de `7`, sin rotar TMX. Las rooms anteriores sin `footprint`, como la 7, se cargan como una huella lógica 1×1 sin conectores.

La capa de objetos `connectors` contiene, por cada acceso **disponible**, un objeto de tipo `door` llamado `W0`, `E1`, `N0`, etc. `W/E` son líneas verticales sin grosor de 3 tiles de alto; `N/S` son rectángulos de 2×3 tiles. En las puertas frontales, el portal plano central de 0×3 es una interpretación futura del rectángulo; no se dibuja un segundo objeto. No hay puntos `arrival`: la entrada y la salida usan el propio conector. El objeto de puerta **fija su posición física en Tiled**: el compilador conserva y valida su geometría y su módulo, sin imponerle una fila o columna interior. El índice se calcula entre **todas** las aristas lógicas exteriores de esa dirección, aunque la plantilla no ofrezca todas: `W/E` de abajo arriba y `N/S` de izquierda a derecha. El orden físico de las puertas no tiene que coincidir con esos índices.

La línea lateral o el borde exterior del rectángulo frontal toca el perímetro físico de su módulo, incluso en el entrante de una L. El exterior debe pertenecer a un módulo ausente o estar fuera del TMX; el paso interior debe pertenecer al módulo del slot y estar libre de exclusiones y material. Tiled usa origen superior izquierdo; el compilador exporta rectángulos/líneas en píxeles desde el origen inferior izquierdo. La transición usa la geometría del conector de destino, sin intentar alinear físicamente las dos rooms.

Cada módulo ocupado aporta su superficie al recinto. Una capa de objetos opcional `exclusions` puede contener rectángulos alineados a la cuadrícula de 16 px, cada uno dentro de **un solo módulo ocupado**, para recortar franjas o regiones irregulares. Los objetos pueden tener un nombre descriptivo, pero no necesitan un tipo ni propiedades. El módulo ausente de una L queda fuera automáticamente y no requiere un objeto `void`. El compilador combina estas áreas en `playableCells`: `1` indica pertenencia al recinto, incluso si la celda contiene suelo; `0` indica exterior o exclusión. Las exclusiones no pueden cubrir material ni puertas, no cambian la huella lógica ni los slots, no son tiles `SOLID` y no pueden destruirse. Los objetos `room` siguen definiendo el terreno por separado. `RoomInstance` carga el área; la contención usa `playableCells`, mientras los enlaces y las transiciones pertenecen a navegación.

Para el primer recorrido sin combate hay plantillas en `art_files/stages/rooms/prototype_v1/nav_*.tmx`, cuyos JSON compilados se han retirado de assets: `nav_1x1` (18×23), `nav_1x2` (18×48), `nav_2x1` (38×23), `nav_2x2` (38×48) y `nav_l_gap_bl`, `nav_l_gap_br`, `nav_l_gap_tl`, `nav_l_gap_tr` (38×48; el sufijo indica el **módulo ausente**). Las cuatro L ofrecen slots en su entrante. `nav_l_gap_tr` añade una muesca de exclusión de 2×4 tiles en el borde izquierdo del módulo inferior izquierdo; sirve como ejemplo de máscara local, independiente del módulo superior derecho ausente.

`nav_1x1_corridor.tmx` es otro ejemplo: `footprint=0,0` conserva el módulo lógico 1×1, pero dos rectángulos `upper_exclusion` y `lower_exclusion` en `exclusions` dejan únicamente las filas 15–18 del TMX como área jugable. La fila 18 contiene suelo; `W0` y `E0` son los únicos conectores. Para modificar el pasillo en Tiled, cambia esos rectángulos y los tiles de suelo manteniendo libre el paso de tres tiles de alto junto a cada puerta. Ninguna plantilla contiene enemigos, comidas o loot. Recorrido, salto, contención y transiciones requieren validación manual cuando el runtime aplique los límites y abra los enlaces.

### Portales internos — autoría y runtime

La capa opcional de objetos `portals` contiene líneas de dos puntos, de tipo `portal`, sin rotación y alineadas a la cuadrícula. El nombre expresa orientación de salida y pertenencia a una pareja: `N0`, `S0`, `E1`, `W1`, etc. La letra `N/S/E/W` señala hacia fuera; el número agrupa exactamente dos bocas y no establece orden ni identidad individual. Se permiten nombres repetidos: dos `N0` forman una pareja con igual orientación. Los ceros iniciales no crean una pareja distinta (`N00` pertenece a la pareja `0`). `N/S` requieren segmentos horizontales; `E/W`, verticales. No hay propiedades `pair`, `direction` ni modos de entrada/salida en el TMX. El compilador exige parejas de igual longitud y valida nombres, geometría y orientación; omitir la capa conserva el comportamiento anterior.

El compilador traduce el nombre a los campos tipados del JSON: `portals` contiene `pair`, `x`, `y`, `length`, `direction` (`UP/DOWN/LEFT/RIGHT`). Las posiciones son píxeles del interior con origen inferior izquierdo; `RoomLoader` añade el margen implícito y conecta las bocas en `RoomInstance`. No se incorporan imágenes ni referencias de Tiled al runtime.

`RoomPortalService` inicia el tránsito antes de que la colisión consuma el movimiento. Valida el recorrido hasta la boca y la ocupación completa del destino mediante `BubbleTerrain`. Durante la entrada consume el desplazamiento solicitado por la física en cada frame, incluida la gravedad, y permite retroceder. La porción visible sigue comprobándose contra el terreno; el resto ocupa el interior del portal. Los laterales de la boca limitan el desplazamiento tangencial con un ajuste exacto al marco; la tolerancia de ocupación no puede dejar los pies por debajo de ese apoyo al volver a la física normal. Cada subpaso comprueba si el centro del cuerpo ha cruzado el plano de entrada; en ese momento `transfer()` proyecta la velocidad efectiva sobre la normal de entrada y multiplica ese escalar por la normal de salida, descartando la componente tangencial. Coloca el cuerpo entero en la posición libre validada del destino, actualiza `previousPosition` para no interpretar el traslado como un barrido físico y retira el tránsito inmediatamente. No hay fase de salida, actualización autónoma del servicio ni suspensión de física, input, IA o temporizadores en destino. El apoyo de las bocas horizontales comparte `GameWrapperAssistant.FLOOR_SUPPORT_INSET` con el suelo ordinario, conservando el requisito de que el cuerpo pueda caber. Las entidades conservan su instancia y estado; el render se recorta al semiplano visible de la boca mediante el viewport real, también para una burbuja con cautivo o drops dibujados con shapes. Las reglas jugables pertenecen a [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala).

Avatares/burbujas, proyectiles y objetos físicos consultan el servicio. Los vuelos iniciales de drops y cuerpos rematados permanecen fuera del tránsito por portales hasta aterrizar. Las entidades pooled cancelan su tránsito al liberarse. Antes de guardar los residentes de una room se sitúan en el lado accesible de su boca actual para no persistir coordenadas fuera del recinto. Si el terreno cambia y bloquea el destino durante una entrada, no se permite completar el cruce; la entidad puede retroceder.

El laboratorio `everything.tmx` contiene dos parejas de prueba: `N0` en una plataforma interior con `S0` en el borde superior, y `N1` en el borde inferior con `E1` en el lateral izquierdo. El overlay naranja/azul y sus flechas son provisionales.

### Movimiento propio e inercia compartida

`CollisionBody.getMotion()` expone el componente común `BodyMotion` para los cuerpos JSON: entidades, pickups y drops en vuelo. `velocity` sigue siendo la velocidad efectiva que leen cámara, contactos y estados. Los controles, estados de IA y el guiado de burbujas escriben su movimiento propio mediante `setMovementX/Y`, sin sobrescribir la inercia. FOLL conserva su trayectoria directa pero, en JSON, la expresa como movimiento físico desde su posición actual hacia el destino; el legacy mantiene su recorrido anterior.

`BodyMotion.addImpulse` añade inercia y la misma variación a la velocidad efectiva. `inheritVelocity` sustituye la inercia por el vector de salida calculado en `transfer()`, sin sumarlo de nuevo. `Entity.dampOwnVelocity` excluye temporalmente la inercia del frenado específico de cada comportamiento. `contactTiles` cancela la componente bloqueada y `finishStep` aplica `TILE_INERTIA_FRICTION` a la tangencial solo cuando hubo contacto con terreno, marco o contención. Pulsar en contra o tocar otra entidad no aplica roce de terreno. En ese prototipo, `BodyMotion.stopVertical()` anulaba la velocidad efectiva y la inercia vertical sin tocar la horizontal. Las reglas actuales de contacto con burbujas están en el [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

`BodyMotion.accelerateVertical()` aplica la aceleración vertical efectiva y consume primero la inercia de sentido opuesto. La locomoción compartida y los cuerpos libres usan esta operación, incluida la gravedad tras salir hacia arriba. `ROOM_TERMINAL_FALL_SPEED` limita la caída propia, no la inercia, en la locomoción compartida y los cuerpos libres; los límites de subida propios se conservan. Los valores de terminal y roce pertenecen a `PrototypeBalance`; las reglas jugables están en [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala). Los residentes guardan también sus componentes de inercia; esta se transfiere al materializar un drop y al cambiar el cuerpo físico entre enemigo y burbuja. No hay todavía zonas de viento ni autoría de fuerzas ambientales.

### Catálogos de mundo y compilación

Los TMX de diseño siguen separados en `art_files/stages/rooms/world_01/1x1/` (áreas pequeñas) y `1x2/` (grandes). En estos nombres, 1×1 significa 18×11 y 1×2 significa 18×23: son unidades de área, no las antiguas huellas de casillas del mapa.

`make compile-room` recompila todos los mundos de las carpetas `world_*`, sin argumentos, y reemplaza sus paquetes JSON en `assets/data/worlds/`. Descubre los TMX de `1x1/` y `1x2/` y sus subcarpetas, ordena las rutas y valida todos los mundos en memoria antes de escribir; si una pieza falla, no reemplaza ningún paquete. Las imágenes/tilesets son solo previews de autoría. Para compilar solo un mundo se conserva `make compile-world WORLD=world_01 FORCE=1`; sin `FORCE` ese target rechaza sobrescrituras. El script `tools/compile_stage.py` sigue disponible para laboratorios individuales fuera de los mundos.

El archivo declara `format: "nyam-world"`, `version: 1`, `theme: "STATIC_TILES"` y `areas`: un objeto cuyas claves son nombres locales como `1x1/shelves` y cuyos valores contienen la definición completa de cada área (materiales, geometría, conectores, portales, focos, emisores y todos los layouts). No referencia JSON externos, no necesita índice ni carpetas compiladas por pieza. Las parejas, posiciones y layouts se eligen al generar la partida, no se fijan en el paquete. Las dimensiones determinan el formato pequeño/grande.

`WorldLoader` carga y valida el paquete con LibGDX Json. `RoomGenerator` recorre sus claves en orden estable y usa `RoomLoader` para crear instancias independientes desde las definiciones en memoria, tanto para inspección como para cada colocación. Valida dimensiones, escala, portales y llegadas; aplica el theme sin retener la configuración en el estado vivo. Cada `PlacedArea` guarda el nombre local de su pieza y la instancia con el layout elegido.

Los prototipos anteriores se conservan como fuentes TMX, no como assets compilados. Se han retirado `7.json`, los JSON `nav_*`, `prototype_v1`, los experimentos, las composiciones fijas y sus generadores/cargas específicos. `stage 7` carga ahora el TMX legacy; la room JSON de laboratorio ya no forma parte de la distribución.

### Generación de rooms con seed

`RunFactory.createGeneratedFloor()` usa `RoomGenerator`, no `AreaGenerator`. Cada colocación ocupa exactamente una casilla; no calcula huellas 1×2, 2×2, L, máscaras ni rotaciones. El perfil provisional crea 5–7 rooms y permite hasta 64 intentos completos. Estos límites, la forma de elegir el inicio y la preferencia de ramificación son parámetros de la prueba, no reglas universales del mundo.

El generador carga las piezas del pool, valida sus dimensiones/portales y comprueba llegadas de puertas para el cuerpo base. El inicio se elige entre áreas grandes con accesos en al menos tres lados para favorecer ramas; sigue siendo un límite provisional del perfil de prueba. A partir de ahí se sortean posiciones y formatos disponibles. Si hay emplazamientos para ambos formatos, se elige grande o dividida con el mismo peso. Una grande se sortea entre las que ofrecen el lado de acceso requerido. Para una dividida, ambas áreas se sortean independientemente del mismo pool pequeño, sin rol de posición ni pareja fija. Puede repetirse una pieza en ambas mitades o en distintas rooms, siempre con estados separados.

Cada pareja se intenta hasta 32 veces por selección de room, sin enumerar el producto cartesiano de todo el pool. Debe ofrecer al menos una puerta exterior en el lado requerido y, si ambas tienen boca, longitudes compatibles. Una sola boca queda inactiva, según el contrato existente. La validación global rechaza las combinaciones que dejen un área aislada, por ejemplo una zona sin puertas emparejada con otra sin boca. Estas restricciones no acoplan nombres de piezas ni fijan orientaciones de portal por posición.

Al colocar una room, se enlazan las puertas libres compatibles con todos sus vecinos ya colocados. Se prefieren los slots inferiores/superiores equivalentes; después se emparejan los restantes, pudiendo enlazar alturas diferentes. La compatibilidad no exige igualdad de píxeles, altura o índice; usa el lado cardinal (`RoomConnector.Side`) y los accesos normalizados del formato. El enlace guarda explícitamente room, área y slot de destino y es bidireccional. Las puertas que no encuentran pareja quedan cerradas. Puede haber bucles.

El candidato completo debe tener una rama hacia al menos tres rooms distintas, un callejón sin salida, conexiones en ambos ejes y mezcla de formatos si el catálogo ofrece rooms divididas. Dos puertas al mismo vecino cuentan como un único vecino para esa condición. `FloorConnectivityValidator` exige después que todas las áreas sean alcanzables desde la room inicial, área 0: ni dos mitades aisladas se fusionan por compartir casilla ni una zona opcional sin puertas queda descartada si se llega por portal. Si falla, se reintenta dentro del límite y se informa de la seed y la última causa al agotarlo. No se recurre al generador anterior.

Una única instancia de `java.util.Random` gobierna cantidad, posiciones, áreas y layouts. `RoomLoader.loadRandom()` elige independientemente una alternativa nombrada de cada pieza; no hay números de layout fijados en Java ni relación entre las poblaciones de las dos mitades. Los nombres deben ser únicos. La elección se conserva en `RoomInstance` al volver a entrar, junto con el registro de recompensas por spawn de esa colocación. Los distintos usos de una pieza pueden tener poblaciones diferentes y nunca comparten la instancia mutable.

Con el mismo pool, contenido, versión del algoritmo y seed se reproducen áreas, posiciones, layouts y enlaces. Esta ampliación cambia el resultado de las seeds respecto al generador anterior. No modifica el sorteo actual de drops ni promete una simulación de combate idéntica entre ejecuciones.

La validación no hace pathfinding ni demuestra que todos los saltos o combates sean resolubles. Las plantillas siguen requiriendo revisión jugable. Toda la generación sucede antes de cambiar el runtime; una seed o catálogo rechazado no cambia el modo de navegación que ya estaba activo.

### Navegación y persistencia del recorrido

Empezar o continuar desde el menú inicia una partida nueva en `world_01` con una seed aleatoria, sin restaurar la campaña legacy ni pasar por la intro. `seed <n>` utiliza el mismo inicio con una seed explícita; `seed` consulta mundo, seed, room, área actual, ruta de pieza y layout. El comando ya no acepta otro mundo. `restart` reconstruye el mismo recorrido con salud y estados de una run nueva. `stage <n>` permite seguir comparando con las salas individuales y el legacy.

`FloorState` conserva la seed y las colocaciones. Solo la room visitada tiene runtime, con todas sus áreas vivas. Las transiciones por puerta guardan los residentes de todas ellas y crean las simulaciones de la room de destino; Nyam llega al área y acceso indicados por el enlace. Se conservan salud, material, áreas resueltas, drops y evaluaciones de recompensas; los encuentros pendientes se reconstruyen al abandonar la room completa según [P6.A](GAME_DESIGN.md#p6a--estructura-y-ritmo). Cruzar un portal interno no reinicia encuentros.

Las puertas consultan exclusivamente el combate de su área: rojo mientras está pendiente, verde al resolver y gris sin enlace. Los enemigos desalmados, latigazos y cuerpos rematados pendientes de terminar su vuelo/desaparición bloquean la resolución; los drops y burbujas vacías no. La contención lateral permite introducir medio cuerpo antes de cruzar por el centro. Norte/sur conservan el paso frontal del rectángulo 2×3. La llegada y reentrada siguen el [contrato de puertas](#llegada-fuera-de-las-puertas-y-reentrada-inmediata), sin bloquear input ni desarmar temporalmente la entrada.

El minimapa se muestra en las partidas generadas, ocupando provisionalmente el espacio del botón de pausa. Cada room ocupa una casilla, con un color por área y división discontinua si son dos. Las marcas distinguen los accesos laterales por altura; el encabezado muestra seed y room actual. Sigue siendo una vista completa de debug sin niebla de exploración. El procedimiento y los resultados de verificación viven en [PROTOTYPE.md](PROTOTYPE.md#objetivo-actual--movilidad-y-terreno).

## Runtime JSON implementado

El flujo JSON usa RunRuntime; GameWrapper conserva el flujo TMX para comparación. `GameplayCamera` sigue el objetivo acotado a la sala con una velocidad máxima basada en el movimiento físico del protagonista (como mínimo su velocidad normal de marcha), más recuperación proporcional a la distancia pendiente. Usa `deltaTime`, no deriva velocidad de las correcciones de posición y se coloca directamente en el primer frame de cada runtime. Redimensionar conserva la posición. El seguimiento TMX mantiene su colocación inmediata; el usuario validó exploratoriamente que el suavizado JSON reduce los tirones por colisión. GameScreen selecciona el runtime y coordina UI/input, sin alojar las reglas nuevas de combate, recursos o resolución de sala.

**Runtime JSON actual:** el objetivo pendiente y las pruebas manuales están en [PROTOTYPE.md](PROTOTYPE.md#objetivo-actual--movilidad-y-terreno). Las reglas de diseño vigentes están en [GAME_DESIGN.md](GAME_DESIGN.md#p7--combate-recursos-y-supervivencia). Actualizar esta fotografía al cambiar el código, sin tratar decisiones provisionales como requisitos.

| Frontera | Responsabilidad actual |
| --- | --- |
| `RunState` | Floors/sala actual y salud de dientes persistentes entre salas; sin salivación, modificadores ni mutaciones de build |
| `PlacedRoom` / `PlacedArea` | Casilla y composición; estado, residentes, recompensas y enlaces independientes por área |
| `RunRuntime` / `AreaRuntime` | Coordinación de la partida y montaje de cada área. `AreaRuntime` delimita la sala en `RuntimeExecutionContext` durante la simulación. |
| `RoomInstance` | Material, colisión/layout y combatCleared de un área; sin salud ni reglas de puertas implícitas |
| `RuntimeWorld` | Colección de actores, actualización de componentes, dibujo y retirada diferida |
| `RuntimePhysicsSystem` / `RuntimePortalSystem` | Integración de movimiento, terreno, contactos y tránsito por portales |
| `RuntimeCombatSystem` | Impactos de área de Walker y retirada de actores derrotados |
| `RoomCompletionService` | Marca el combate resuelto cuando el mundo de actores deja de tener combatientes pendientes. La navegación consulta ese estado. |
| `RunSurvivalService` | Daño de salud JSON, protección tras impacto y presentación de muerte antes de LOSE, sin respawn/vidas persistentes |
| `GameUserInterface` / `ToothShape` | Representación provisional en viewport UI; mismo cuadrado de salud para HUD y pickups |

Las dependencias pendientes del prototipo y el estado de drops y persistencia se registran en la [guía de migración](JSON_RUNTIME_MIGRATION.md#estado-de-la-migración).

Los layouts de contenido declaran enemigos con los nombres de `CreatureType`. El compilador de mundos y la lectura del JSON rechazan nombres desconocidos. La factoría de actores define la composición de cada especie. Fruta, verdura y dientes se generan como drops durante la partida.

### Actores y componentes con comportamiento

Un componente puede guardar estado y ejecutar la lógica del actor al que pertenece. El ciclo común le pasa ese actor en la actualización o en el contacto. La decisión que solo afecta a ese actor vive junto a su estado, aunque necesite consultar otros actores para tomarla.

El emisor, el foco y la burbuja muestran tres usos del patrón:

- `RuntimeBubbleEmitter` lleva su temporizador y crea una burbuja desde su boca de salida.
- `RuntimeBubbleFocus` identifica un actor invisible y pasivo. Su transformada define la zona de atracción.
- `RuntimeBubbleMotor` consulta los focos del área, calcula un destino estable por foco para su burbuja y elige el más cercano. Combina el guiado con el impulso de salida. `RuntimeBubbleComponent` responde al contacto, controla su animación de estallido y emite un golpe de área desde su caja según el [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

Para introducir una entidad, el primer paso es montarla con sus componentes y registrarla en `RuntimeWorld`. Un sistema compartido tiene sentido cuando varios cuerpos necesitan una resolución común. Por ejemplo, la física decide qué superficie se cruzó primero y dónde puede quedar el actor. El componente que recibe ese contacto decide qué hace su propio actor con el resultado.

Si un comportamiento necesita respetar el orden del frame, se identifica primero qué debe haber ocurrido antes de ejecutarlo. El contacto solicita el estallido y la burbuja lo procesa en su actualización. Al cruzar una sola vez el umbral `BUBBLE_CHAIN_DELAY_SECONDS` de la animación, busca burbujas solapadas y les solicita el estallido. Una burbuja con un estallido pendiente o iniciado ignora nuevas solicitudes.

### Materiales y doble salto

El tileset compartido `room-tools/materials.tsx` asigna SOLID, PLATFORM y REBOUND a los códigos de celda `s`, `p` y `r`. El compilador sigue aceptando el nombre histórico `floor` como SOLID. El runtime de actores usa `RoomMaterial` tanto para celdas como para cajas de actores. Las cajas empiezan en DEFAULT y las burbujas usan REBOUND. La física resuelve el rebote sobre cajas de actores y comunica el resultado del contacto. El motor de Nyam consulta las tiles REBOUND para el doble salto del [GDD](GAME_DESIGN.md#p7--combate-recursos-y-supervivencia).

`RoomInstance` cachea los laterales expuestos de superficies con espacio jugable encima. Al mutar el terreno actualiza la celda, sus vecinos laterales y el inferior. Al pulsar salto se consultan únicamente las celdas que toca el cuerpo lógico. Nyam usa 28×28 para terreno y conserva su sprite de atlas y su hitbox de contactos con inset.

`MainAvatar` gestiona la carga según las [reglas de movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional). El factor de velocidad vertical se ajusta en `PrototypeBalance.DOUBLE_JUMP_FACTOR`.

Acción A llama a `fire()`. Nyam usa `FireAvatarState`, que emite en su primera actualización.

`PrototypeBalance.NYAM_SHOT_FORWARD_FRACTION` controla la posición horizontal del centro del BEAM normal JSON, reflejada al mirar a la izquierda. El cuerpo lógico JSON del BEAM tiene 16 px de altura (`BEAM_LOGICAL_HEIGHT`), centrado verticalmente en Nyam; el sprite conserva su tamaño y se centra sobre ese cuerpo. Al crearlo, su cara de avance puede ajustar el origen vertical hasta 8 px (`BEAM_ORIGIN_VERTICAL_ADJUSTMENT`) para aprovechar una abertura próxima, sin desplazarlo horizontalmente. `NyamAvatar.createNormalFire()` coloca el proyectil antes de añadirlo al mundo. El estado del proyectil calcula su recorrido desde ese origen al comenzar a actualizarse. No se altera `ProjectileType.BEAM` ni el origen legacy.

En el flujo JSON, `NyamAvatar.getFireDistance()` suma `BASE_ATTACK_RANGE_TILES` y `NYAM_ATTACK_RANGE_BONUS_TILES` de `PrototypeBalance` y convierte el resultado a píxeles. La distancia limita el recorrido del proyectil desde su origen; la anchura del cuerpo del BEAM puede hacer que contacte con un enemigo antes de que su centro recorra toda esa distancia. El flujo TMX conserva `MainAvatar.getFireDistance()`.

Al convertirse en burbuja, el BEAM conserva el centro como origen de referencia. `BubbleTerrain.findFreePosition()` busca la posición libre más cercana dentro de 16 px por eje (`BUBBLE_SPAWN_ADJUSTMENT`), usando caras de tiles como candidatos. Si no cabe el cuerpo completo de la burbuja, esta revienta. Se mantiene la explosión por solapamiento con el tirador al acabar un disparo bloqueado, así como el retraso existente de conversión BEAM→burbuja; no hay inmunidad especial para saltar sobre una recién creada. Este ajuste corresponde al flujo JSON.

`GamePad.PlayerActions` comparte seis intenciones explícitas con el teclado: left/right/up/down/action/jump. Implementa un layout JSON con cruceta a la izquierda y dos botones de acción a la derecha (su activación inicial tiene una [incidencia pendiente](PROTOTYPE.md#incidencias-abiertas)), con hitboxes ajustadas al tamaño visible y un puntero independiente por botón. El layout usa el viewport HUD y ancla las acciones al lateral derecho al redimensionar. Las flechas se dibujan con shapes y su renderer se libera al disponer el GamePad. No hay gestos de arrastre ni combinación de salto/UP. En TMX se conservan los cuatro botones, posiciones y márgenes de toque anteriores, sin agarres.


### Almas y ciclo de vida

Las reglas jugables pertenecen a [P7.A](GAME_DESIGN.md#p7a--ciclo-básico-de-combate). `RunCombatService.hit` registra cada impacto válido del proyectil una vez por cuerpo y crea o elimina un `SeparatedSoul`. Los proyectiles conservan su consumo vigente; `BEAM` mantiene el arte legacy y se convierte en `Bubble` al fallar, sin capturar. La API anterior de cautivos de `Bubble` se conserva como compatibilidad de código, pero el ataque JSON ya no la usa.

`Enemy.separateSoul()` suspende IA y animación, conservando la instancia en `EntityWorld`, sus colisiones y la locomoción compartida de `GameWrapperAssistant`. Solo cancela avance propio horizontal y aceleración de comportamiento; no borra gravedad ni inercia. `restoreSoul()` reanuda el comportamiento suspendido sin enfado nuevo. La inicialización pooled reinicia el flag. La recuperación no reconstruye al enemigo.

`SeparatedSoul` pertenece al servicio de combate local, referencia el cuerpo sin poseerlo y no es una `Bubble` ni un cuerpo físico independiente. Su rectángulo de contacto sale desde el centro corporal, con desplazamiento suavizado y subpasos recortados por `BubbleTerrain`; al terminar permanece fijo. El bob es visual y se recorta si no cabe. No atraviesa portales ni sigue attractors; el cuerpo sí conserva sus reglas físicas. `SOUL_*` agrupa los parámetros provisionales. No hay búsqueda de rutas ni garantía de alcanzar un destino mediante saltos.

Los impactos se procesan durante la actualización de entidades; después de física y contactos de burbujas, combate actualiza almas, devoración y timeout. Así, un impacto de recuperación ya resuelto elimina la oportunidad de devorar en esa fase; entre contacto y timeout gana el contacto. La derrota del protagonista impide devorar. La devoración retira el cuerpo del mundo vivo y evalúa su recompensa inmediatamente; el enlace lo conserva solo durante la retracción visual. Al concluir, pasa a `DefeatedBodyFlight` sin repetir evaluación. El atajo debug contempla cuerpos vivos y pendientes de latigazo. La finalización espera a almas, latigazos y vuelos pendientes de residentes con `roomRole = ENEMY`.

`EntityWorld` posee los enemigos normales y desalmados. Tras devorar, combate posee el cuerpo hasta completar latigazo, vuelo, aterrizaje y fade. La limpieza libera esos cuerpos y los vuelos una vez; las almas no liberan cuerpos vivos y no se guardan como residentes. Salir de la room reconstruye encuentros pendientes según el contrato habitual y conserva el ledger de recompensas por spawn. Los renderers de formas se liberan al disponer el área.

La interacción de burbujas del runtime de actores se define en el [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate). En el prototipo P1, frutas y verduras conservaban factories y pools. `ToothPickup` era un placeholder poligonal propiedad del servicio.

### Física de sala y vuelos de drops

`CollisionLayer` define `PLAYER`, `ENEMY`, `FREE`, `ANCHORED` y `BOMB` como categorías lógicas, sin modificar el orden de dibujo ni la colisión de tiles. `RunPhysicsSystem` consulta los cuerpos de `EntityWorld` y los pickups de `RunDropService`. Aplica gravedad y respuesta al terreno cada frame a los `FREE`, incluida la comida colocada directamente en el JSON. Los `FREE` se separan entre sí; el protagonista puede atravesarlos y los desplaza lateralmente a velocidad limitada. Frutas y verduras se recogen siempre; un pickup con efecto condicionado permanece si no puede aplicarse. Los enemigos no empujan los `FREE`. `ANCHORED` tiene respuesta de bloqueo para el protagonista, pero aún no hay soportes/objetos anclados jugables; `BOMB` solo prepara la categoría de contacto y no representa todavía un refresco funcional en JSON.

`DropLaunch` conserva únicamente imagen, trayectoria y datos para crear la recompensa. Durante el vuelo queda fuera de `EntityWorld` y de `RunPhysicsSystem`: no recibe colisiones con entidades, no atraviesa portales ni puede recogerse. Esta fase de lanzamiento termina al aterrizar, como el vuelo de los cuerpos rematados. Al cruzar una superficie al descender, `RunDropService` crea la comida pooled o el `RunPickup` físico exactamente una vez y retira el vuelo. La comida del layout y las recompensas ya aterrizadas comparten la física de `FREE`. El flujo TMX conserva sus estados y recogida legacy.

### Recursos, carga y derrota

ToothHealth guarda unidades enteras de medio diente en RunState, fuera de RoomInstance y GameStatus. Ya no existe reserva de salivación en el flujo JSON; el ataque se rige por Cadence base. Las reglas jugables están en [P7.B–C](GAME_DESIGN.md#p7b--ataque-libre-y-comida-común).

`stage <n>` recarga contenido sin restaurar recursos. `restart` los restaura expresamente y recarga la sala actual. La navegación modular conserva los residentes descritos en el contrato de catálogos; los enemigos de combates parciales aún se reconstruyen. Nueva pantalla/run crea un RunState nuevo.

La entrada JSON usa idle y spawnTimer=-1: sin bloqueo SPAWN ni inmunidad inicial. El daño reutiliza el timer/parpadeo existente para su ventana de protección. Al agotar salud se usa una pose DEAD propia, sin los efectos legacy de DeadEntityState; después de una espera se llama a GameStatus.setGameState(LOSE). Cargar sala a cero no revive. Pausa detiene la espera.

GameStatus sigue siendo la señal de estado para los listeners y conserva puntuación/vidas legacy; no se ha migrado globalmente. El flujo JSON no lee ni concede puntuación: remates, comida y dientes tampoco activan vidas extra por puntos. Su HUD oculta score y limpia mensajes de puntos al entrar; el score de GameStatus y su presentación quedan para TMX. La salud JSON no consume vidas persistentes, no reduce boosts al recibir daño y no usa su respawn. StageCompletion queda reservado a TMX.

### Configuración y herramientas de balance

- `PrototypeBalance`: constantes del prototipo JSON agrupadas por supervivencia, burbujas, física de items y vuelos, con unidades/comentarios. Incluye tolerancias numéricas separadas de los controles de balance. Editar y recompilar; sin loader ni configuración en caliente.
- Los modificadores de Power, Cadence y Salivation, las mutaciones Burbuja Gigante/Captura Prolongada y el recurso de salivación se retiraron del runtime JSON. El ataque usa la Cadence base.
- `RunPickup`: ciclo compartido mínimo (colisión, recogida y render) para `ToothPickup`; `DropLaunch` mantiene el vuelo visual y materializa el pickup al aterrizar.
- `EnemyDropConfig`: perfil común y excepciones por EnemyType. Incluye probabilidades de comida y de diente adicional; actualmente todas las especies usan el fallback común. No hay reglas de dificultad/Luck implementadas.
- `PickupType`: IDs numéricos explícitos y estables: 1–4 dientes provisionales; 5–9 están reservados y no aparecen en la enumeración. No usar ordinal ni nombres provisionales como identidad persistente. Aún no es un catálogo general de objetos.
- `DebugConsole`: comandos `stage`, `restart`, `killall`, `spawn` y `stats`; disponibilidad actual solo Desktop. `spawn list` ofrece dientes 1–4 e identifica 5–9 como reservados. `stats` consulta solo Cadence base. Los comandos conservados para la prueba se resumen en [PROTOTYPE.md](PROTOTYPE.md#valores-y-herramientas-que-se-conservan-para-la-prueba).

No se ha introducido ECS ni sistema genérico de drops de calidad o efectos. Las constantes de movimiento/cadencia todavía compartidas con el legacy no se han trasladado indiscriminadamente.

## Criterios de evolución

- Mantener el estado mutable de partida y sala separado de las definiciones de contenido.
- Reutilizar las fronteras existentes (`GameplayContext`, `CollisionWorld`, factories y estados) cuando sean útiles, sin ampliar la refactorización TMX salvo que también beneficie al flujo JSON.
- Configuración mediante JSON tipado y enums para conceptos cerrados; evitar capas de indirección sin uso.
- La colisión se deriva del material y se cachea de forma que el terreno pueda mutar. El contrato vigente está en [Materiales y doble salto](#materiales-y-doble-salto). Cada material determina sus caras sin depender de vecinos; mutar una celda solo refresca su propia colisión. Sombras y themes definitivos siguen pendientes.
- Focos de atracción y destinos deterministas por entidad ya explorados sirven como base de movimiento de burbujas; verificar su implementación antes de extenderlos.
- No convertir el diagrama en una obligación de crear clases o sistemas anticipadamente. El vocabulario de mundos/áreas del diseño no obliga a renombrar inmediatamente `FloorState`.

El inventario de reglas TMX y las brechas observadas durante la migración se conservan como referencia histórica en [LEGACY_GAME_DESIGN.md](LEGACY_GAME_DESIGN.md#inventario-técnico-de-migración-referencia-histórica).


### Emisores de burbujas en rooms JSON

La capa opcional de objetos `bubbleEmitters` usa segmentos polyline de dos puntos,
ortogonales, sin rotación y alineados a la rejilla. Color de autoría recomendado:
azul `#2666ff`. El nombre es `Bubble_<Type>_<Direction>`:
`Empty|Spikes|Tornado` y `North|South|East|West`, respetando mayúsculas.
North/South requieren segmento horizontal; East/West, vertical. La longitud mínima
actual es dos tiles, para alojar la burbuja. No hay parejas ni rutas `path`.

El compilador exporta `bubbleEmitters` con tipo y dirección enum, posición y longitud
en píxeles interiores. RoomLoader crea bocas inmutables con el margen implícito.
Cada actor con `RuntimeBubbleEmitter` genera una burbuja centrada tangencialmente en su segmento,
completamente fuera de la boca por su lado de salida; si el terreno impide alojarla,
omite esa emisión. Las otras entidades no bloquean el spawn. Los segmentos se
representan en azul con flecha de salida en el overlay provisional.

El intervalo provisional está en `PrototypeBalance.BUBBLE_EMISSION_SECONDS` (3 s),
con primera emisión tras ese intervalo y reinicio del temporizador al entrar en la
room. No se emite durante la derrota. No hay límite adicional simultáneo ni
persistencia de burbujas entre rooms. El impulso inicial de salida decae; los
attractors siguen resolviendo su movimiento.

Los emisores del runtime de actores generan burbujas `EMPTY`. `SPIKES` y `TORNADO`
quedan pendientes según el [alcance de la migración](JSON_RUNTIME_MIGRATION.md#capacidades-a-portar).
Los contactos y las cadenas siguen las reglas del [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

Los proyectiles con colisión usan la física común en rooms JSON, incluyendo límites,
áreas excluidas y portales. Spikes usa gravedad normal también tras rotar su velocidad
por un portal; la bola y los pinchos esperan a aterrizar antes de desplegar/propagar.
Cada bola y cada pincho tiene además un máximo absoluto de 10 s desde su creación
(`PrototypeBalance.SPIKE_MAX_LIFETIME_SECONDS`), incluido el tránsito protegido por
portales. Al agotarlo se retira sin germinar; los timers normales pueden retirarlo antes.

## IA de enemigos JSON · primeros caminantes

`WalkerEnemy` (`WALKER`) y `TurnerEnemy` (`TURNER`) son especies provisionales diferentes, no overrides de comportamiento en los layouts. El catálogo y la descripción de sus conductas viven en [GAME_DESIGN.md](GAME_DESIGN.md#ritmo-y-personalidad-de-los-primeros-enemigos). BOOF conserva su IA anterior.

Ambos tienen cuerpo y hitbox de 16×16 sin inset, representados por cuadrados rellenos: Walker azul claro, Turner azul oscuro. Sus frames provisionales son páginas del atlas de gameplay, por lo que captura y vuelo de derrota conservan esa representación. El tileset común `enemies` incluye previews en `entities.png` (tiles 62 y 63); sus celdas siguen siendo de 32×32, con el cuadrado de 16×16 en la esquina inferior izquierda para mantener el origen del objeto al diseñar.

Walker entra desde el ID `WALKER` del layout JSON como una instancia de `Creature final`, con `CreatureType.WALKER` inmutable: talla SMALL, dimensiones 16×16, velocidad base, aspecto `WALKER_*` y `roomRole = ENEMY`. `Creature` compone un `CreatureBehavior` nuevo por individuo; `CreatureState` mantiene provisionalmente el contrato de estado de `Entity` y adapta sus decisiones al ciclo de animación, sin crear una subclase por especie. `WalkerInstinct` coordina estados reutilizables de acción mediante la máquina genérica `ActorStateMachine<Creature, CreatureAction>`: temporizados para avanzar, retroceder y descansar, y uno específico para observar alternando ambos lados. La máquina contiene la intención actual de la criatura; `CreatureState` solo actúa como adaptador del runtime existente. Las otras especies JSON siguen temporalmente como `Enemy`; TMX mantiene sus clases y factoría. `EnemyBehavior` y `WalkerBehavior` siguen atendiendo a Turner y BigWalker. No hay navegación global.

`EntityWorld` mantiene ambos conjuntos durante esta migración; los actualiza, renderiza y ofrece a la física del área. Los proyectiles pueden impactar a los dos. `CombatResident` permite al servicio JSON compartir extracción, remate, drops y vuelo entre `Enemy` y `Creature`; no cambia la lógica TMX. Solo los cuerpos, almas y vuelos con `roomRole = ENEMY` cuentan para el cierre; los `Enemy` aún no migrados se tratan como tales. El valor `PREY` queda disponible, sin uso en el contenido actual.

`CreatureSize` expresa talla conductual sin modificar sprite ni hitbox. Walker obtiene las entidades visibles mediante la consulta compartida y selecciona dentro de `WalkerInstinct` el cuerpo de talla superior más cercano. La distancia usa el hueco mínimo entre ambos rectángulos. Su visión alcanza 6 tiles con 120 grados de apertura, pero solo inicia la huida por debajo de 4 tiles. Cada reacción sortea una carrera de 2 a 3 tiles y la completa aunque al darse la vuelta deje de ver la amenaza; no sigue su posición oculta. La distancia recorrida se mide sobre el desplazamiento horizontal efectivo. `TerrainQueries` detecta paredes y bordes: si cualquiera bloquea la huida antes de completarla, Walker se gira, observa hacia la amenaza y fuerza una nueva lectura visual en vez de quedarse mirando al obstáculo.

Si Walker ya está dentro del radio de estallido y no puede correr en sentido contrario, se vuelve hacia la amenaza y acumula 0,15 s de proximidad fatal. Durante ese tramo continúa observándola y cancela la reacción si deja de verla o sale del radio. Al completar el tiempo queda condenado: ya no puede cancelar la muerte y mantiene el aviso visual durante una mecha sorteada entre 0,5 y 0,75 s. Al terminar la mecha, `RunCombatService.burst()` evalúa una sola vez a Nyam, a cada `Creature` y a cada `Enemy` activo cuyo rectángulo toque el círculo de 1,5 tiles; excluye al emisor. Aplica daño mediante `RunSurvivalService` o notifica a los otros cuerpos mediante su comportamiento (`CreatureBehavior` o el adaptador temporal `EnemyBehavior`). `CreatureBurst` conserva solo el efecto visual, sin cuerpo ni física. No hay oclusión por terreno para el estallido. Las reacciones de otras especies se implementarán al migrarlas. `RunCombatService` difiere la retirada del Walker hasta después de iterar las entidades y no evalúa drops por esta muerte provisional; el vuelo y cierre del área siguen su ciclo normal.

En JSON, `MainAvatar` ya no aplica daño por simple solapamiento con un enemigo; las acciones ofensivas usan el servicio de supervivencia. Los enemigos que aún no tienen ataque propio quedan temporalmente sin daño ofensivo. El flujo TMX conserva su daño de contacto. La regla jugable vive en [GAME_DESIGN.md](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

Turner usa `TerrainQueries.hasGroundAhead()` estando apoyado y fuera del tránsito de portal. El giro no elimina inercia externa: un impulso puede provocar una caída. El contrato compartido de consultas está en la sección siguiente.

`BigWalkerEnemy` (`BIG_WALKER`) es la variante Normal A: reutiliza la base `WalkerBehavior` mediante `BigWalkerBehavior` y `WalkerEnemy`, con cuerpo/hitbox sin inset de 32×32, placeholder azul intermedio y velocidad propia en `PrototypeBalance.BIG_WALKER_SPEED` (mantiene el multiplicador de enfado común). Su preview ocupa el tile 60 del tileset `enemies`. Su ritmo se especializa mediante las fases descritas en [Ritmos de movimiento](#ritmos-de-movimiento).

### Hopper · salto local ante muros

`HopperEnemy` (`HOPPER`) usa cuerpo, hitbox sin inset y placeholder verde de 32×32, incluido en el tileset común `enemies` (tile 61). Su comportamiento camina, cae de los bordes y evalúa muros estando apoyado. `TerrainQueries.hasWallAhead()` consulta terreno y recinto; `hasClearanceOverWall()` describe la viabilidad geométrica local del obstáculo. Los máximos de altura y anchura son criterios conservadores de percepción en `PrototypeBalance`, no una garantía física de alcance. La holgura superior es de dos alturas de cuerpo. Se descartan geometrías ocupadas incluso si sus plataformas permitirían atravesarlas desde abajo.

La consulta no simula pasos físicos ni predice un destino. `AvatarLocomotion.jump()` inicia el salto solo estando apoyado y fuera de un portal; la física habitual lo ejecuta. Hopper conserva la dirección durante el intento y gira al aterrizar si chocó lateralmente. Si descarta el muro, gira sin saltar. No busca plataformas elevadas ni cruza huecos intencionadamente ni planifica portales; entrar en uno cancela el intento. No se cambia la física compartida.

### Consultas de terreno y capacidades compartidas

`TerrainQueries`, en `game/core`, sustituye a `EnemyPerception`. No depende de `Enemy`, facción, objetivo, estado ni contexto de run. Recibe un `CollisionWorld`, la geometría del cuerpo y una dirección explícita; no retiene ni modifica el rectángulo recibido. Las posiciones y distancias están en píxeles del mundo, con distancias no negativas. Cualquier entidad puede usarla, incluidos aliados y neutrales. Los comportamientos nuevos pasan su rectángulo de colisión existente sin crear uno por consulta.

- `hasSupportAt()`: cara de apoyo bajo un punto dentro del recinto, incluyendo suelo implícito y superficies de exclusión.
- `hasGroundAhead()`: aplica la consulta de apoyo al pie delantero tras un desplazamiento solicitado; el inset se proporciona explícitamente.
- `hasWallAhead()`: comprueba el recinto barrido y las caras laterales en las filas que ocupa el cuerpo completo.
- `hasClearanceOverWall()`: mide el muro desde los pies dentro de la distancia dada, limita anchura/altura y comprueba espacio sobre el despegue y el obstáculo. No comprueba grounded, habilidades ni estados; esas condiciones pertenecen a decisión/ejecución.
- `isAreaClear()`: espacio sin material ni exclusiones; deliberadamente más restrictivo que la colisión de plataformas atravesables desde abajo.

Las consultas recorren directamente filas y columnas afectadas, sin barridos por píxel, simulación, objetos temporales ni recorridos de toda la sala. Usan materiales, área jugable y tipos de colisión ya disponibles en `CollisionWorld`; no mantienen una segunda caché geométrica. Los cambios de material siguen siendo visibles mediante la actualización local de colisiones de `RoomInstance`. Esto no representa una medición de rendimiento en HTML/móvil.

`TileType` declara una única vez sus caras de apoyo y bloqueo lateral. Sus métodos de colisión y las consultas leen esas mismas propiedades; se mantienen los códigos y las reglas de colisión anteriores. La percepción no confunde celda ocupada con bloqueo en todas las direcciones. La consulta de recinto es geométrica general; no aplica la excepción específica del protagonista al atravesar parcialmente puertas abiertas.

`AvatarLocomotion` sustituye a `EnemyLocomotion`: la capacidad de salto sirve para cualquier `Avatar`, no solo enemigos. No se atribuye esa capacidad a todas las entidades. Las decisiones de patrulla, enfado, captura o salto siguen en los comportamientos correspondientes. No se añade un framework universal de IA ni un grafo de navegación.

### Visión compartida, Walker y Chaser

Las reglas jugables de percepción están en [P10](GAME_DESIGN.md#p10--percepción-y-primer-perseguidor). `VisionField` guarda el alcance frontal, la pendiente precalculada del semiángulo y el umbral de muestras. `VisionTrait` ofrece por defecto la dirección de `Entity.lookingAt`, pero permite que el comportamiento la sobreescriba según el estado actual. `WalkerInstinct` usa la dirección opuesta durante `RETREAT`; en el resto de estados sigue su orientación visual. `VisionQueries.observe()` reemplaza un array proporcionado por el llamador con las entidades activas que ve el observador en su área: protagonista, enemigos, criaturas, mascotas, comida, proyectiles y burbujas; excluye al propio observador. No filtra por especie, tamaño ni bando. El comportamiento interpreta el resultado y conserva su propia memoria. La comprobación geométrica queda interna: el filtro triángulo–rectángulo usa ejes separadores; las cinco muestras se sitúan al 10/30/50/70/90 % de altura en el centro horizontal. El barrido reutiliza el array y no crea objetos por consulta. Se corta al cumplir el umbral o resultar imposible alcanzarlo con las muestras restantes.

`VisionTrait` es una capacidad opcional del comportamiento: expone únicamente su `VisionField` y la altura relativa de los ojos. Posición, cuerpo y dirección proceden del `Avatar`; objetivos, resultados observados, memoria y decisiones quedan fuera del trait. `Avatar.getVisionTrait()` devuelve null por defecto. `Enemy` delega en su estado activo y `Creature` en su comportamiento compuesto, de modo que cualquier implementación futura del trait entra automáticamente en el debug sin acoplar el renderer a una especie.

`TerrainQueries.hasLineOfSight()` recorre la cuadrícula con DDA. El primer tile opaco interrumpe la línea; los pasos que cruzan exactamente una esquina comprueban también las dos celdas laterales. No se transforma la línea por portales. `CollisionWorld.blocksSight()` es la frontera óptica; en JSON consulta `RoomMaterial.blocksSight()` y el área jugable, con límites/exclusiones opacos. Ambos materiales son opacos por ahora, también por debajo. El movimiento y las caras de `TileType` no definen la opacidad.

`ChaserEnemy` (`CHASER`) tiene placeholder morado y cuerpo/hitbox de 32×32; preview en el tile 59 de `enemies`. `ChaserBehavior` reutiliza Hopper mediante puntos de extensión para intención, movimiento y reacción ante muros. Consulta todas las entidades visibles, pero por ahora solo reacciona si entre ellas está el protagonista activo. La observación guarda coordenadas, no una referencia que permita seguir al objetivo oculto. Los parámetros están en `PrototypeBalance.CHASER_*`. La primera evaluación se escalona según el ID estable del observador; después hay como máximo una evaluación por intervalo, sin ráfagas para recuperar frames perdidos. El tránsito protegido suspende la actualización como en las demás entidades.

F10 se procesa en `RunRuntime` y activa el overlay JSON de `NavigationDebugRenderer`, que usa la proyección de la cámara activa y su propio renderer. No depende del flag ni del renderer estático de `GameWrapper`. Incluye hitboxes y dibuja en morado el triángulo potencial de cualquier avatar cuyo comportamiento implemente `VisionTrait`, sin recortarlo por obstáculos. Los trazos rojos marcan los cantos disponibles para el doble salto. La cruz verde del Chaser indica la última posición recordada, no necesariamente un objetivo visible en ese instante; esta memoria sigue siendo debug específico suyo. La room 7 incluye uno en la plataforma derecha bajo los caminantes pequeños. No hay oído, olfato ni mediciones de rendimiento móvil todavía.

`ChaserBehavior` distingue PATROL, CHASE y SEARCH. SEARCH comienza al llegar sin visión a la posición recordada o al expirar la memoria, esperando a estar apoyado para iniciar las miradas. Hace dos giros alternos con duración sorteada una vez por lado entre `CHASER_SEARCH_LOOK_MIN_SECONDS` y `CHASER_SEARCH_LOOK_MAX_SECONDS`; detiene el movimiento propio sin anular inercia ni gravedad. Cada giro adelanta la próxima evaluación visual. Detectar al objetivo cancela la búsqueda; completar ambas miradas devuelve a patrulla. F10 conserva la cruz de última posición durante SEARCH. El pooling reinicia fases, temporizadores y observaciones.

### Ritmos de movimiento

Las reglas de personalidad viven en [GAME_DESIGN.md](GAME_DESIGN.md#ritmo-y-personalidad-de-los-primeros-enemigos). `WalkerInstinct` coordina estados reutilizables temporizados para avance, observación, retroceso y reposo, además de estados de reacción para huida, proximidad fatal y mecha. La observación dura dos tramos de un segundo: primero mantiene la mirada y después gira para observar el lado contrario; al terminar el segundo tramo el comportamiento elige al azar la siguiente acción. El resultado aleatorio se valida contra el terreno: si la dirección elegida no tiene espacio, avanza hacia el lado contrario si está libre y solo se queda observando cuando ambos lados están bloqueados. Avance y retroceso siempre desembocan en observación; observar puede iniciar cualquiera de las otras tres acciones. El retroceso solicita velocidad opuesta sin cambiar la dirección de la mirada. Cualquier movimiento bloqueado, también un retroceso contra una esquina, reorienta a Walker hacia el lado contrario antes de observar para evitar bucles estáticos. Los contactos repetidos mientras está detenido no reinician la fase ni provocan giros adicionales: solo un desplazamiento que realmente colisiona puede cambiar la dirección. La huida suspende este ritmo; al completar su distancia o quedar bloqueado, Walker se gira hacia la amenaza y retoma la observación. Por defecto, `Entity` orienta `lookingAt` hacia la velocidad horizontal antes de resolver la animación; el estado puede devolver un override. `RETREAT` conserva la orientación actual mientras camina hacia atrás. La animación ya no muta la orientación. `ActorStateMachine` registra cada estado por su clave, resuelve las transiciones por finalización y permite declarar finales deterministas con `onEnd(...)`; `onExit(...)` sirve para limpieza o efectos de ciclo de vida tanto al terminar como al interrumpir. La máquina genérica es la fuente única del estado actual de la intención y aplica entradas, salidas y políticas de interrupción. `CreatureState` mantiene provisionalmente el salto y la caída como estados físicos prioritarios del adaptador, sin hacer que el comportamiento conozca nombres concretos de sprites. `WalkerBehavior` sigue manteniendo el ritmo anterior para Turner y BigWalker: sus temporizadores avanzan estando apoyados y fuera del tránsito, mientras la física continúa siempre. `TurnerBehavior.onRestFinished()` cambia de sentido solo tras descansos normales. `BigWalkerBehavior` especializa las duraciones de marcha, descanso y pausa de giro. Los rangos provisionales se configuran en `PrototypeBalance` y se sortean una vez al iniciar cada acción.

`HopperBehavior` distingue WALK, PREPARE, JUMP y RECOVER. Durante PREPARE/RECOVER no solicita avance; antes de lanzar vuelve a comprobar muro y holgura. Perder apoyo o intención cancela la preparación. Los tiempos están en `HOPPER_JUMP_PREPARE_SECONDS` y `HOPPER_LANDING_RECOVER_SECONDS`. Chaser especializa ambas duraciones a cero para mantener la respuesta anterior. Los estados se reinician al devolverlos al pool; el estado desalmado suspende sus actualizaciones; los portales solo trasladan el cuerpo, sin suspender la IA en destino.
