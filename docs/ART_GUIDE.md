# Nyam Nyam — Guía de arte y escala visual

Fuente de verdad de la **escala visual y las convenciones de producción de arte**. El diseño jugable pertenece a [GAME_DESIGN.md](GAME_DESIGN.md), la arquitectura a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md) y el alcance de implementación a [PROTOTYPE.md](PROTOTYPE.md). Esta guía no modifica colisiones, cámara ni tareas en curso.

## Base de producción provisional

**Personajes normales con canvas nativo de 36×36 px**. Nyam usa una silueta redonda continua, manos pequeñas y pies cortos. Mantener el encuadre actual como referencia de las pruebas de arte. Esta base procede de las comparativas visuales aportadas por el autor; se revisará si las animaciones o nuevas pruebas de gameplay lo requieren.

El canvas incluye transparencia: no implica una silueta de 36 px de ancho ni una hitbox de ese tamaño. Diseñar primero para legibilidad, personalidad y espacio disponible en escena.

## Referencia técnica actual

La escala visual usa 32 px por metro. Cada tile de terreno mide 16×16 px y representa 0,5×0,5 m. El canvas de personajes conserva su tamaño nativo al cambiar la cuadrícula. Nyam usa esa escala nativa. Los 27 px visibles de su primera pose de reposo representan 0,84375 m de altura dentro del canvas de 1,125×1,125 m. La respiración y las demás poses pueden variar esa silueta. El contrato de conversión pertenece a [las unidades de simulación](REMAKE_DIRECTION.md#unidades-de-la-simulación).

Para integrar un sprite, consultar la [cámara](REMAKE_DIRECTION.md#cámara), el [cuerpo de Nyam](REMAKE_DIRECTION.md#materiales-y-doble-salto) y la [geometría de salas](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales).

Comprobar alineación al suelo, centrado y márgenes transparentes al integrar el frame. Conservar la caja física vigente al cambiar el canvas del sprite. Los menús legacy sirven como referencia histórica.

## Comparativas anteriores del bípedo

El personaje anterior dedica casi toda su silueta a la cara: funciona como una cabeza con patas. Un bípedo con torso, brazos y rasgos propios necesita repartir ese mismo espacio.

Según las pruebas aportadas, se compararon versiones aisladas de 96×96, 48×48 y 32×32, y tamaños en escena actual, 36×36, 40×40 y 48×48:

- **96×96:** conserva detalle y personalidad; útil como referencia, retrato o promo, sin usarlo directamente a ese tamaño en gameplay normal.
- **48×48:** buena lectura, pero más presencia y menos aire en la sala. 40×40 también aumenta esa presencia respecto a 36×36.
- **32×32:** viable, con menos margen para una anatomía bípeda y rasgos adicionales.
- **36×36:** equilibrio elegido para producción. La muestra tenía una silueta aproximada de 28×34 px dentro del canvas, aun sin ajuste manual nativo. No es una caja obligatoria para todos los sprites.

Son observaciones visuales, no una medición final de todas las animaciones ni del rendimiento.

## Lenguaje de los glotones

Criaturas caricaturescas y cómicas. El contexto narrativo y el tono del mundo se definen en [GAME_DESIGN.md](GAME_DESIGN.md#p1--premisa-global). Nyam toma como referencia un glotón redondo, con cabeza y barriga en una masa continua. Los rasgos dominantes son las orejas caídas, el mechón crema, los colmillos y la baba. Las criaturas se revisarán por especie para conservar su personalidad y su lectura en combate.

- En Nyam, la masa redonda ocupa casi toda la silueta. Manos y pies acompañan las poses y dejan reconocible el contorno.
- Cuerpo y barriga simples, brazos y piernas cortos, pies mínimos.
- Cara, silueta y postura por delante de detalles internos: ojos grandes, boca clara y dientes simplificados.
- Baba, lengua, babero u otros detalles solo cuando aporten lectura. Uno o dos píxeles bien colocados pueden bastar.

### Base compartida y diferencias

Los glotones deben sentirse de una misma especie base. Compartir claridad de masas, escala de ojos, línea de suelo, outline, familia de expresiones y sombreado. La coherencia anatómica de Isaac es una referencia, no una plantilla que reproducir.

Cada personaje se apoya en **uno o dos rasgos distintivos**: color, orejas, alas, lengua, colmillos, antenas, cuernos, cola, manchas o accesorio. Las variaciones funcionales deben seguir siendo reconocibles sin romper la base común.

Un objeto característico puede diferenciar a un glotón: pañuelo, caramelo, cucharita, corona o bollo son ejemplos, no asignaciones cerradas. No imponer el mismo objeto a todos ni recargar el canvas con accesorios.

## Producción y animación

- El arte grande puede servir de concepto. Al adaptarlo a la escala de producción, simplificar y ajustar los píxeles directamente.
- Validar silueta y contraste sobre fondos de gameplay, en movimiento y con HUD; no solo sobre un fondo neutro o con zoom del editor.
- Mantener anclaje al suelo, posición de ojos y centro visual consistentes en las poses neutras y entre personajes. Los desplazamientos expresivos de una animación deben ser intencionales, sin vibración accidental entre frames.
- Base de animaciones propuesta: `idle`, `run`, `jump`, `fall`, `attack`, `hurt`. Es una lista artística; no exige nuevos nombres de estado o regiones de atlas. Verificar el contrato existente antes de exportar.
- Revisar especialmente rasgos de ataque y deformaciones: la lengua, alas o efectos pueden necesitar frames/elementos adicionales; no ampliar por ello todos los frames sin evaluar el caso.

| Familia de arte | Orientación de producción |
| --- | --- |
| Glotones normales | [Base de producción](#base-de-producción-provisional) |
| Enemigos pequeños o simples | 36×36 o menos según rol; no obliga a cambiar todos los enemigos actuales |
| Especiales / minibosses | Considerar 48×48 o 64×64 si el diseño lo requiere |
| Bosses nuevos | Tamaño por caso: 64×64, 96×96 o mayor; no redefine sus dimensiones lógicas actuales |
| Retratos, selección, UI y promo | Piezas independientes de mayor resolución, por ejemplo 64×64 o 96×96 |

El tamaño contenido ayuda a limitar superficie de frames, memoria de texturas y trabajo de dibujo. El coste real también depende de número de frames, atlas y efectos: **36×36 no es por sí solo una garantía de rendimiento HTML/móvil**.

## Validación pendiente

Probar el primer personaje nativo con animaciones dentro del encuadre actual, sobre fondos representativos y en móvil. Revisar lectura de cara y rasgo dominante, diferenciación entre personajes, alineación con suelo/colisión y espacio visual durante el combate. Reajustar esta guía si esas pruebas lo piden; no aumentar cámara o hitbox automáticamente para acomodar el arte.

## Estudio de terreno temático de 16×16

La nueva prueba visual de [R&D](../art_files/environment/themes/rd/README.md) reúne
las piezas de un tema en un único `rd.aseprite`, con canvas de 16×16, un frame y
una capa por pieza dentro de los grupos `base`, `border` y `collision`, sin tags.
La base busca continuidad sin marcos
entre celdas; el borde fino delimita el contorno decorativo y el remate físico
marca solo las caras que bloquean. Las variantes de base admiten frecuencias
distintas; el catálogo de R&D usa 80/9/6/5 como pesos iniciales.

Esta dirección permite terreno tematizado independiente de los paneles de fondo:
R&D usa metal y otro tema podrá usar tierra y hierba. El Aseprite de R&D ya alimenta el renderer de terreno por caras; el montaje
se conserva como muestra visual. Los módulos grandes de la primera pasada quedan como referencia. Los detalles de recorte,
capas y muestras nativas/ampliadas pertenecen al README del estudio.

La prueba de autoría de `intro.tmx` añade las paletas técnicas
[`terrain-16.tsx`](../art_files/stages/room-tools/terrain-16.tsx) y
[`collision-16.tsx`](../art_files/stages/room-tools/collision-16.tsx).
`terrain` usa relleno gris y 16 combinaciones de borde fino negro, incluidos
ninguno y los cuatro lados; `collision` contiene siete combinaciones rojas de
superior, izquierda y derecha sobre transparencia. Borrar una celda de colisión
equivale a ninguna cara. Las propiedades `borderMask` (T=1, R=2, B=4, L=8) y
`collisionMask` (T=1, L=2, R=4) definen las piezas de autoría que lee el compilador. Se regeneran con
`python3 tools/create_terrain_palettes.py`.

El mapa conserva su capa `room` oculta y bloqueada; las capas nuevas reproducen
la silueta que había pintada, con contorno exterior fino y colisión superior
como ejemplo inicial. Se pueden editar independientemente para dibujar bordes
internos o paredes. El compilador lee las dos capas nuevas y deja `room` solo como referencia
cuando ambas están presentes.

## Nyam redondo en Aseprite

La [referencia de diseño](../art_files/actors/nyam/design-reference.png) define la masa redonda, las orejas caídas, el mechón y la barriga crema, los dos colmillos y la baba. La [hoja generada](../art_files/actors/nyam/reference-sheet.png) y su [prompt](../art_files/actors/nyam/reference-sheet.prompt.txt) conservan el origen de las poses. La adaptación usa 36×36 px con apoyo en y=35 y orientación derecha.

La [fuente editable](../art_files/actors/nyam/nyam.aseprite) usa 100 ms por frame como referencia y contiene 32 frames con los tags `idle`, `run`, `jump`, `fall`, `fire`, `eat`, `hurt`, `dead`, `crouch`, `crawl`, `side`, `top` y `bottom`. La [hoja de poses](../art_files/actors/nyam/poses.png) permite revisar la silueta a resolución nativa. Los tags de agachado y avance bajo tienen dibujos propios. Los cantos laterales, la plataforma superior y el rebote sobre burbuja usan poses diferenciadas.

Editar las poses dentro de esos tags manteniendo el canvas y el apoyo. Desde la raíz, ejecutar `python3 tools/export_nyam.py` con Aseprite disponible en PATH. El exportador genera `assets/data/game/nyam.png` y actualiza sus regiones `PLAYER_NYAM_*` en `game.atlas` desde los tags y posiciones exportados. Se puede modificar el número de frames de cada tag. El renderer reproduce el gesto completo de disparo y comida dentro de sus respectivas ventanas de presentación.

Para actualizar la hoja de revisión, ejecutar `aseprite -b art_files/actors/nyam/nyam.aseprite --sheet art_files/actors/nyam/poses.png --sheet-type rows --sheet-columns 8`. La fuente de verdad editable es el archivo Aseprite. La hoja generada conserva la referencia inicial.

El beam conserva su [fuente Aseprite](../art_files/actors/nyam/beam.aseprite) con los tags `flight` e `impact`. Se exporta como hoja horizontal de frames de 32×32 px en `assets/data/game/nyam-beam.png`.

La limpieza retira el cuerpo bípedo anterior, sus comparativas y previews y los assets del mordisco retirado. La fuente de Nyam conserva sus poses y su escala al exportar las criaturas.

## Criaturas redondas en Aseprite

La [guía visual](../art_files/actors/creatures/reference/design-reference.png) define las cinco especies actuales de esta pasada. Walker es un ratoncito crema y lavanda, Walker B usa coral y expresión enfadada, Walker X es una bolita amarilla moteada con mecha, Hopper es un glotón redondo con orejas largas y Boof una masa crema con manchas moradas y una lengua grande.

La [comparativa estática](../art_files/actors/creatures/comparison.png) y la [comparativa animada](../art_files/actors/creatures/actions.gif) muestran Nyam, Walker, Walker B, Walker X, Hopper y Boof de izquierda a derecha, a la misma escala de píxeles por metro. La carpeta [reference](../art_files/actors/creatures/reference) conserva las hojas generadas con ImageGen y los prompts usados.

| Especie | Canvas Aseprite | Altura visible de reposo | Frames |
| --- | --- | --- | --- |
| Walker | 32×32 px | 18 px, equivalentes a 0,5625 m | 17 |
| Walker B | 32×32 px | 18 px | 22 |
| Walker X | 32×32 px | 18 px, incluyendo la mecha | 22 |
| Hopper | 40×40 px | 27 px, la altura de Nyam | 32 |
| Boof | 52×52 px | 32 px, equivalentes a 1 m | 25 |

Los canvas incluyen margen para las orejas, la lengua y los avisos. El tamaño visible lo determina la silueta. Todos los frames usan 32 px por metro y apoyo en el borde inferior del canvas. Las [dimensiones físicas](REMAKE_DIRECTION.md#materiales-y-doble-salto) pertenecen a la simulación.

Las [fuentes editables](../art_files/actors/creatures) conservan los tags de comportamiento existentes. Todas incluyen `idle`, `walk`, `hurt`, `dead` y dos poses `trapped`. Walker añade `rush`. Sus variantes añaden `warn`, `charge` y `recover`. Hopper y Boof tienen poses de ascenso y caída. Boof conserva ocho poses de reposo con respiración y movimiento de lengua. La pose `dead` es el cuerpo ya derrotado que usa el efecto de remate al aterrizar. La cadencia visual es de 100 ms por frame.

Después de editar las fuentes, ejecutar `python3 tools/export_creatures.py` con Aseprite en PATH. El exportador valida las cinco especies y el Dummy antes de escribir los PNG y las regiones `CREATURE_*` del atlas. Las regiones `trapped` se recortan a su contenido visible para que el renderer de burbujas las centre sin depender de los márgenes del canvas. Comparte el compilador de atlas con `tools/export_nyam.py`. El Dummy conserva su canvas de 22×48 px y sus nueve poses normales, y añade dos poses compactas de captura.

## Burbujas y poses de captura

La [referencia](../art_files/actors/bubbles/reference/design-reference.png) define el cristal lavanda, los brillos blancos y las poses compactas de los cautivos. La [fuente Aseprite](../art_files/actors/bubbles/bubbles.aseprite) tiene 24 frames de 48×48 px con un círculo de reposo de 32 px de diámetro. El margen restante permite dibujar gotas y destellos del estallido. Los tags `cold`, `warm`, `hot` y `pressed` tienen tres poses cada uno. `burst` y `expire` tienen seis poses cada uno.

La [hoja nativa](../art_files/actors/bubbles/poses.png) permite revisar las fases. El interior queda transparente con un lavado de cristal tenue para leer el cautivo dibujado por debajo. El render centra el círculo sobre la caja de la burbuja y adapta toda la composición cuando la captura ocupa un cuerpo más pequeño. La selección y duración de las fases en juego siguen el [contrato de presentación](REMAKE_DIRECTION.md#presentación-de-burbujas-y-cautivos).

Las [poses de captura generadas](../art_files/actors/creatures/reference/trapped.png) se importaron al tag `trapped` de cada fuente de criatura. Cada tag contiene una pose encogida y otra de forcejeo. El renderer las reproduce a 200 ms por frame y ajusta las poses al interior del aro. La [comparativa estática](../art_files/actors/bubbles/captures.png) y la [animada](../art_files/actors/bubbles/captures.gif) muestran Walker, Walker B, Walker X, Hopper, Boof y Dummy, de izquierda a derecha.

Después de editar el cristal, ejecutar `python3 tools/export_bubbles.py`. Después de editar cautivos, ejecutar `python3 tools/export_creatures.py`. Ambos actualizan las regiones del atlas desde las fuentes Aseprite. La hoja inicial y los prompts de ImageGen se conservan en [reference](../art_files/actors/bubbles/reference) y en el [prompt de captura](../art_files/actors/creatures/reference/trapped.prompt.txt).

## Paneles neutros del parque

### Puertas peatonales

La [fuente generada de puertas](../art_files/environment/doors/reference/park-doors-source.png) toma la puerta lateral aprobada como un paso en el canto del perímetro: placa asimétrica, marquesina corta con franjas ámbar, luz de acceso y abertura oscura hacia el lado de salida. La frontal conserva la misma familia de materiales y muestra la entrada completa dentro de la sala. Son puertas ordinarias del parque que se cierran con una persiana vertical. La fuente única [doors.aseprite](../art_files/environment/doors/doors.aseprite) tiene un lienzo de 64×64 px, un frame y cuatro capas: `side_open`, `side_closed`, `front_open` y `front_closed`. Las laterales ocupan los primeros 24×64 px y las frontales 64×64 px. Se exportan también las capas ocultas con `tools/export_door_layers.lua`, invocado por el exportador de entorno. Los marcos nominales son de 8 px, conservando el marco profundo lateral. La lateral ocupa 16 px sobre el marco de room y sobresale 8 px hacia dentro sin añadir colisión. La guía de importación en `reference/` documenta el recorte original anterior a esta unificación.

`tools/export_environment.py` valida los cuatro canvas y los incorpora a `environment-doors.png` y `environment.atlas`. La lateral E refleja horizontalmente la fuente W. La frontal es una primera propuesta que debe revisarse jugando.

La primera pasada, ahora histórica, distinguía tres familias. Las tiles son el esqueleto industrial común del parque, construido sobre celdas de 16×16 px / 0,5 m. Los paneles son pantallas de fondo de 1×1 m que mostrarán paisaje y contenido del mundo. Las superficies son los acabados temáticos de las partes superiores expuestas, como hierba o nieve. Las tiles usan el catálogo estructural y el fondo usa ya paneles de 1×1 m. El perímetro usa una familia propia de tramos industriales y lámparas superpuestas, independiente de las tiles interiores.

SOLID es una masa estructural gris carbón ligeramente violácea. PLATFORM y SLAB son repisas que se despliegan desde el borde superior de un panel, la primera con anclajes ligeros y la segunda con frontal cerrado. Los detalles interiores pueden abarcar varias celdas; se evitan biseles completos repetidos en cada celda de una pieza grande. Los contornos y la tapa clara se superponen según las caras expuestas. La tapa es neutra en esta pasada. El documento externo de brainstorming y las ilustraciones son referencias, no contratos de medidas o colisión.

### Catálogo de módulos estructurales

El [catálogo de autoría](../art_files/environment/tiles/catalog.json) es la fuente de verdad de las piezas y sus frecuencias. Cada entrada declara un ID, archivo Aseprite, material, ancho y alto en celdas, y peso positivo. La primera biblioteca contiene 14 diseños SOLID y seis repisas PLATFORM/SLAB, con piezas pequeñas, placas largas, rejillas, tapas y refuerzos. La [propuesta visual](../art_files/environment/prototypes/structural-modules-v1.png) conserva el origen de la dirección, no las medidas finales de cada sprite.

Cada [fuente Aseprite](../art_files/environment/tiles) contiene un solo frame con canvas exacto de ancho×16 por alto×16 px, sin recorte. Su nombre coincide con el ID del catálogo. La estructura interior se dibuja sin la tapa clara superior: esa tapa se aplica a las superficies expuestas. Las repisas tienen altura de una celda y transparencia bajo el mecanismo. Su ancho puede crecer sin cambios en Java. Los anclajes y el frontal dibujado no añaden volumen físico.

Para añadir un diseño, crear su fuente Aseprite, registrar la entrada en el catálogo y ejecutar `python3 tools/export_environment.py`. El exportador empaqueta automáticamente todas las piezas en `environment-modules.png`, incorpora sus regiones al atlas y genera el catálogo de runtime. No hay lista de IDs o tamaños en Java. Cada material necesita una pieza 1×1 con peso positivo para completar cualquier geometría. El peso elige entre las piezas de mayor área que encajan en el punto actual; las piezas menores completan los huecos.

La [fuente de contornos](../art_files/environment/tiles/edges.aseprite) conserva 16 variantes `edge` y cuatro remates de cada repisa, `platform_end` y `slab_end`. En los contornos, el índice es una máscara de cantos expuestos, arriba=1, derecha=2, abajo=4 e izquierda=8. En las repisas, extremo izquierdo=1 y derecho=2. Son variantes estáticas, no animaciones. Los contornos solo ocupan los bordes, sin rellenar el interior del módulo.

El mismo exportador conserva la [fuente de fondo y perímetro](../art_files/environment/panels/panels.aseprite), con sus capas `Screen` y `Hardware`. Sus antiguos dibujos SOLID/PLATFORM/SLAB se mantienen en la fuente inicial, pero el renderer utiliza ahora el catálogo estructural. `MediaManager.GAME` carga las páginas por `environment.atlas`, con filtrado nearest. La [composición estática](../art_files/environment/tiles/room-preview.png) muestra la geometría de intro con módulos elegidos por el compositor y Nyam como referencia, sin overlays ni los demás actores del runtime.

### Pantallas de fondo de un metro

La [fuente de las pantallas](../art_files/environment/background/displays.aseprite) tiene canvas de 32×32 px y dos tags estáticos, `off` y `glass`. `off` es el cristal apagado opaco. `glass` es una máscara transparente con lavado tenue, junta de un píxel y una pequeña unión en la esquina. La máscara se repite cada dos celdas de terreno; no contiene fragmentos del paisaje. El render actual usa la versión encendida sobre el panorama continuo.

El [paisaje de prueba](../art_files/environment/background/forest.aseprite) es un frame editable de 576×256 px. Su [referencia generada](../art_files/environment/background/reference/forest-panorama.png) y el [prompt](../art_files/environment/background/reference/forest-panorama.prompt.txt) conservan la procedencia de ImageGen. Se adaptó en Aseprite a la escala nativa. El bosque y el parque lejano son material de prueba visual, sin fijar una temática definitiva de mundo. El borde superior contiene cielo uniforme para poder prolongarlo en rooms altas.

El exportador de entorno también genera `environment-displays.png` y `environment-landscape.png`, con regiones `ENV_DISPLAY_OFF`, `ENV_DISPLAY_GLASS` y `ENV_LANDSCAPE`. Editar sus fuentes y ejecutar `python3 tools/export_environment.py`. La [comparación nativa](../art_files/environment/background/comparison.png) y la [vista encendida](../art_files/environment/background/room-preview.png) muestran los mismos módulos de intro y Nyam a escala real. La [mockup aprobada](../art_files/environment/prototypes/background-panels-comparison-v1.png) conserva la exploración previa.

### Adaptación de módulos generados con ImageGen

La segunda pasada adapta directamente la [hoja generada](../art_files/environment/tiles/reference/generated-structures-v2.png), siguiendo la [referencia del boceto reducida a 640 px](../art_files/environment/tiles/reference/target-room-640.png). El [prompt](../art_files/environment/tiles/reference/generated-structures-v2.prompt.txt) conserva la dirección de volumen, materiales y luz. Los [recortes y tamaños](../art_files/environment/tiles/reference/generated-structures-v2.import.json) documentan la importación en Aseprite. La fuente editable final sigue siendo cada archivo Aseprite del catálogo.

Esta prueba sustituye seis diseños: `solid_cross` de 32×48, `solid_grille` de 32×32, `solid_large` y `solid_service` de 48×32, y `platform_4` y `slab_4` de 64×16 px. Se recorta cada pieza de la hoja, elimina el residuo exterior de baja opacidad y reduce en Aseprite. La adaptación conserva las masas y sombras de la imagen generada. No se redibujan los refuerzos mediante líneas programáticas. El resto del catálogo mantiene la primera pasada para poder contrastar el resultado antes de extender esta dirección.

La tapa común se extrae de la repisa generada y reemplaza las tres filas superiores de los contornos con superficie expuesta. Las tapas de los bloques quedan fuera de sus recortes interiores y las de las repisas se separan después de reducirlas, evitando tapas luminosas en juntas internas de SOLID. Los IDs, dimensiones, pesos y reglas de colocación del catálogo se conservan.

La [familia a tamaño nativo](../art_files/environment/tiles/generated-family-v2.png) muestra las seis piezas con la tapa superpuesta. La [comparación de la room](../art_files/environment/tiles/generated-family-v2-comparison.png) presenta la versión anterior arriba y la adaptación nueva abajo, con la misma composición. La [vista actual](../art_files/environment/background/room-preview.png) permite revisar su lectura junto a Nyam. El siguiente paso artístico es validar este acabado antes de aplicarlo a las demás fuentes.

### Contraste del paisaje y del cristal

La primera comparación de contraste mantiene intactas las formas del paisaje y las tiles. La [comparativa nativa](../art_files/environment/background/contrast-comparison.png) muestra, de arriba abajo, el original, una variante suave y una variante más luminosa. Esta última queda activa para probar su separación con las estructuras oscuras y Nyam.

`forest.aseprite` conserva el original oculto, la alternativa suave oculta y el ajuste luminoso visible. Para cambiar el acabado, activar solo una de esas capas y exportar el entorno. El ajuste modifica los valores y la separación cromática del paisaje sin redibujar sus elementos. `displays.aseprite` conserva `off` y suaviza únicamente la máscara `glass`: menor lavado oscuro, juntas menos opacas y pequeños brillos de unión. El contraste final necesita validación en movimiento y con actores y FX, además de la comparación estática.

### Marco modular y luces independientes

La [referencia generada](../art_files/environment/perimeter/reference/frame-source.png), su [prompt](../art_files/environment/perimeter/reference/frame-source.prompt.txt) y los [recortes](../art_files/environment/perimeter/reference/frame-source.import.json) documentan la producción con ImageGen y la reducción en Aseprite. La familia conserva tres bandas, placa exterior, canal de servicio oscuro y labio interior. Las seis fuentes de tramos tienen longitudes de 1, 2 y 3 celdas, con orientación horizontal y vertical. La fuente de esquina ocupa una celda. La [hoja nativa](../art_files/environment/perimeter/pieces.png) muestra la familia.

El [catálogo de autoría](../art_files/environment/perimeter/catalog.json) declara los diseños, longitudes y pesos de cada eje, la esquina y los overlays de lámpara. Cada fuente contiene un frame sin recorte. Un tramo horizontal de N celdas mide N×16 por 16 px y uno vertical 16 por N×16 px. Una pieza de una celda por eje garantiza que se pueden cerrar todos los tramos. Añadir otra variante o longitud requiere arte y catálogo, seguido de `python3 tools/export_environment.py`, sin registrar IDs en Java.

Los tramos no contienen luces. Las lámparas horizontal y vertical se dibujan sobre canvas transparentes de 16×16 px. La horizontal se ancla en (2,3), dentro de la banda de huecos de la placa, y la vertical en (8,2), dentro del canal lateral. El catálogo define `spacingTiles` y `offsetTiles`, actualmente 8 y 4. La distribución es regular y no depende de la longitud ni del diseño de los tramos. La versión actual coloca lámparas solo en el borde superior, omitiendo posiciones junto a las esquinas. Las fuentes verticales se conservan en el catálogo, pero no se colocan. Esquinas y tramos se reflejan para orientar el labio hacia el interior. El grosor del perímetro y las transiciones conservan sus medidas actuales.

La [comparación](../art_files/environment/perimeter/comparison.png) muestra el marco anterior arriba y el nuevo abajo. La [vista actual](../art_files/environment/perimeter/room-preview.png) usa las colocaciones del compositor de Java y las fuentes nativas, sin overlays de debug. No incluye todavía vegetación, cables ni deterioro adicional.

### Sombras verticales y halo de las luces

La presentación añade una sombra negra suave a partir del alpha de los módulos del terreno, desplazada solo hacia abajo. Se dibuja sobre las pantallas y detrás de todas las tiles, sin desplazamiento horizontal ni modificación de sus fuentes. La primera prueba usa cuatro pasos de 2 px con opacidades decrecientes. Las siluetas transparentes de las repisas conservan sus huecos.

Las lámparas del borde superior usan una [máscara editable de halo](../art_files/environment/perimeter/glow.aseprite), de 64×32 px. El renderer aplica color ámbar y mezcla aditiva, conservando el tubo luminoso por encima. El halo queda recortado al límite exterior superior del marco. El exportador añade `environment-lighting.png` a `environment.atlas`. La [comparación estática](../art_files/environment/perimeter/lighting-comparison.png) permite revisar la dirección del efecto; la intensidad final necesita validación jugando. La dirección variable de sombras según focos queda como posibilidad por explorar.
