# Nyam Nyam — Dirección técnica del remake

Tiled se usa para autoría y JSON para empaquetar el contenido. Las reglas jugables están en [GAME_DESIGN.md](GAME_DESIGN.md) y la validación en [PROTOTYPE.md](PROTOTYPE.md).

La [guía de arquitectura](ARCHITECTURE.md) describe la organización del código y las fronteras del runtime.

## Autoría de salas

Los mapas anteriores a la prueba manual usan dos tile layers de 16×16: `terrain` y `collision`. Cada tile del tileset declara `borderMask` (TOP=1, RIGHT=2, BOTTOM=4, LEFT=8) o `collisionMask` (TOP=1, LEFT=2, RIGHT=4). Vacío significa sin terreno en la primera capa y sin caras físicas en la segunda. Los bordes finos son explícitos y pueden separar masas que se solapan; no se eliminan por adyacencia. Los tiles técnicos no se rotan ni reflejan. La propiedad opcional de mapa `terrainTheme` elige el catálogo visual; por defecto es `rd`.

Los datos compilados antiguos pueden conservar `terrain` y las máscaras de colisión históricas, incluidas las SOFT. La autoría actual y las comprobaciones del compilador se describen en [terreno automático de las rooms](#terreno-automático-de-las-rooms). Los mapas que aún usan `room` conservan su importador previo. No cambia la escala de 0,5 m.

El grupo `content` conserva un object layer por alternativa de layout; sus objetos se convierten a spawns tipados. `everything.tmx` sigue siendo la paleta independiente de contenido y queda fuera del catálogo del área.

### Fuego

En `objects`, colocar un objeto `fire` de [room-objects.tsx](../design/game/rooms/tools/room-objects.tsx) en una celda jugable libre de colisión, alineado a la rejilla y sin rotación. La tile 30 empieza encendida y la 31 apagada. Ambas se exportan en `fires` con `id`, `x`, `y` e `initialState` (`LIT` o `EXTINGUISHED`). Las coordenadas se miden en tiles desde la esquina inferior izquierda. Si falta `initialState`, se usa `LIT`.

`PropFactory.fire()` monta el mismo actor en ambos estados, con `DamageLayer.TRAP`. `FireComponent` recibe proyectiles y explosiones. Al apagarse, el actor conserva su identidad, cierra el ataque y deshabilita la zona vulnerable. `FireRenderer` muestra las cenizas del propio actor. `PlacedRoom` guarda el estado por ID y `RoomRuntime` lo recupera al volver a la sala.

Los valores provisionales de `PrototypeBalance` son medio diente para Nyam y 3 puntos de desgaste para las criaturas, con un intervalo de 1 s por llama y criatura. Ver [prueba en Intro](PROTOTYPE.md#fuego-y-cenizas).

### Panel electrificado

En `objects`, colocar `electric_panel` de [room-objects.tsx](../design/game/rooms/tools/room-objects.tsx) en una celda jugable libre, alineada a la rejilla y sin rotación. El compilador exporta `electricPanels` con `id`, `x`, `y` y `pattern`. La propiedad `pattern` del objeto admite `ALTERNATING` (verde, rojo), `TWO_SAFE` (verde, verde, rojo) y `DOUBLE_DISCHARGE` (verde, verde, rojo, rojo). Por defecto se usa `TWO_SAFE`.

`PropFactory.electricPanel()` crea un actor de una tile con daño por contacto en el pulso rojo. Los patrones usan pulsos de 0,5 s separados por 0,1 s con el piloto apagado. La descarga anima tres poses durante el rojo. Los valores provisionales de daño coinciden con los del fuego y se configuran por separado en `PrototypeBalance`. Ver [arte del panel](ART_GUIDE.md#trampas-del-parque).

### Cristales

En `objects`, colocar `glass` de [room-objects.tsx](../design/game/rooms/tools/room-objects.tsx) en una celda jugable libre, alineada a la rejilla y sin rotación. El compilador exporta `glass` con `id`, `x` e `y`. Las tres variantes visuales se eligen con la semilla del piso y la posición.

El contacto usa los mismos valores provisionales que el fuego, configurados por separado en `PrototypeBalance`. Ver [arte de los cristales](ART_GUIDE.md#trampas-del-parque).

### Bloques destruibles

Pintar la tile `BROKEN` de [room-tiles.tsx](../design/game/rooms/tools/room-tiles.tsx) en la capa `collision`. Debe ocupar una celda jugable, sin rotación ni compartirla con otro objeto de una celda. El compilador exporta `breakableBlocks` con un `id` derivado de la posición, `x` e `y` en tiles desde la esquina inferior izquierda; la colisión base de esa celda queda libre para la ocupación dinámica del actor. Los bloques son comunes a todos los layouts de la room. Los objetos de bloque antiguos siguen admitiéndose al compilar. El preview se exporta junto al arte de Park según [ART_GUIDE.md](ART_GUIDE.md#paneles-destruibles).

`PropFactory.breakableBlock()` compone `TerrainOccupancy`, `Hurtboxes` y `BreakableComponent`; `CombatSystem.resolveExplosion()` entrega los impactos radiales a `ExplosionReceiver.onExplosionHit(owner, source, damageHalves)` si está presente. Devuelve si acepta el impacto; los bloques lo aceptan mientras estén activos y solicitan su retirada, registrando su ID destruido en `PlacedRoom`. La animación es un actor visual independiente. Al cargar la sala se omiten los IDs destruidos. La resolución de entrada tiene en cuenta los bloques intactos antes de crear sus actores.

`RoomInstance.occupyCell(x,y,type)` registra una ocupación exclusiva por celda y devuelve `TerrainRegistration`, cuyo `release()` es idempotente. La consulta devuelve la ocupación sobre la colisión base, y al liberar recupera la base. `TileType.SOLID` (máscara 15) ocupa la celda entera, bloquea desde abajo y no permite bajar a través del apoyo. La física conserva las combinaciones de caras y sus variantes SOFT para datos ya compilados; la paleta actual solo expone `SOLID`, `TOP` y `BROKEN`. Los objetos de autoría requieren una huella libre de colisiones, incluidas las SOFT; la excepción son las puertas laterales, cuya fila superior puede solaparse con colisión. Cada cambio efectivo incrementa `collisionRevision`; `RoomPlatformMap` comprueba esa revisión en `spanAt()`, `spans()` y `verticalLinks()` y recalcula solo cuando queda obsoleto. La retirada libera la celda en el cleanup de simulación. Las reglas de alcance de cada explosión se describen en [refrescos](#refrescos).

### Portales internos — autoría y runtime

Los portales usan cuadrados de **1 m en `the_lobby`** (dos tiles de 0,5 m), alineados a la cuadrícula. Se insertan como objetos de tile `portal` desde `room-objects.tsx`; el nombre del objeto identifica la pareja. También se admiten los rectángulos legacy de tipo `portal`. El nombre conserva el prefijo `N/S/E/W` seguido del número de pareja. El prefijo conserva la orientación de la boca. Debe haber exactamente dos bocas de cada pareja. El compilador exporta `pair`, `x`, `y`, `length`, `direction` y `square: true`, con coordenadas en píxeles desde la esquina inferior izquierda del interior.

El tránsito de [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala) dedica 0,18 s al desplazamiento de la cámara y espera 0,5 s en destino antes de que Nyam reaparezca. Al salir se reinicia el barrido del cuerpo para que un salto de posición no genere contactos en el recorrido. La salida cancela la velocidad previa. El sistema comprueba el espacio de salida antes de empezar y al terminar. Si la salida se bloquea, Nyam reaparece donde entró. Cada boca usa una de las dos variantes del tema, elegida de forma reproducible a partir de la seed visual y su posición.

### Movimiento propio e inercia compartida

`Motion` guarda velocidad efectiva e inercia en cada actor. `setMovementX` combina el movimiento que pide el motor con la inercia horizontal. La gravedad actúa sobre la velocidad efectiva y reduce la inercia vertical de sentido opuesto. La física cancela la inercia normal al bloquear un eje contra terreno y aplica roce a la tangencial. Los snapshots de drops guardan ambas componentes. El roce de terreno se multiplica por `Motion.terrainFrictionFactor` (1 por defecto, 0,32 para la lata). `PhysicsSystem.pushDisplaceableActor()` transmite la velocidad horizontal según `Motion.pushVelocityFactor` cuando Nyam empuja el objeto en esa dirección. `PlayerMotor` usa `GroundMovement` para el movimiento propio de Nyam, con 0,14 s de frenado al soltar la dirección en suelo, 0,04 s al invertirla y respuesta inmediata en el aire.

### Claves del atlas de actores

El [generador del atlas](../README.md#preview-actor-atlas) lee las hojas de
`design/export/actors/` exportadas con capas separadas. Cada capa aporta una
clave base. Si hay tags, añade `_<tag>` a la clave para cada tramo. La clave
resultante se pasa a mayúsculas y los espacios se sustituyen por guiones bajos.
El nombre del archivo identifica la página PNG. Por ejemplo, la capa
`electric_panel_green` genera `ELECTRIC_PANEL_GREEN` sin tags y
`ELECTRIC_PANEL_GREEN_BLINK` con el tag `blink`.

Los rangos de tags se aplican a la línea de tiempo de cada capa. Sin tags se
usa la línea de tiempo completa. Los índices empiezan en cero para cada clave.
Si todos los fotogramas de una secuencia son transparentes, se omite la clave.
Si alguno tiene contenido, se conservan todos los fotogramas, incluidos los
transparentes. Una clave repetida detiene la generación e indica ambos orígenes.

Las capas `creature_fly_black`, `creature_fly_green` y `creature_fly_red`
identifican las variantes aunque compartan el tag `idle`. Las poses `trapped`
se recortan al contenido visible para centrar al cautivo dentro de la burbuja.

### Organización de fuentes y entorno del área

`design/` separa dos etapas de autoría. `design/art/` es un enlace local a las
fuentes externas de iCloud, ignorado por Git: actores, temas, referencias y fuentes
de arte de compatibilidad. Contiene Krita y Aseprite; los exportadores leen los
Aseprite nativos, no reducen Krita automáticamente.

`design/game/` está versionado y contiene `rooms/` (áreas, plantillas y herramientas
Tiled en `tools/`), `themes/` (TSX de props y miniaturas) y `legacy/` (mapas y
herramientas históricos). Los originales `.aseprite` y `.kra` no se copian aquí.
La metadata de especies de `<tema>_creatures.tsx` se edita en este árbol.
Los IDs y las dimensiones del TSX deben coincidir con la imagen.

[La compilación](../README.md#build-runtime-assets) parte de `design/export/` y
de los mapas de `design/game/`. Cada hoja de actor aporta una página a
`game.atlas`, junto con las páginas compartidas de `design/export/data/game/`.
Tiled y el compilador leen las mismas imágenes de `design/export/`.
Las vistas previas de objetos de Tiled se conservan en `design/game/rooms/tools/`.

`make compile-room` y
`make compile-area` leen los mapas de `design/game/` y sus exports y producen paquetes de área
y texturas en `assets/`. Compilar áreas no necesita el symlink de arte ni Aseprite.
El compilador comprueba cada referencia de la sala, incluidas las capas ocultas
y los tilesets sin celdas pintadas. Cada hoja de tileset o fondo requiere el par PNG y JSON
de Aseprite. Las vistas previas de las herramientas se validan en `design/game/`.

Los fondos se agrupan por tema en `design/export/background/<tema>/`. Las hojas de
piezas se agrupan por tema en `design/export/tilesets/<tema>/`.
Los TSX identifican las hojas de Tiled. Las demás hojas de piezas generan
`data/game/themes/<tema>.atlas`. Cada slice estático define una región, cada tag
una secuencia y una hoja sin ambos aporta su imagen completa. Los nombres se
convierten a mayúsculas.

`RunFactory` conserva el nombre del área en `FloorState` para partidas y salas
de depuración. `MediaManager.GAME` carga `park.atlas` y busca el atlas del área
por nombre. Los paneles, las puertas, el perímetro y los bloques se resuelven
por separado. Los conjuntos ausentes se toman de Park. Los tilesets de las salas
se eligen en Tiled y pueden combinar varios temas.

Cada fondo se publica como textura independiente en `data/game/backgrounds/`.
El compilador forma la clave `bg_<tema>_<nombre>` a partir de la carpeta y el
nombre del PNG. Por ejemplo, `background/park/forest.png` se publica como
`data/game/backgrounds/bg_park_forest.png`. La clave resultante debe ser única.
`AreaDefinition` asigna a `the_lobby` el paisaje `bg_park_forest`. Las áreas sin
entrada propia usan el mismo paisaje. `MediaManager` carga cada fondo por clave
al abrir la sala y lo reutiliza mientras dure el grupo GAME.

`RoomBackgroundRenderer` dibuja el paisaje de área y superpone los paneles de
cristal por defecto. Una pared de sala sustituye esos paneles y deja ver el
paisaje a través de sus huecos. Ver [guía de arte](ART_GUIDE.md#fondo-de-área-y-pared-de-room).

### Tilesets pintados en Tiled

La autoría manual usa una capa técnica `collision` y dos grupos de tile layers:
`bg_props` y `fg_props`. Cada grupo contiene de cero a N capas de nombres libres,
con celdas de 32×32. Dentro de cada grupo se conserva el orden de Tiled: las capas
inferiores en la lista se dibujan encima de las anteriores. No se admiten subgrupos.
Ambos grupos son obligatorios aunque estén vacíos; no se mezclan con las antiguas
capas raíz `tiles` y `props`. Las capas y grupos deben estar visibles, opacos y sin
desplazamientos; no se admiten flips/rotaciones. Son límites actuales del importador.

La capa raíz de imagen opcional `background` selecciona la pared de room y debe
aparecer antes de `bg_props`. Su PNG debe estar en `design/export/background/<tema>/`,
usar un nombre en snake_case y medir
exactamente lo mismo que la room en píxeles y usar alpha nativo. Se dibuja sin
escalar, después del panorama de área y antes de `bg_props`. No se admiten
repetición, desplazamiento, parallax ni opacidad de capa distinta de 1. Una capa
oculta se omite; si no existe o está oculta, se usan los paneles por defecto
sobre la proyección del área, sin seleccionar una ilustración de pared.
El compilador rechaza múltiples capas de imagen raíz o nombres distintos.
Desde una sala de `the_lobby/common/1x1/`, la ruta relativa de ejemplo es
`../../../../../export/background/park/room_1x1_cracked.png`.

Los catálogos de Tiled se guardan en `design/game/themes/<tema>_<nombre>.tsx`. El atributo
`image source` del TSX identifica la hoja exportada en `design/export/tilesets/<tema>/`.
Por ejemplo, `park_tiles.tsx` apunta a `../../export/tilesets/park/tiles.png`.
Las puertas, el perímetro y los bloques comparten la carpeta de autoría. Sus
regiones proceden del atlas de entorno versionado.

Cada hoja estática requiere un frame y canvas múltiplo de 32 px. La composición
usa todas las capas y grupos visibles, en orden, con su opacidad y modo de mezcla;
no exige nombres de capas ni incluye capas ocultas. Los tags no cambian el frame
exportado. El recorte es el canvas completo, sin trim ni desplazamiento del dibujo.

Los TSX existentes conservan propiedades y metadata por tile, incluyendo `kind` y
`enemyType` de las miniaturas. Al modificar la hoja, conservar las columnas y los IDs de las piezas con metadata.
Cualquier área puede usar cualquier catálogo mediante una ruta relativa del TMX al TSX.

El compilador exporta `nyam-room` versión 5 cuando hay fondo de room y versión 4
en los demás mapas con grupos, con `visual.images`, una paleta común
de rectángulos de 32×32 y los arrays ordenados de capas `visual.bgProps` y
`visual.fgProps`. El campo opcional `visual.backgroundKey` contiene la clave
del fondo seleccionado en Tiled, por ejemplo `bg_park_room_1x1_cracked`. Las salas
anteriores con `visual.background` conservan su índice en `visual.images`. Cero representa una celda vacía; los demás valores son índices de
paleta empezando en uno. Mantiene `terrain` vacío y `collision` independiente del
arte. `RoomLoader` conserva la lectura de la versión 3, convirtiendo `tiles` y
`props` en dos capas de fondo y dejando vacío el primer plano.

Las imágenes referenciadas por celdas visuales pintadas se copian a
`assets/data/areas/tilesets/` conservando su ruta relativa bajo
`design/export/tilesets/`. Por ejemplo, `park/tiles.png` mantiene ese nombre
entre compilaciones y se comparte entre las rooms que lo usan. Tras compilar
rooms, áreas o assets, se eliminan los PNG de ese directorio que no estén
referenciados por ningún JSON de `assets/data/`, incluidos los antiguos nombres
hash. Se conservan las dependencias de áreas no recompiladas. Si algún JSON no
puede leerse, la limpieza se interrumpe antes de borrar archivos.
Las miniaturas usadas como objetos de
criatura no se cargan como texturas de gameplay. `MediaManager.GAME` descubre las
imágenes declaradas por los paquetes de área disponibles y las carga una sola vez
por ruta mediante AssetManager; no se hace streaming por room ni se limita la
precarga al área actual.

`RoomRenderer.render` dibuja el fondo, `bg_props`, el terreno automático y el perímetro. Después se dibujan
las puertas y los actores. `RoomRenderer.renderForeground`, llamado por
`RunRuntime.render` tras los actores, dibuja `fg_props`. No cambia ninguna consulta
de física, percepción o apoyo de salto, ni añade bordes o sombras al arte manual.

### Terreno automático de las rooms

`room-tiles.tsx` define el contrato de autoría: `SOLID`, `TOP` y `BROKEN`. El compilador exige que todas las celdas no vacías de `collision` procedan de esa paleta; la física conserva las máscaras antiguas para los datos ya compilados. `BROKEN` se exporta como bloque destruible y deja libre la colisión base para que el actor registre y libere su ocupación. Su ID se deriva de la posición en la room.

La hoja `tiles.png` del tema se incorpora al atlas de entorno con 16 piezas `SOLID` (cuatro vecinos, orden N/S/E/W de mayor a menor bit), cuatro bases, cuatro piezas `TOP` (single, left, middle, right) y cuatro overlays de esquina interior (TL, TR, BL y BR). Si el tema no aporta ese catálogo se usa Park; un catálogo parcial produce error. Para `SOLID`, el render elige la base con pesos 70/10/10/10 usando seed visual y posición, dibuja encima la pieza y añade el overlay correspondiente por cada esquina interior, sin giros ni reflejos. `TOP` se dibuja sin base. Solo `SOLID` conecta con `SOLID`; `TOP` conecta horizontalmente con otras `TOP`, pero no con `SOLID`. En ambos casos los laterales de la room cuentan como una continuación. Para `SOLID`, el borde superior también cuenta como continuación, pero el inferior no. Los bloques destruibles mantienen su atlas y animación propios.

### Catálogos de área y compilación

El compilador descubre piezas en `<área>/<tipo>/<ancho>x<alto>/<nombre>.tmx`. Lee las dimensiones del TMX y comprueba que coincidan con los módulos de 24×12 tiles indicados por la carpeta. Las dimensiones compiladas proceden del TMX. El generador actual selecciona tipos `intro` y `common` y solo admite rooms de 1×1 y 1×2 módulos.

#### Crear una room desde plantilla

Las plantillas actuales están fuera de los catálogos de área:

- `design/game/rooms/templates/template_1x1.tmx`: interior de 24×12 tiles (12×6 m).
- `design/game/rooms/templates/template_1x2.tmx`: interior de 24×24 tiles (12×12 m).

La autoría usa celdas de 32×32 px y `tileMeters=0.5`. Para terreno, añadir `rooms/tools/room-tiles.tsx` y pintar `SOLID`, `TOP` o `BROKEN` en `collision`. Las puertas, portales y otros objetos se colocan en `objects` con `rooms/tools/room-objects.tsx`. Las plantillas y rooms antiguas conservan referencias históricas que pueden necesitar adaptación manual. `bg_props` incluye dos capas sin pintar (`tiles` y `props`), `fg_props` empieza
vacío y `collision` también está sin pintar;
el perímetro se añade en runtime y no hay que pintarlo en el mapa.

Abrir la plantilla en Tiled y usar **Guardar como** dentro de
`design/game/rooms/the_lobby/common/1x1/<nombre>.tmx` o `common/1x2/<nombre>.tmx`, y en `intro/1x1/<nombre>.tmx` o `intro/1x2/<nombre>.tmx` para el inicio,
con un nombre nuevo. Conservar las referencias externas relativas al guardar.
Si se copia el archivo desde terminal, hay que recalcular las referencias TSX
relativas al destino. Desde `rooms/the_lobby/common/1x1/`, las herramientas están en
`../../../tools/` y las paletas de tema en `../../../../themes/`; desde `rooms/templates/`,
se usan `../tools/` y `../../themes/`, respectivamente.

Añadir capas de arte dentro de `bg_props` o `fg_props`, y pintar las tiles técnicas en `collision`: `TOP` sostiene al caer y permite subir desde abajo; `SOLID` bloquea por los cuatro lados; `BROKEN` crea un bloque destruible sólido. El arte manual no añade colisión por sí solo.
No usar flips ni rotaciones en las capas visuales por el límite actual del importador.

El grupo `content` incluye un layout vacío `0`. Insertar las criaturas como
objetos tile de `themes/<tema>_creatures.tsx`, con el punto de apoyo inferior izquierdo ajustado
al grid de 32 px. Se pueden duplicar los layouts como capas de objetos hermanas
dentro de `content` para crear variantes. `objects` queda preparado para objetos
de clase `portal`, `bubbleEmitter` o `attractor`; no es una capa de decoración.

Las puertas de ejemplo están alineadas al grid: laterales como líneas de 128 px
y frontales como rectángulos de 64×64 px. Moverlas a los accesos del diseño o
eliminar las que sobren. En rooms altas, W0/E0 corresponden al módulo inferior y
W1/E1 al superior. Los slots identifican conexiones; no obligan a situar las puertas
en una altura concreta dentro de su módulo. Las plantillas son un lienzo vacío,
no un recorrido validado: dar apoyo y acceso a las puertas frontales al diseñar.

Probar con `make compile-room ROOM=common/1x1/<nombre>` (o `common/1x2/<nombre>`) y después
ejecutar `make compile-room` para restaurar el catálogo completo. Los nuevos TMX
en esas carpetas se descubren automáticamente. La plantilla de
`design/game/legacy/originals/template.tmx` pertenece al legacy y no se usa aquí.

Los TMX de diseño de `the_lobby` están en `design/game/rooms/the_lobby/common/1x1/` y sus equivalentes en `common/1x2/`, `intro/1x1/` e `intro/1x2/`, según [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). Cada pieza describe una room completa. Los conectores se insertan como objetos de tile en `objects` desde la paleta técnica, con la propiedad `slot` heredada. Las frontales (N/S) tienen huella de 2×2 tiles; las laterales (W/E) tienen huella interior de 1×4 tiles que el compilador convierte en un segmento de 0×4 en el borde occidental u oriental de la huella, respectivamente. Ambos usan alineación inferior izquierda, tamaño nativo y rejilla de 32 px. Las cuatro celdas de las frontales deben estar libres de colisiones y bloques destruibles. En las laterales las tres filas inferiores de la huella y de la columna interior contigua deben estar libres de colisión y bloques destruibles; la fila superior de la huella puede solaparse con colisión o sobresalir una tile por el borde superior de la room. El compilador identifica la celda conflictiva. En las laterales, el umbral físico empieza al nivel del suelo del conector y se descuenta media tile superior para el marco. Las frontales usan toda su huella para la interacción. Los previews son herramientas de autoría y no se renderizan en runtime. Las puertas laterales enlazadas permiten cruzar con el centro del cuerpo hacia W/E tras limpiar el combate. `NavigationCollisionWorld.allowsPlayerDoorCellOverlap` exime las caras de terreno dentro del hueco abierto para Nyam; `PhysicsSystem` aplica la misma excepción al apoyo TOP. Al llegar se conserva una excepción local de salida del hueco de entrada, aunque la nueva sala tenga combate; se retira al abandonar el entorno inmediato de esa puerta y no habilita transiciones con combate pendiente. El terreno y la física de las criaturas permanecen intactos. El slot determina la conexión en el mapa con independencia de la posición física. Las dos alturas de una room `1×2` conservan los slots laterales numerados por orden ascendente.

En `the_lobby`, `objects` reúne puertas, portales, emisores, atractores, fuego y otras trampas. Los bloques destruibles se pintan en `collision`. Las puertas y emisores heredan su tipo y orientación del tile de `tools/room-objects.tsx`; los atractores conservan su clase `attractor` y los portales su tile o rectángulo de clase `portal`. El compilador indica el ID si la clase falta o es desconocida. Los mapas anteriores pueden seguir usando `connectors`, `portals`, `bubbleEmitters` y `attractors` por separado, con sus formatos originales.

`make compile-room` vuelve a compilar todas las áreas de `rooms/` con carpetas `intro/<tamaño>` o `common/<tamaño>`. Las rooms de `the_lobby` usan `bg_props`, `fg_props` y `collision`; las antiguas máscaras con caras laterales se migraron a `SOLID`. La opción `make compile-room ROOM=intro/1x1/intro` permite aislar temporalmente una pieza: exporta `previewRoom` y el runtime genera una sola sala sin conexiones, sin validar llegadas a puertas que no estarán enlazadas. Ejecutar el comando sin `ROOM` restaura el catálogo completo. `make compile-area AREA=the_lobby FORCE=1` recompila una sola área. El paquete `nyam-area` (versión 2) incluye el tema y el objeto `rooms` con geometría, conectores, portales y layouts completos por ruta de pieza. `tools/compile_stage.py` permite compilar laboratorios independientes.

### Unidades de la simulación

Una unidad lógica equivale a un metro. Las posiciones y dimensiones se expresan en metros, los tiempos en segundos, las velocidades en m/s y las aceleraciones en m/s². Una tile mide 0,5×0,5 m. Los stats, la locomoción, la visión y la escala de los sprites usan metros independientemente de la cuadrícula.

En `the_lobby`, cada celda de autoría mide 32 px y representa 0,5 m. La colisión usa `tools/room-tiles.tsx`, los objetos usan `tools/room-objects.tsx` y el arte manual usa los tilesets compartidos. La propiedad de mapa `tileMeters=0.5` se exporta junto a `tileSize`, que conserva su medida en píxeles. `RoomLoader` convierte los spawns y atractores desde celdas, y puertas, portales y emisores desde píxeles a metros. La densidad visual global es 64 px/m. La migración duplica las coordenadas y dimensiones en píxeles de los objetos de Tiled, conservando su geometría física. Los catálogos históricos sin `tileMeters` conservan su importador previo.

El margen implícito ocupa una tile de 0,5 m. La presentación actual del terreno se describe en [terreno automático de las rooms](#terreno-automático-de-las-rooms). Las reglas físicas de los materiales permanecen independientes del grosor dibujado de sus repisas. La escala de sprites es de 64 px por metro. La interfaz usa coordenadas de pantalla.

### Generación reproducible

El generador valida dimensiones y llegadas de puertas. Una seed elige una room inicial, emplazamientos disponibles y un layout por colocación. El perfil actual busca de cinco a siete rooms, una bifurcación, un callejón sin salida, conexiones en ambos ejes y al menos una room alta. Cada pieza reserva toda su huella. Antes de colocarla, `RoomGenerator` comprueba todos sus vecinos laterales y exige una pareja de puertas compatibles y disponibles con cada room adyacente, según [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). Una posición incompatible se descarta sin retirar la pieza del catálogo. Se conservan los reintentos completos actuales; no se añade retroceso de colocaciones. Dos puertas compatibles conectan cuando sus módulos son vecinos y los lados se oponen. El enlace bidireccional guarda room y slot. Los accesos potenciales sin enlace no aparecen en la room colocada y conservan la pared física. La seed elige una pieza de `intro` como inicio y las colocaciones posteriores usan exclusivamente piezas de `common`. Cada área debe incluir al menos una intro.

Se valida la conectividad del recorrido completo. La misma seed, catálogo y versión del algoritmo reproducen el recorrido y su población inicial. Cada colocación tiene su propia instancia mutable. La validación no comprueba que sea posible completar a pie todos los encuentros o saltos.

### Navegación y persistencia del recorrido

Empezar o continuar desde el menú abre una partida generada en `the_lobby`. `seed <n>` carga una seed explícita y `seed` muestra área, room, pieza y layout. `restart` reconstruye el recorrido con el estado inicial.

Solo la room visitada tiene simulación activa. Al cruzar una puerta se guarda su estado y se reconstruye la room de destino por el slot enlazado. La salud pertenece a la run. La reentrada aplica las [reglas de P6.A](GAME_DESIGN.md#p6a--estructura-y-ritmo).

En el overlay de navegación, las puertas enlazadas aparecen rojas mientras el combate está pendiente y verdes al resolverse. `GameScreen` dibuja el minimapa del HUD mediante `RoomMapRenderer`, sin números, seed ni marcadores de accesos potenciales. La vista compacta ocupa una ventana de 5×5 casillas de 16 unidades HUD, centrada en la huella de la room actual arriba a la derecha; las figuras se recortan en los límites de esa ventana. La vista ampliada centra todo el recorrido, con casillas de hasta 36 unidades HUD y un límite del 70 % del ancho y alto disponibles. Ambas conservan la silueta continua de rooms altas y muestran los enlaces reales con pequeños pasos entre rooms. El renderer no consulta ni modifica la simulación.

### Llegada fuera de las puertas y reentrada inmediata

`RoomNavigation` detecta el cruce lateral por el centro del cuerpo dentro del hueco libre. `RoomEntryResolver.atConnector` sitúa a Nyam al lado interior de la línea y dentro de su altura útil, sin exigir que el terreno sea vacío. Las frontales conservan la preferencia por una llegada lateral despejada y admiten como alternativa el centro del hueco.

Los layouts de contenido declaran enemigos con los nombres de `CreatureType`. El compilador de áreas y la lectura del JSON rechazan nombres desconocidos. La factoría de actores define la composición de cada especie.

### Cámara

La cámara encaja el marco completo de la [room base](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales): 26×14 celdas (13×7 m), mediante `FitViewport` y sin margen vertical adicional. Aprovecha el ancho o el alto de la ventana según su proporción, manteniendo la escala uniforme. Las rooms altas conservan este mismo encuadre y tienen desplazamiento vertical. La compilación normal incluye de nuevo las siete rooms; `ROOM=intro/1x1/intro` sigue disponible como preview opcional.

La cámara sigue al protagonista dentro de los límites de la sala. Limita la velocidad de seguimiento a partir de su velocidad física y recupera distancia de forma proporcional. Usa el tiempo del frame y toma la posición inicial directamente al entrar. Al redimensionar, conserva la posición. En un tránsito por portal, interpola desde el encuadre actual hasta el de salida y mantiene ese encuadre durante la espera.

### Caras físicas y doble salto

`TileType` contiene NO_BLOCK y las siete combinaciones de TOP, LEFT y RIGHT. Las consultas `supportsTop()`, `blocksFromLeft()` y `blocksFromRight()` leen la misma máscara. No existe bloqueo inferior. `TileType.crosses()` resuelve cruces desde la dirección bloqueante; `overlaps()` comprueba intersección estricta de un rectángulo con segmentos físicos para llegadas y colocaciones. No se considera relleno sólido al interior de una celda.

`RoomInstance.getCollisionTypeAt(x,y)` devuelve la cuadrícula física. `setCollisionTypeAt(x,y,type)` actualiza sus franjas de canto; `setMaterialAt()` solo cambia terreno visual. `getTerrainBorderAt()` devuelve el contorno visual explícito, o -1 sin relleno. `RoomMaterial` permanece para cajas de actores y para importar catálogos anteriores, no como selector de física de las nuevas tiles. Las burbujas mantienen REBOUND.

`RoomInstance.getLedgesAt()` y `findAirJumpSupport(x,y,width,height,towardRight)` derivan zonas acumulativas de cada máscara: TOP ocupa la celda, TOP+LEFT añade media celda exterior izquierda y TOP+RIGHT la derecha. Las caras laterales sin TOP no aportan apoyo. La búsqueda amplía las columnas candidatas media celda para incluir las zonas exteriores; ante contacto simultáneo en una tile, conserva la prioridad lateral sobre TOP. F10 dibuja esos mismos rectángulos. El motor conserva carga, impulso, buffer y coyote. Se elimina el precálculo de pasos bajos, la secuencia de alineación/entrada automática y el ajuste horizontal exclusivo de SLAB; el agachado manual permanece. Las reglas jugables pertenecen al [GDD](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional).

`PlayerMotor` aplica la velocidad horizontal en metros por segundo según las fórmulas de [CHARACTERS.md](CHARACTERS.md#movimiento).

Nyam usa una caja de 0,3125×0,78125 m para terreno y daño de contacto, equivalente a 20×50 px a la escala actual de 64 px/m. Agachado, conserva el ancho y reduce la altura a 0,390625 m (25 px). La búsqueda de posiciones iniciales y llegadas de puertas recibe estas dimensiones desde `PrototypeBalance`.

`CreatureType` define los cuerpos de las criaturas. Las tres variantes Walker usan un cuerpo de 0,46875×0,46875 m (30×30 px). Hopper usa 0,625×0,703125 m (40×45 px). Boof usa 0,40625×0,78125 m (26×50 px). Banqui usa provisionalmente 0,5625×0,65625 m (36×42 px). Foll usa provisionalmente 0,75×1 m (48×64 px). Las tres moscas usan 0,1875×0,1875 m (12×12 px), sin gravedad, con la silueta centrada sobre el cuerpo físico. `CreatureFactory` aplica esas dimensiones al cuerpo físico y a la zona de daño por contacto. Las proporciones del dibujo se documentan en la [guía de arte](ART_GUIDE.md#criaturas-redondas-en-aseprite).

`PlayerMotor` gestiona la disponibilidad del doble salto según las [reglas de movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional). La altura del doble salto y del rebote sobre burbujas se ajusta en `PrototypeBalance.NYAM_REBOUND_JUMP_APEX_METERS`.

Al ejecutar el rebote, el motor registra el apoyo para la animación. SIDE indica un canto lateral y guarda la dirección desde Nyam hacia el canto. TOP indica una plataforma sobre Nyam y BOTTOM una burbuja debajo. El dato se limpia al recuperar suelo o cambiar de sala.

La implementación de combate de Nyam usa los valores de `CharacterStats` de la run. El [documento de personajes](CHARACTERS.md) fija las fórmulas. `PlayerFactory` conecta esa instancia con `PlayerBiteController` cada vez que se crea el actor. El controlador calcula el daño, el alcance, la velocidad de vuelo y la recuperación al ejecutar el ataque. El cooldown del activo pertenece a `RunState` y se conserva al cambiar de sala. La sala coordina su resolución tras la física.

### Combate y ciclo de vida

El [ciclo básico de combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) fija las reglas jugables. `AttackComponent` conserva la activación, su `CombatShape` y los contactos ya registrados. `Hurtboxes` define las formas vulnerables. `CombatSystem` coloca ambas formas en el área y delega el solape a `CombatOverlap`. Las formas de combate y las cajas físicas se resuelven por separado. Nyam, Walker y Hopper empiezan con una zona del tamaño de su caja corporal. La protección temporal de Nyam deshabilita su zona durante la invulnerabilidad. `CombatSystem` aplica a Nyam el daño en medios dientes. Para las criaturas, su componente de combate registra solicitudes de derrota y el componente de resistencia lleva el desgaste. El sistema confirma la derrota y solicita la retirada en `ActorWorld`. El desgaste, la resistencia de las criaturas y el daño que propagan las burbujas admiten valores decimales. `WearReceiver` aplica el desgaste, entrega la reacción a la criatura y solicita su derrota al agotar la resistencia.

**Capas de daño.** `PlayerFactory` asigna `PLAYER`, `CreatureFactory` asigna `CREATURE` y el [fuego](#fuego) usa `TRAP`. La capa de daño es independiente de la colisión física. Los proyectiles y el contacto corporal requieren que el objetivo pertenezca a otra capa.

**Proyectiles.** `ProjectileComponent` copia la `DamageLayer` del emisor al crearse. El componente activa el ataque mediante `AttackComponent.activateProjectile(direction, maxContacts)` y consulta `CombatSystem.resolveAttack()` al comienzo de la integración y tras cada tramo de vuelo. Tras comprobar el solape con una zona vulnerable activa, `CombatSystem.resolveProjectileImpact()` entrega el impacto a `ProjectileReceiver.onProjectileHit()`. Cada objetivo que acepta un impacto cuenta una sola vez por activación. El Beam y la saliva tienen un límite de un impacto por disparo.

**Contacto corporal.** Las criaturas que hacen daño al tocar y el fuego usan `ContactDamageComponent`. Antes de la física, cada actor comprueba si tiene habilitado el contacto y pide a `CombatSystem.resolveContactAttack()` que resuelva los solapes con zonas vulnerables. Nyam usa la protección de `RunSurvivalService.hit()`. Tras un impacto aceptado por `WearReceiver`, `AttackComponent` registra el intervalo para esa criatura. La detonación del Walker explosivo en carga se resuelve durante la física.

El Beam lleva el desgaste del disparo y la captura al agotar la resistencia. `WearReceiver` aplica ambos efectos. La saliva de Foll tiene un cuerpo de 0,25×0,1875 m (16×12 px) y una vida máxima de 4 s. `PlayerComponent` entrega su daño en medios dientes al sistema de combate. Al tocar terreno o acertar, la saliva deja de participar en combate y muestra una salpicadura breve antes de retirarse.

Las burbujas tienen una zona vulnerable. Las explosiones les entregan la fuente y el daño del estallido, que se conserva al encadenar burbujas. La recompensa se evalúa antes de retirar al actor.

### Física de sala y vuelos de drops

`TerrainCollisionProfile` ofrece cuatro vistas vivas de `CollisionWorld`: `FACES` conserva las caras originales, `FULL_CELL` convierte las colisiones normales en `SOLID` y las variantes SOFT en `NO_BLOCK`, `SOLID_ONLY` conserva únicamente `TileType.SOLID` y `ROOM_BOUNDS` deja libre el terreno interior conservando los límites jugables. `ActorCollision.terrainProfile` vale `FACES` por defecto. `PhysicsSystem` conserva estas vistas por sala y las utiliza al resolver suelos, barridos y ocupación. `AirNavigation` usa la misma vista `FULL_CELL`. Las moscas negras y verdes, la líder roja y las burbujas usan ese perfil, incluidos los impulsos y los empujes. Las seguidoras rojas usan `ROOM_BOUNDS` durante el vuelo orbital y el retorno. Los actores que necesiten atravesar terreno pueden seleccionar `ROOM_BOUNDS`. Los registros dinámicos de ocupación y la revisión de colisión se consultan en la geometría original.

El Beam y la saliva utilizan `SOLID_ONLY` al aparecer y durante el vuelo. Sus cuerpos usan `terrainOnly` y el combate resuelve los contactos con objetivos. La caja del Beam mide 0,25×0,1875 m (16×12 px). `PlayerFireController.fire()` comprueba el recorrido desde el centro de Nyam hasta la boca con `TerrainQueries.canTravel()`. Si el paso está bloqueado, el disparo sale del centro y el primer tramo de vuelo resuelve el choque.

La emisión, la captura y la conversión de Beam comprueban que la burbuja estándar de 0,75×0,75 m (48×48 px) quepa con `TerrainQueries` sobre la vista `FULL_CELL`. Al liberar un cautivo se comprueba su propio perfil de terreno.

`DropComponent` lleva el vuelo inicial y habilita la recogida al aterrizar. El mismo actor entra entonces en la física común como cuerpo desplazable. La factoría y el estado guardado reconstruyen ese actor en su fase de vuelo o recogida al reentrar. `PlacedArea` conserva el snapshot en `RoomState`: identificador, fase, transformada y movimiento. El registro de recompensas evaluadas por spawn se conserva cuando se sustituye el snapshot.

### Salud y derrota

`ToothHealth` guarda la salud de la partida en unidades enteras de medio diente. `RunSurvivalService` señala la derrota con `GameState.LOSE`. `GameStatus` notifica cambios de pantalla y conserva datos de perfil del menú y la tienda. Las reglas de salud viven en [P7.C](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

`GameUserInterface` y `DropRewards` seleccionan los sprites de dientes del atlas
GAME mediante `ToothSprites`. El HUD dibuja con el batch de su Stage; los drops
usan el `SpriteRenderer` existente, también al restaurar una room. No se crean
texturas propias por room. La fuente y las regiones se describen en la
[guía de arte](ART_GUIDE.md#sprites-estáticos-por-capas).

### Refrescos

El HUD muestra el sprite `SODA_HUD` y la cantidad de refrescos debajo de los dientes. `RunState` conserva el inventario y `DropRewards` usa el mismo lanzamiento y snapshot de pickups para `SODA` (ID 10). `DropComponent` aumenta el contador al recogerlo. El prototipo permite obtenerlos por consola; la economía de drops queda pendiente.

`RoomRuntime.placeSoda()` usa la orientación de Nyam después de actualizar su intención y coloca la lata junto al lado correspondiente de su caja. Para colocar y mover la lata se usa el perfil FULL_CELL. Si hay un obstáculo, la acerca a los pies hasta encontrar espacio libre, sin cruzar el terreno. Consume una unidad al registrar el actor. `SodaFactory` compone un cuerpo `BOMB` desplazable con gravedad y `SodaComponent`, que controla la mecha y reproduce los tags `shake` y `pressure` del [arte de refrescos](ART_GUIDE.md#refrescos-del-nyam-park). Durante el avance horizontal, `PhysicsSystem` limita el desplazamiento entre cuerpos `BOMB` desplazables y `ENEMY` con gravedad. `ChargeState` conserva la consulta de paredes del terreno y comprueba la velocidad horizontal tras el primer paso de carga. Si se ha detenido, completa el estado y los Walkers pasan a recuperación. Las latas colocadas pertenecen al actor world de la sala y se retiran al salir de ella. Los pickups pendientes se conservan en el snapshot.

`EffectFactory.detonate()` y `CombatSystem.resolveExplosion()` resuelven el impacto radial letal de Walker X a través del terreno. `SodaComponent` centra la animación en la tile de la lata y llama a `CombatSystem.resolveTileExplosion()`. Este consulta `OpenTileGraph` y reúne una sola vez cada actor vulnerable en la cruz descrita en las reglas de juego. Para los vecinos cerrados comprueba la adyacencia de `TerrainOccupancy` y la presencia de `ExplosionReceiver`. Después entrega una vez el impacto a cada objetivo: `WearReceiver` para criaturas, daño de salud para Nyam, estallido de burbujas y `ExplosionReceiver` para destruibles. Las latas colocadas carecen de zona vulnerable, por lo que conservan su mecha ante otras explosiones. Los valores provisionales viven en [GAME_DESIGN.md](GAME_DESIGN.md#p9a--comida-bebidas-y-economía) y se configuran mediante `PrototypeBalance`.

### Configuración y herramientas de balance

- `PrototypeBalance`: constantes de balance del revamp agrupadas por supervivencia, burbujas, física de items y vuelos, con unidades/comentarios. Incluye tolerancias numéricas separadas de los controles de balance. Editar y recompilar; sin loader ni configuración en caliente.
- `EnemyDropConfig`: implementa los [perfiles de recompensa](GAME_DESIGN.md#p9a--comida-bebidas-y-economía).
- `PickupType`: define los IDs de dientes (1–4) y refrescos (10). Los IDs 5–9 quedan reservados. La identidad persistente se lee del ID explícito del enum.
### Controles y consola

| Acción | Teclado |
| --- | --- |
| Moverse | A / D |
| Agacharse | Shift izquierdo (mantener) |
| Interactuar con puertas frontales y portales | W (tiene prioridad sobre el salto) |
| Colocar un refresco | E (pulsar) |
| Saltar y rebotar | W |
| Bajar por una plataforma fina | S (pulsar) |
| Apuntar y disparar | Flechas; combinar dos para diagonales (mantener para repetir) |
| Ampliar el minimapa al centro de la pantalla | TAB (mantener) |
| Overlay de terreno, percepción y cajas de actores | F10 |
| Tramos caminables y proyecciones de subida por perfil de 0,5, 1, 2 y 3 m, grafo aéreo y apagado | F11 (cíclico) |

Durante la partida, TAB se reserva al mapa y no alterna pantalla completa; con la consola abierta no amplía el mapa. Fuera de `GameScreen`, TAB sigue alternando pantalla completa con una pulsación nueva.

Las flechas apuntan y disparan en ocho direcciones; las teclas opuestas se cancelan por eje y, si no queda dirección, se conserva la última. El primer disparo disponible espera hasta 60 ms para permitir añadir la segunda flecha; una diagonal dispara inmediatamente. A/D mueven a Nyam y pueden volver a orientarlo 1 s después de soltar las flechas. El botón táctil de ataque dispara hacia donde mira Nyam. Las acciones de juego mantenidas se procesan por separado de las acciones puntuales del menú. `GamePad` envía las cuatro acciones táctiles de movimiento, ataque y salto a `RunRuntime`. En Desktop, `DebugConsole` ofrece `seed`, `restart`, `killall`, `destroyblocks`, `spawn`, `soda` y `stats`. `killall` pide la derrota de las criaturas activas y el estallido normal de las burbujas de la sala. `destroyblocks` dispara la reacción de destrucción de todos los bloques activos de la sala. `spawn list` muestra los IDs disponibles; `spawn 10` lanza un pickup de refresco. `soda <n>` fija la cantidad de refrescos de la run (entero no negativo, limitado por `PrototypeBalance.MAX_SODA_COUNT`) y `soda` consulta el contador. `stats` muestra los stats activos de Nyam. `stats <damage|range|cadence|power|speed> <valor>` modifica el stat durante la run y conserva el cambio al cambiar de sala. Las pruebas están en [PROTOTYPE.md](PROTOTYPE.md).

`room <nombre>` busca una pieza en todas las áreas compiladas y abre una run de una sola sala con el primer layout del catálogo. Todas sus puertas aparecen conectadas consigo mismas: al usarlas se vuelve a entrar por la misma puerta, conservando el estado de la sala. Nyam aparece inicialmente en la primera puerta con llegada válida; si no existe ninguna, usa el spawn inicial habitual. Por ejemplo, `room hoppers`. Si el nombre coincide con varias piezas, usa la ruta completa, como `room the_lobby/common/1x1/hoppers`. `restart` recarga la misma pieza y `seed <número>` vuelve al recorrido generado.

### Emisores de burbujas

Los emisores de `room-objects.tsx` se insertan como objetos de tile alineados a la rejilla, sin rotación: 2×1 tiles para N/S y 1×2 para W/E. La dirección viene del tipo de tile; `bubbleType` es una propiedad configurable, actualmente `EMPTY` (valor por defecto y único implementado). La arista opuesta a la dirección de salida es el segmento de boca, de dos tiles (1 m) de longitud. La huella debe quedar libre de colisión base, incluidas las variantes SOFT, y bloques destruibles. Los mapas antiguos conservan sus segmentos polyline con nombre `Bubble_<Type>_<Direction>`; el formato compilado sigue siendo el mismo. No hay parejas ni rutas `path`.

El compilador exporta `bubbleEmitters` con tipo y dirección enum, posición y longitud
en píxeles interiores. RoomLoader crea bocas inmutables con el margen implícito.
Cada actor con `BubbleEmitterComponent` genera una burbuja centrada tangencialmente en su segmento,
completamente fuera de la boca por su lado de salida; si el terreno impide alojarla,
omite esa emisión. Las otras entidades no bloquean el spawn. Los segmentos se
representan en azul con flecha de salida en el overlay provisional.

La propiedad opcional `intervalSeconds` indica el intervalo de esa boca en segundos
y debe ser finita y positiva. Por defecto se usa `PrototypeBalance.BUBBLE_EMISSION_SECONDS`
(3 s). La primera emisión ocurre tras ese intervalo y el temporizador se reinicia al
entrar en la room. No se emite durante la derrota. No hay límite adicional simultáneo ni
persistencia de burbujas entre rooms. El impulso inicial de salida decae; los
attractors siguen resolviendo su movimiento.

Las bocas `EMPTY` generan burbujas del tipo runtime `NORMAL`. `SPIKES` y `TORNADO`
quedan pendientes de diseño. El tipo de burbuja y la captura son independientes.
El componente de captura representa al cautivo y expone su especie mediante `BubbleCapture.getCreatureType()` para elegir las poses `CREATURE_<TYPE>_TRAPPED`.
La burbuja detecta el contacto de los actores que componen una caja de interacción
con burbujas. La caja se expresa en fracciones del cuerpo y se barre entre la
posición anterior y la actual. El protagonista usa una caja de la misma huella
que su cuerpo, con respuesta según el lado de contacto. Un efecto con respuesta
de estallido directo puede usar su propia caja desde cualquier lado. El rebote
se resuelve con las cajas físicas y tiene prioridad para ese contacto.

Los contactos y las cadenas siguen las reglas del [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

## IA de enemigos · primeros caminantes

Los IDs `WALKER`, `WALKER_B` y `WALKER_X` comparten patrulla, tamaño y anatomía, con sprites específicos para las tres carcasas y un cerebro por variante. La dirección inicial viene del layout. En Walkers, cada layout contiene las tres variantes. Las carcasas verde oliva, coral y verde con bolsa amarilla distinguen al base, al respondón y al explosivo según la [guía de arte](ART_GUIDE.md#criaturas-redondas-en-aseprite). El [documento de criaturas](CREATURES.md#criaturas-implementadas) describe su comportamiento. El estado de detonación crea un actor de explosión con la animación del atlas. El combate resuelve su impacto radial al crearlo y el actor se retira al terminar la animación.

### Consultas de terreno y capacidades compartidas

`TerrainQueries`, en `screen.game.room`, consulta la geometría del área. No depende de `Enemy`, facción, objetivo, estado ni contexto de run. Recibe un `CollisionWorld`, la geometría del cuerpo y una dirección explícita; no retiene ni modifica el rectángulo recibido. Las posiciones y distancias están en metros, con distancias no negativas. Cualquier entidad puede usarla, incluidos aliados y neutrales. Los comportamientos nuevos pasan su rectángulo de colisión existente sin crear uno por consulta.

- `hasSupportAt()`: cara de apoyo bajo un punto o bajo cualquier parte de un segmento horizontal con extremos ordenados de izquierda a derecha. Incluye suelo implícito y superficies de exclusión.
- `hasGroundAhead()`: aplica la consulta de apoyo al pie delantero tras un desplazamiento solicitado; el inset se proporciona explícitamente.
- `hasWallAhead()`: comprueba el recinto barrido y las caras laterales en las filas que ocupa el cuerpo completo.
- `hasClearanceOverWall()`: mide el muro desde los pies dentro de la distancia dada, limita anchura/altura y comprueba espacio sobre el despegue y el obstáculo. No comprueba grounded, habilidades ni estados; esas condiciones pertenecen a decisión/ejecución.
- `isAreaClear()`: rectángulo dentro del recinto que no cruza ningún segmento físico; ignora el relleno visual y permite ocupar el interior de una masa dibujada.

Las consultas recorren directamente filas y columnas afectadas, sin barridos por píxel, simulación, objetos temporales ni recorridos de toda la sala. Usan materiales, área jugable y tipos de colisión ya disponibles en `CollisionWorld`; no mantienen una segunda caché geométrica. Los cambios de caras siguen siendo visibles mediante `RoomInstance.setCollisionTypeAt()`. Esto no representa una medición de rendimiento en HTML/móvil.

`TileType` es la fuente de verdad de las caras físicas. La visión comprueba intersecciones con esas caras y no se oculta por terreno decorativo. La consulta de recinto no aplica la excepción específica del protagonista al atravesar parcialmente puertas abiertas.

El mapa de plataformas proyecta cada TOP hacia abajo hasta el primer apoyo de la misma columna. Agrupa apoyos por perfil de altura, separándolos también en los límites con caras laterales. F11 conserva las subidas y bajadas. `hasJumpClearance()` ignora TOP durante el ascenso y comprueba límites y paredes laterales. Las firmas de `AiQueries.findPlatformRise()` y `findPlatformDrop()` se mantienen; el cerebro sigue usando exclusivamente esa fachada.

### Proyección de movimiento

`MovementProjectionQueries.landingTime` recibe la velocidad inicial hacia arriba, el desnivel respecto al despegue y la gravedad positiva. Devuelve el tiempo en segundos hasta cruzar esa altura durante el descenso, o `NaN` si queda por encima del ápice. `AiQueries.projectLandingX` delega la proyección de X al volver a la altura de despegue, con velocidad horizontal constante. Las posiciones se expresan en metros, las velocidades en m/s y la gravedad en m/s². Las consultas de terreno comprueban después el espacio y el apoyo.

### Visión de actores

`VisionField` guarda alcance, pendiente y umbral de muestras. `RoomSimulationContext.currentPlayer()` entrega directamente el actor del protagonista durante la simulación, incluso si su colisión está suspendida. `AiQueries.canSeePlayer(observer, direction, field, eyeHeightFraction)` comprueba la visibilidad de Nyam desde los ojos del observador y devuelve `false` si Nyam está inactivo. `AiQueries.playerPosition(output)` escribe su centro X y la altura de sus pies y devuelve `true`, o devuelve `false` sin modificar `output` si Nyam está inactivo. `AiQueries.sense(observer, direction, baseChance)` recibe `SenseDirection` y devuelve una probabilidad ajustada por el mood de la criatura y el [Luck vigente de Nyam](CHARACTERS.md#stats-y-valores-iniciales) cuando este está a izquierda, derecha, arriba o abajo según la dirección indicada; no realiza la tirada. En horizontal compara centros y en vertical compara pies. El resultado se limita a 0–1. El cerebro combina el valor con sus otras condiciones y hace la tirada. `VisionQueries` comprueba el campo visual y `TerrainQueries.hasLineOfSight()` recorre las celdas y consulta su opacidad.

`AiQueries.gapWidthAtSpanEnd(actor, direction)` y `TerrainQueries.gapWidthAtSpanEnd(map, body, grounded, direction)` devuelven un `float` en metros, o `-1` cuando falta un hueco válido. Los anchos de `RoomPlatformMap.Span` también usan metros y admiten medios metros.

`AiQueries.platformBodyGapToPlayer(observer)` mide en metros la separación horizontal entre el observador y Nyam apoyados en el mismo tramo caminable según el perfil de altura del observador. Devuelve cero si las cajas se tocan o se solapan en X, y `-1` si Nyam está inactivo, falta apoyo o el tramo es distinto.

### Navegación aérea

`AiQueries.playerCenter(Vector2 output)` escribe el centro del cuerpo de Nyam activo y devuelve `true`. Si está inactivo, devuelve `false` sin modificar el vector. `AiQueries.nextAirwayTileToPlayer(Actor observer, Vector2 output)` devuelve el siguiente punto de tile alcanzable hacia Nyam, su última posición válida en el grafo o un nodo de recuperación cuando la criatura queda fuera del grafo. Devuelve `false` si no hay destino alcanzable. La sala comparte un `OpenTileGraph` entre vuelo y refrescos. El grafo usa la vista `FULL_CELL` y conecta hasta cuatro vecinos ortogonales por tile libre. La revisión de colisión invalida las conexiones. `AirNavigation` calcula por anchura un único campo de distancias y siguientes pasos cuando cambia la tile válida de Nyam o la revisión. Si Nyam sale del grafo, conserva su última posición válida. La consulta de vuelo comprueba la caja del actor con `TerrainQueries` y `FULL_CELL` y toma el camino directo si está despejado. El punto se deriva del ID del actor y el índice de la tile con margen para toda su caja física, y el centro de tile sirve como alternativa si el punto preferido queda bloqueado. Dentro de la tile de destino se aproxima al centro exacto de Nyam. `AirRecoveryComponent` permite salir temporalmente por las caras originales de una tile ocupada durante una recuperación, y aplica de nuevo `FULL_CELL` al alcanzar una posición libre. Si no hay salida física o la criatura no persigue, corrige la posición hacia el nodo libre más cercano. F11 dibuja los nodos y conexiones del grafo de sala.

`CreatureFactory` agrupa las rojas de cada `ActorWorld` en un único `RedFlySwarm`, compartido mediante `RedFlySwarmMember`, sin actor central adicional. El grupo mantiene sus miembros, la líder disponible más antigua y la fase de la órbita. Cada miembro actualiza la elección antes de su cerebro; solo la líder avanza la fase y ejecuta `AirRecoveryComponent(false)` para corregir una posición ocupada al asumir el mando. `AirOrbitState` dirige a la líder con `nextAirwayTileToPlayer` y a las seguidoras hacia sus puestos geométricos, sin consultas individuales de rutas ni separación local que distorsione el círculo. `MosquitoBrain` registra únicamente el vuelo continuo. `RedFlySwarm` selecciona `FULL_CELL` para la líder y `ROOM_BOUNDS` para las seguidoras. `MOSQUITO_LEADER_SPEED` configura el avance de la líder, `MOSQUITO_ORBIT_SPEED` limita la velocidad de las seguidoras hacia sus puestos y `MOSQUITO_ORBIT_RADIANS_PER_SECOND` configura el giro. Las capturadas mantienen su pertenencia al grupo y su puesto hasta la retirada definitiva; al disponer de una líder vuelven hacia el puesto móvil desde donde sean liberadas. Las reglas y los valores provisionales pertenecen a [Criaturas](CREATURES.md#navegación-aérea). `AiQueries.steerAirMovement(Actor observer, Vector2 desiredVelocity, float dt, float maxSpeed, Vector2 output)` escribe una velocidad ajustada a partir de la dirección deseada, la duración del paso, el límite de velocidad y las moscas activas próximas. La separación local se combina con el avance, valida el desplazamiento respecto al terreno y permite continuar si no hay desvío libre. Durante la aproximación final suaviza la atracción para espaciar el grupo. `AirPursuitState` y `AirHoverState` usan la consulta. La mosca negra solo se aparta de otras moscas; las rojas mantienen su formación sin aviso ni carga. Cada actor controla su movimiento sin resolución de solapes entre hermanas.

## Presentación de burbujas y cautivos

`BubbleRenderer` compone la pose `trapped` de la especie bajo la textura translúcida de la burbuja. Las regiones de captura se exportan recortadas a su contenido visible. El cautivo se dibuja a escala nativa o se reduce para caber en el 76 % del diámetro menor de la burbuja. Así la presentación también admite la caja reducida usada cuando una captura se forma en un paso estrecho.

Las regiones `BUBBLE_COLD`, `BUBBLE_WARM` y `BUBBLE_HOT` siguen las fases de vida existentes. `BubbleMotor.isBeingPushed()` consulta el empuje lateral pendiente o aplicado para seleccionar `BUBBLE_PRESSED`, orientada hacia el lado de presión. `BUBBLE_BURST` sigue `getBurstElapsed()` y la duración de estallido existente. `BUBBLE_EXPIRE` ocupa los últimos 0,3 s antes de la caducidad. Durante la expiración el cautivo sigue visible hasta que la captura se resuelve. Las texturas se cargan desde `game.atlas` en el grupo GAME de `MediaManager`.

### Presentación modular del escenario

En las rooms con arte manual, `RoomRenderer` dibuja el terreno con `RoomAutotileRenderer` según el [contrato de terreno automático](#terreno-automático-de-las-rooms). Los mapas anteriores sin ese arte conservan el renderer histórico basado en `RoomTileCatalog`, bordes y máscaras físicas.

Los temas de terreno versionados se encuentran en `assets/data/game/themes/<theme>/` y se enumeran en `themes/catalog.json`. `MediaManager.GAME` carga sus atlas. Cada room elige su tema mediante `terrainTheme`. Fondo y perímetro conservan sus renderers independientes. Las convenciones de capas pertenecen a la [guía de arte](ART_GUIDE.md#estudio-de-terreno-temático-de-32×32).

#### Proyección inicial y retícula de fondo

`RoomBackgroundRenderer` dibuja el panorama continuo a 64 px por metro, anclado a la esquina inferior izquierda del interior de la room. Recorta UV y dimensiones visibles cuando la sala es menor, prolonga el cielo uniforme cuando es más alta y superpone la máscara transparente en paneles de 1×1 m. Conserva una región parcial de medio panel para laboratorios antiguos con dimensiones impares, sin imponer nuevas restricciones al cargador de mapas. La retícula queda anclada a la room durante el movimiento de cámara.

El paisaje del área usa el mismo origen local en cada room. El encuadre relacionado entre rooms vecinas, el parallax y el contenido animado quedan pendientes. En salas más anchas que los 18 m del panorama, el espacio adicional también muestra el cielo de relleno. No se repite ni se estira la imagen. Las fuentes y dimensiones pertenecen a la [guía de arte](ART_GUIDE.md#pantallas-de-fondo-de-un-metro).

#### Composición del perímetro

`RoomRenderer` delega el marco en `RoomPerimeterRenderer`, que recibe el atlas seleccionado, los slots enlazados de `PlacedRoom` y una seed visual independiente de la composición de tiles. `RoomPerimeterLayout.compose(RoomInstance)` recorre cada lado del margen implícito, reserva huecos solo para puertas laterales con enlace y cubre los tramos libres con piezas ponderadas que caben. Coloca una esquina por vértice. No se generan lámparas ni halos; la composición mantiene la franja crema del marco simplificado.

`RunRuntime` dibuja `RoomDoorRenderer` después del escenario y antes de los actores. Solo aparecen conectores enlazados. El estado visual depende del combate. Las laterales de 48×128 px se anclan a la línea del conector: 32 px hacia el exterior y 16 hacia el interior, reflejadas para E. Las frontales de 64×64 px coinciden con el rectángulo de Tiled. Los portales internos también se dibujan en su huella de 64×64 px. El dibujo no añade una caja física al marco que sobresale.

El renderer guarda las colocaciones y regiones reflejadas para su room. Mantiene el grosor de una celda del perímetro y no modifica colisiones ni conectores. La longitud de cada tramo se deduce de su tamaño en tiles. Cada variante pesa 1.

#### Sombras del terreno y halos

`RoomRenderer` dibuja el fondo, cuatro siluetas negras del relleno y los remates físicos desplazadas verticalmente 2, 4, 6 y 8 px, las tres capas de terreno a color, y finalmente el perímetro. Las opacidades provisionales son 0,10, 0,07, 0,04 y 0,02. La sombra procede del alpha de los sprites, sin consultar iluminación ni modificar geometría de simulación. El estado de color del batch se restaura antes del terreno.

`RoomPerimeterRenderer` dibuja únicamente la estructura con las texturas del atlas de entorno; no crea texturas propias ni aplica luces o mezcla aditiva.
