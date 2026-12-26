# Nyam Nyam — Guía de arte y escala visual

Fuente de verdad de la **escala visual y las convenciones de producción de arte**. El diseño jugable pertenece a [GAME_DESIGN.md](GAME_DESIGN.md), la arquitectura a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md) y el alcance de implementación a [PROTOTYPE.md](PROTOTYPE.md). Esta guía no modifica colisiones, cámara ni tareas en curso.

## Base de producción provisional

**Arte del área a 64 px por metro; Nyam usa actualmente un canvas de 72×72 px**. Las dimensiones de las texturas determinan su tamaño visual; no hay un canvas fijo en metros que fuerce todas las poses al mismo tamaño. Nyam usa una silueta felina bípeda, cabeza grande, torso pequeño, manos pequeñas y pies cortos. Mantener el encuadre actual como referencia de las pruebas de arte. Esta base procede de las comparativas visuales aportadas por el autor; se revisará si las animaciones o nuevas pruebas de gameplay lo requieren.

El canvas incluye transparencia: no implica una silueta de 72 px de ancho ni una hitbox de ese tamaño. Diseñar primero para legibilidad, personalidad y espacio disponible en escena.

## Referencia técnica actual

La escala visual usa 64 px por metro. Cada tile de terreno mide 32×32 px y representa 0,5×0,5 m. El canvas de personajes conserva su tamaño nativo al cambiar la cuadrícula. Nyam usa esa escala nativa. Los 54 px visibles de su primera pose de reposo representan 0,84375 m de altura dentro del canvas de 1,125×1,125 m. La respiración y las demás poses pueden variar esa silueta. El contrato de conversión pertenece a [las unidades de simulación](REMAKE_DIRECTION.md#unidades-de-la-simulación).

Para integrar un sprite, consultar la [cámara](REMAKE_DIRECTION.md#cámara), el [cuerpo de Nyam](REMAKE_DIRECTION.md#materiales-y-doble-salto) y la [geometría de salas](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales).

Comprobar alineación al suelo, centrado y márgenes transparentes al integrar el frame. Conservar la caja física vigente al cambiar el canvas del sprite. Los menús legacy sirven como referencia histórica.

## Comparativas anteriores del bípedo

El personaje anterior dedica casi toda su silueta a la cara: funciona como una cabeza con patas. Un bípedo con torso, brazos y rasgos propios necesita repartir ese mismo espacio.

Referencia histórica anterior al paso a 64 px/m: según las pruebas aportadas, se compararon versiones aisladas de 96×96, 48×48 y 32×32, y tamaños en escena actual, 36×36, 40×40 y 48×48:

- **96×96:** conserva detalle y personalidad; útil como referencia, retrato o promo, sin usarlo directamente a ese tamaño en gameplay normal.
- **48×48:** buena lectura, pero más presencia y menos aire en la sala. 40×40 también aumenta esa presencia respecto a 36×36.
- **32×32:** viable, con menos margen para una anatomía bípeda y rasgos adicionales.
- **36×36:** equilibrio elegido para aquella prueba. La muestra tenía una silueta aproximada de 28×34 px dentro del canvas, aun sin ajuste manual nativo. No es una caja obligatoria para todos los sprites.

Son observaciones visuales, no una medición final de todas las animaciones ni del rendimiento.

## Lenguaje de los glotones

Criaturas caricaturescas y cómicas. El contexto narrativo y el tono del área se definen en [GAME_DESIGN.md](GAME_DESIGN.md#p1--premisa-global). Nyam toma como referencia el felino naranja de la hoja de personajes aportada por el autor: cabeza grande separada del torso, orejas triangulares, mechones laterales en las mejillas, ojos y barriga crema y pequeños colmillos. Las criaturas se revisarán por especie para conservar su personalidad y su lectura en combate.

- En Nyam, la cabeza domina la silueta; el torso, las manos y los pies deben seguir siendo legibles en movimiento.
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
| Enemigos pequeños o simples | Canvas según rol, sin tamaño obligatorio; ver los assets actuales abajo |
| Especiales / minibosses | Canvas según el tamaño en metros y la densidad de 64 px/m |
| Bosses nuevos | Tamaño por caso, independiente de su caja física |
| Retratos, selección, UI y promo | Piezas independientes de mayor resolución, por ejemplo 64×64 o 96×96 |

El tamaño contenido ayuda a limitar superficie de frames, memoria de texturas y trabajo de dibujo. El coste real también depende de número de frames, atlas y efectos: **36×36 no es por sí solo una garantía de rendimiento HTML/móvil**.

## Validación pendiente

Probar el primer personaje nativo con animaciones dentro del encuadre actual, sobre fondos representativos y en móvil. Revisar lectura de cara y rasgo dominante, diferenciación entre personajes, alineación con suelo/colisión y espacio visual durante el combate. Reajustar esta guía si esas pruebas lo piden; no aumentar cámara o hitbox automáticamente para acomodar el arte.

## Composición manual en Tiled: estudio R&D y Green Hill

La siguiente dirección visual usa hojas de terreno y props colocados manualmente,
con grupos `bg_props` y `fg_props` y una capa `collision`. El estudio de arte está en
[tilesets](../design/art/references/tilesets/README.md): cada tileset tiene un Aseprite
con capas y grupos libres que se componen en una única hoja PNG y un TSX de
32×32; las fuentes están en `design/art/themes/<tema>/` y el PNG/TSX generado
en `design/game/themes/<tema>/<tema>_<archivo>.{png,tsx}`. Solo se componen las
capas visibles, respetando opacidad y mezcla; las ocultas sirven para guías.
No se asigna colisión
al arte. Los props de 64×64 se colocan como bloques de 2×2 tiles.
El compilador y renderer conservan las tiles elegidas y el orden de las capas de
cada grupo: `bg_props` detrás de los actores y `fg_props` delante, sin bordes ni dibujo de colisión añadidos. Los mapas antiguos
siguen usando su formato de terreno durante la migración.

## Estudio de terreno temático de 32×32

La nueva prueba visual de [R&D](../design/art/legacy/themes/rd/README.md) reúne
las piezas de un tema en un único `rd.aseprite`, con canvas de 32×32, un frame y
una capa por pieza dentro de los grupos `base`, `border` y `collision`, sin tags.
La base busca continuidad sin marcos
entre celdas; el borde fino delimita el contorno decorativo y el remate físico
marca solo las caras que bloquean. Las variantes de base admiten frecuencias
distintas; el catálogo de R&D usa 80/9/6/5 como pesos iniciales.

Esta dirección permite terreno tematizado independiente de los paneles de fondo:
R&D usa metal y otro tema podrá usar tierra y hierba. El Aseprite de R&D ya alimenta el renderer de terreno por caras; el montaje
se conserva como muestra visual. Los módulos grandes de la primera pasada quedan como referencia. Los detalles de recorte,
capas y muestras nativas/ampliadas pertenecen al README del estudio.

La prueba histórica de autoría añadió las paletas técnicas
[`terrain-16.tsx`](../design/game/legacy/room-tools/terrain-16.tsx) y
[`collision-16.tsx`](../design/game/legacy/room-tools/collision-16.tsx).
`terrain` usa relleno gris y 16 combinaciones de borde fino negro, incluidos
ninguno y los cuatro lados; `collision` contiene siete combinaciones rojas de
superior, izquierda y derecha sobre transparencia. Borrar una celda de colisión
equivale a ninguna cara. Las propiedades `borderMask` (T=1, R=2, B=4, L=8) y
`collisionMask` (T=1, L=2, R=4) definen las piezas de autoría que lee el compilador. Las paletas históricas de 16 px se regeneran con `python3 tools/create_terrain_palettes.py`. La autoría actual usa las mismas máscaras en imágenes de 32 px dentro de la [paleta técnica compartida](REMAKE_DIRECTION.md#crear-una-room-desde-plantilla).

El mapa conserva su capa `room` oculta y bloqueada; las capas nuevas reproducen
la silueta que había pintada, con contorno exterior fino y colisión superior
como ejemplo inicial. Se pueden editar independientemente para dibujar bordes
internos o paredes. El compilador lee las dos capas nuevas y deja `room` solo como referencia
cuando ambas están presentes.

## Nyam felino en Aseprite

La [referencia de diseño](../design/art/references/actors/nyam/design-reference.png) define al felino naranja bípedo situado a la derecha: orejas triangulares, mechones de mejilla, cabeza grande, torso pequeño y barriga crema. Los otros dos personajes no forman parte del sprite de Nyam. La [hoja generada](../design/art/references/actors/nyam/reference-sheet.png) y su [prompt](../design/art/references/actors/nyam/reference-sheet.prompt.txt) conservan el origen de las poses. La adaptación usa 72×72 px con apoyo en y=70 y orientación derecha.

La [fuente editable](../design/art/actors/nyam/nyam.aseprite) usa 100 ms por frame como referencia y contiene 32 frames con los tags `idle`, `run`, `jump`, `fall`, `fire`, `eat`, `hurt`, `dead`, `crouch`, `crawl`, `side`, `top` y `bottom`. Los tags de agachado y avance bajo tienen dibujos propios. Los cantos laterales, la plataforma superior y el rebote sobre burbuja usan poses diferenciadas.

Editar las poses dentro de esos tags manteniendo el apoyo. El exportador usa las dimensiones reales de los frames, también rectangulares; cambiar el canvas modifica su extensión en el área a 64 px/m, sin alterar la caja física. No se fuerza un tamaño de 72×72. Desde la raíz, ejecutar `python3 tools/export_nyam.py` con Aseprite disponible en PATH. El exportador genera `assets/data/game/nyam.png` y actualiza sus regiones `PLAYER_NYAM_*` en `game.atlas` desde los tags y posiciones exportados. Se puede modificar el número de frames de cada tag. El renderer reproduce el gesto completo de disparo y comida dentro de sus respectivas ventanas de presentación. El ancho y el alto se convierten por separado desde píxeles a metros, con apoyo inferior y centrado horizontal; las poses de agachado se dibujan a escala nativa, sin aplastarlas por código.

Para actualizar la hoja de revisión, ejecutar `aseprite -b design/art/actors/nyam/nyam.aseprite --sheet design/art/actors/nyam/poses.png --sheet-type rows --sheet-columns 8`. La fuente de verdad editable es el archivo Aseprite. La hoja de revisión es una salida temporal; no se conserva en el repositorio.

El beam conserva su [fuente Aseprite](../design/art/actors/projectiles/beam.aseprite) con los tags `flight` e `impact`. Se exporta como hoja horizontal de frames de 64×64 px en `assets/data/game/nyam-beam.png`.

La adaptación felina sustituye el cuerpo redondo anterior y conserva los 32 frames, los 13 tags, los tiempos y la escala de reposo. La hoja generada es referencia de importación; el Aseprite es la fuente editable.

## Criaturas redondas en Aseprite

La [guía visual](../design/art/references/actors/creatures/reference/design-reference.png) recoge la primera pasada de las cinco especies. Los primeros Walkers eran ratoncitos crema, coral y amarillo; el Hopper anterior era un glotón redondo con orejas largas y el Boof anterior era una masa crema con manchas moradas y una lengua grande. Los nuevos Walkers son híbridos de tortuga y caracol, con un organismo carnoso rosado, cuatro patas cortas con uñas claras que nacen de aberturas laterales y un cuello inclinado hacia delante con los ojos en los extremos de sus dos antenas. Walker tiene una carcasa verde oliva con una espiral lateral, Walker B una carcasa coral con crestas puntiagudas y Walker X una carcasa inferior del mismo verde con una bolsa amarilla viscosa y lobulada encima. El nuevo Hopper es una criatura ciega entre conejo, topo y animal acorazado, con dos grandes incisivos, orejas hacia atrás y patas con garras. Boof recupera el azul del original y sigue el nuevo boceto del autor: cabeza ovalada vista de tres cuartos, pupilas pequeñas hacia delante, boca ancha con dos dientes cuadrados, barriga adelantada y extremidades cortas terminadas en cascos azul oscuro.

La carpeta [reference](../design/art/actors/creatures/reference) conserva las hojas generadas con ImageGen y los prompts usados.

| Especie | Canvas Aseprite | Altura visible de reposo | Frames |
| --- | --- | --- | --- |
| Walker | 64×64 px | 40 px, equivalentes a 0,625 m | 16 |
| Walker B | 64×64 px | 40 px | 22 |
| Walker X | 64×64 px | 40 px en reposo | 22 |
| Hopper | 80×80 px | 54 px, la altura de Nyam | 24 |
| Boof | 72×72 px | 54 px, la altura de Nyam | 16 |
| Banqui | 64×64 px | 46 px, un 85 % de Nyam | 16 |
| Foll | 80×80 px | 70 px (1,09 m) | 20 |
| Moscas negra y verde | 24×24 px | 16 px con alas levantadas | 8 por especie |
| Mosquito rojo | 24×24 px | 16 px con alas levantadas | 14 |

Los canvas incluyen margen para las orejas, la lengua y los avisos. El tamaño visible lo determina la silueta. Todos los frames usan 64 px por metro y apoyo en el borde inferior del canvas. Las [dimensiones físicas](REMAKE_DIRECTION.md#materiales-y-doble-salto) pertenecen a la simulación.

Las [fuentes editables](../design/art/actors/creatures) conservan los tags de comportamiento existentes. Las cinco primeras especies incluyen `idle`, `walk`, `hurt`, `dead` y dos poses `trapped`. Walker añade `rush`. Sus variantes añaden `warn`, `charge` y `recover`. El organismo y los anclajes de las patas siguen los bocetos y las correcciones conservados en [sus referencias](../design/art/references/actors/creatures/walker). La [familia aprobada](../design/art/references/actors/creatures/walker/conceptos/14-tortuga-caracol-final.png) define las tres carcasas. En reposo, las patas cercanas y lejanas comparten la misma línea de apoyo; la marcha levanta las patas al dar el paso. El dibujo de Walker se apoya 2 px por debajo de los pies de su caja física. Los pasos de marcha duran 160 ms por frame; las poses de huida y carga usan 50 ms por frame y pequeñas nubes de polvo detrás de las patas. Walker X agita su bolsa y desprende pequeñas gotas y humo durante el aviso y la carga. Hopper usa cuatro poses de reposo, cuatro de marcha, cuatro de aviso mediante el movimiento de las orejas, una de ascenso y una de caída durante la embestida, seis de recuperación, una de impacto, una de derrota y dos de captura. Su [sprite base](../design/art/references/actors/creatures/hopper/sprite-base.png), los bocetos y las exploraciones de diseño se conservan en [sus referencias](../design/art/references/actors/creatures/hopper), junto a la [hoja de animaciones](../design/art/references/actors/creatures/hopper/hoja-animaciones.png). Boof usa cuatro poses de reposo, cuatro de marcha, cuatro de persecución y una de impacto y de derrota, además de las dos poses de captura. La expresión, la barriga y los cascos siguen el [nuevo boceto](../design/art/references/actors/creatures/boof/IMG_5755.HEIC) y el [prototipo aprobado](../design/art/references/actors/creatures/boof/boof-refined-concept.png); las hojas de [referencia](../design/art/references/actors/creatures/boof/boof-refined-sheet.png) y [locomoción](../design/art/references/actors/creatures/boof/boof-refined-gait.png) conservan el origen de las poses. La pose `dead` es el cuerpo ya derrotado que usa el efecto de remate al aterrizar. La cadencia visual general es de 100 ms por frame.

Banqui recupera la cara redonda del original con orejas curvadas y ojos ovalados de contorno definido. Su cola carnosa coral en espiral nace bajo la barbilla. La [referencia aprobada](../design/art/references/actors/creatures/banqui/banqui-concept.png) y la [hoja de animaciones](../design/art/references/actors/creatures/banqui/banqui-sheet.png) conservan el diseño. Usa cuatro poses `idle`, cuatro `recover` que comprimen la cola durante los 0,25 s de pausa, dos `rise` que la estiran, dos `fall` que la recogen, una `hurt`, una `dead` y dos `trapped`. Las poses de ascenso, caída y recuperación mantienen su último frame hasta cambiar de acción.

Foll es un bot de limpieza con carcasa marfil y gris, franjas naranjas de servicio, pantalla negra de ojos digitales cian, brazos con cepillo y pinza, núcleo emisor en el pecho y una rueda central. El [boceto](../design/art/references/actors/creatures/foll/foll-boceto.png), el [diseño aprobado](../design/art/references/actors/creatures/foll/foll-concept.png) y la [hoja de animaciones](../design/art/references/actors/creatures/foll/foll-sheet.png) conservan la dirección visual. Usa cuatro poses `idle`, cuatro `walk`, cuatro `warn` que iluminan progresivamente el núcleo durante 0,5 s, cuatro `fire` durante 0,3 s con retroceso y destello, una `hurt` con interferencias, una `dead` con pantalla apagada y dos `trapped` con expresiones de alarma. El proyectil de Foll utiliza la saliva espumosa descrita en la sección de proyectiles.

La familia de [moscas](../design/art/references/actors/creatures/flies/concepto-final.png) comparte una esfera redonda sin patas ni ojos y dos alas cortas. Sus tres colores son negro, verde y rojo. La [hoja de animaciones](../design/art/references/actors/creatures/flies/hoja-animaciones.png) conserva el aleteo, con cuatro poses `idle`, una `hurt`, una `dead` y dos `trapped`. El mosquito conserva dos `warn` y cuatro `charge` de su comportamiento anterior, sin uso en el enjambre actual. El cuerpo queda centrado en la caja física durante el vuelo y las alas cambian de posición. Las poses de vuelo usan 50 ms por frame.

Después de editar las fuentes, ejecutar `python3 tools/export_creatures.py` con Aseprite en PATH. El exportador valida las especies y el Dummy antes de escribir los PNG y las regiones `CREATURE_*` del atlas. Las regiones `trapped` se recortan a su contenido visible para que el renderer de burbujas las centre sin depender de los márgenes del canvas. Comparte el compilador de atlas con `tools/export_nyam.py`. El Dummy usa un canvas de 44×96 px y sus nueve poses normales, y añade dos poses compactas de captura.

## Proyectiles animados

La [saliva](../design/art/actors/projectiles/saliva.aseprite) es una pequeña bola de líquido espumoso celeste, con un contorno azul oscuro y gotitas más pequeñas detrás. El canvas es de 24×24 px, con una silueta de vuelo de aproximadamente 16×12 px. Sus cuatro frames `flight` forman un bucle y los cuatro `impact` representan la salpicadura en 160 ms. Las [referencias](../design/art/references/actors/projectiles/saliva) conservan las propuestas y la hoja de animaciones. `tools/export_projectiles.py`, integrado en `make compile-assets`, descubre los Aseprite animados de esta familia y genera las regiones `PROJECTILE_<TIPO>_FLIGHT` y `PROJECTILE_<TIPO>_IMPACT`.

## Sprites estáticos por capas

`make compile-assets` ejecuta `tools/export_sprites.py`, que descubre fuentes
`design/art/actors/<familia>/*.aseprite`. Las familias `nyam`, `creatures`,
`bubbles`, `soda`, `projectiles` y `fire` conservan sus exportadores específicos de animación.

Cada fuente estática tiene un frame, sin tags ni grupos, y una capa por sprite.
Familia, archivo y capas usan `snake_case` en minúsculas; las capas tienen nombres
únicos. Se exportan también las capas ocultas, con opacidad completa y mezcla
Normal en capas y cels. Cada cel debe quedar dentro del canvas. Se conserva el
canvas entero de cada pieza, incluida la transparencia, para mantener su alineación.

Una fuente `<familia>/<familia>.aseprite` genera
`assets/data/game/sprites-<familia>.png` y regiones `<FAMILIA>_<CAPA>` en
`game.atlas`. Si el archivo tiene otro nombre, se añade al identificador:
`<familia>/<archivo>.aseprite` produce `sprites-<familia>_<archivo>.png` y
`<FAMILIA>_<ARCHIVO>_<CAPA>`. No hace falta registrar nuevas familias en el script.
Las páginas se añaden o actualizan; borrar una fuente no elimina automáticamente
su página anterior del atlas ni su PNG.

La fuente inicial `teeth/teeth.aseprite` usa canvas de 32×32 y las capas `empty`,
`normal_full`, `normal_half`, `caries_full` y `caries_half`. Sus regiones son
`TEETH_EMPTY`, `TEETH_NORMAL_FULL`, `TEETH_NORMAL_HALF`, `TEETH_CARIES_FULL` y
`TEETH_CARIES_HALF`. `ToothSprites` selecciona estas regiones para el HUD y los
drops. El HUD usa piezas de 24×24 unidades; los drops conservan su canvas de
0,5×0,5 m y el giro de su transformada. La mitad normal se superpone al contenedor
vacío solo en el HUD. Las texturas pertenecen al atlas de `MediaManager.GAME`.

## Refrescos del Nyam Park

La [fuente editable](../design/art/actors/items/soda/soda.aseprite) usa un canvas de
32×32 px y siete frames. La lata es naranja, con bandas crema y el emblema de
la cara de Nyam, mascota original del parque. Este emblema sustituirá la estrella
en las futuras revisiones del atrezo del parque.

Los tags `hud` y `pickup` contienen una pose cada uno. `shake` contiene dos
poses inclinadas y `pressure` tres poses con presión creciente y espuma.
`tools/export_soda.py`, incluido en `make compile-assets`, genera `soda.png`
y las regiones indexadas `SODA_*` de `game.atlas`. La reproducción de las poses
se describe en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#refrescos).

## Burbujas y poses de captura

El [concepto C aprobado](../design/art/references/actors/bubbles/bubble-concepts.png) define un aro celeste fino con reflejos crema y un matiz lavanda iridiscente que oscila por el borde. La [hoja de referencia](../design/art/references/actors/bubbles/bubble-iridescent-sheet.png) conserva las poses de cada fase. La [fuente Aseprite](../design/art/actors/projectiles/bubbles.aseprite) tiene 40 frames de 96×96 px con un círculo de reposo de aproximadamente 64 px de diámetro. Los tags `cold`, `warm`, `hot` y `pressed` tienen ocho poses cada uno, con ciclos de 0,8 s y desplazamiento del reflejo lavanda. `burst` y `expire` tienen cuatro poses cada uno, con gotas y fragmentos del aro.

El interior queda transparente para leer el cautivo dibujado por debajo. El render centra el círculo sobre la caja de la burbuja y adapta toda la composición cuando la captura ocupa un cuerpo más pequeño. La selección y duración de las fases en juego siguen el [contrato de presentación](REMAKE_DIRECTION.md#presentación-de-burbujas-y-cautivos).

Las [poses de captura generadas](../design/art/references/actors/creatures/trapped.png) se importaron al tag `trapped` de cada fuente de criatura. Cada tag contiene una pose encogida y otra de forcejeo. El renderer las reproduce a 200 ms por frame y ajusta las poses al interior del aro.

Después de editar el cristal, ejecutar `python3 tools/export_bubbles.py`. Después de editar cautivos, ejecutar `python3 tools/export_creatures.py`. Ambos actualizan las regiones del atlas desde las fuentes Aseprite. La hoja inicial y los prompts de ImageGen se conservan en [reference](../design/art/actors/projectiles/bubbles/reference) y en el [prompt de captura](../design/art/references/actors/creatures/trapped.prompt.txt).

## Paneles neutros del parque

### Puertas peatonales

El diseño y las fuentes actuales están en [marco y puertas del Park](#marco-modular-y-puertas-del-park).
Las referencias anteriores se conservan como histórico. El exportador incluye
las capas ocultas sin mezclarlas mediante `tools/export_door_layers.lua`.

`tools/export_environment.py` valida los cuatro canvas y los incorpora a `environment-doors.png` y `environment.atlas`. La lateral E refleja horizontalmente la fuente W. La frontal es una primera propuesta que debe revisarse jugando.

El terreno actual usa los temas de tiles por capas descritos arriba. El catálogo
industrial anterior y sus paneles iniciales se han retirado de las fuentes y del
atlas. Las referencias generadas originales de los módulos se conservan en
[legacy-modules](../design/art/legacy/themes/rd/reference/legacy-modules/).
El exportador de entorno mantiene únicamente fondo, perímetro y puertas;
los temas de terreno se exportan con `make compile-tiles`.

### Fondo de área y pared de room

El paisaje de área se dibuja detrás de una ilustración arquitectónica compartida
por las rooms del mismo formato y tema. Las pantallas son huecos transparentes
en esa pared: todas dejan ver una misma escena continua. La pared evita puertas,
mobiliario y salientes que puedan confundirse con geometría interactuable.

Las fuentes `design/art/themes/<tema>/background/room_MxN.aseprite` usan un
frame estático y canvas de `768*M × 384*N` px (64 px/m; room base de 12×6 m).
Se permiten sufijos para variantes, como `room_1x1_worn.aseprite`. Los nombres de
capas y tags son libres: se compone el frame con sus capas visibles y alpha,
sin recorte. `make compile-assets` ejecuta `tools/export_room_backgrounds.py` y
exporta cada PNG a `design/game/themes/<tema>/background/<nombre>.png`, sin TSX.
La carpeta pertenece al tema; la room elige cualquier imagen válida de
`design/game/` mediante la [capa de imagen de Tiled](REMAKE_DIRECTION.md#tilesets-pintados-en-tiled).
Estos fondos no se incluyen en el atlas de entorno ni se seleccionan por tamaño
automáticamente. Sin capa visible se usa la proyección de área con los paneles
de cristal por defecto. Los fondos custom se reservan para interiores especiales,
como tiendas o salas secretas.

El prototipo Park aporta `room_1x1.aseprite`. Su referencia está en
`design/art/references/environment/background/reference/park-room-1x1-concept.png`;
la versión con huecos procede de ImageGen y se redujo una vez en Aseprite.

### Proyección de área y paneles por defecto

La [fuente de las pantallas](../design/art/themes/park/background/displays.aseprite)
conserva los tags `off` y `glass` de 64×64 px. Sin fondo custom, `glass` se repite
cada dos tiles (un metro) sobre el panorama continuo. Con fondo custom no se
superponen estos paneles: los huecos pertenecen a la ilustración elegida en Tiled.

El [paisaje de prueba](../design/art/themes/park/background/forest.aseprite) es un frame editable de 1152×512 px. Su [referencia generada](../design/art/references/environment/background/reference/forest-panorama.png) y el [prompt](../design/art/references/environment/background/reference/forest-panorama.prompt.txt) conservan la procedencia de ImageGen. Se adaptó en Aseprite a la escala nativa. El bosque y el parque lejano son material de prueba visual, sin fijar una temática definitiva de área. El borde superior contiene cielo uniforme para poder prolongarlo en rooms altas.

El exportador de entorno también genera `environment-displays.png` y `environment-landscape.png`, con regiones `ENV_DISPLAY_OFF`, `ENV_DISPLAY_GLASS` y `ENV_LANDSCAPE`. Editar sus fuentes y ejecutar `python3 tools/export_environment.py`.

### Marco modular y puertas del Park

El marco visible queda reducido a una franja crema interior de unos 8 px, con
esquinas achaflanadas y el resto de la celda transparente. El soporte oscuro
del prototipo se ha retirado del dibujo; se conserva el margen lógico de 32 px.
Comparte los materiales del suelo, con bisel y desgaste suave, y usa tramos
largos para reducir las juntas. No contiene lámparas ni halos. Las referencias
son `design/art/references/environment/perimeter/reference/frame-b-approved.png`,
`frame-b-source.png` y `frame-b-source.import.json`; este último documenta los
recortes y la adaptación a escala nativa. Las referencias del prototipo anterior
se conservan como histórico. La revisión de proporciones y tramos está en
`frame-b-refined-source.png` y `frame-b-refined-source.import.json`; la fuente
Aseprite actual incorpora el recorte manual posterior de la banda oscura.

La fuente única [perimeter.aseprite](../design/art/themes/park/perimeter/perimeter.aseprite)
usa canvas de 128×128, un frame y ningún tag. Los grupos raíz son `horizontal`,
`vertical` y `corner`. Cada uno contiene grupos `MxN`, donde cada unidad son
32 px, y cada capa hija es una pieza o variante con nombre único en `snake_case`.
El exportador corta desde `(0,0)` hasta `M×32,N×32`, conserva la transparencia y
rechaza píxeles visibles fuera del rectángulo. Incluye las capas ocultas sin
mezclarlas entre sí. Las capas usan Normal y opacidad completa; no se centra ni
recoloca el dibujo.

El Park aporta horizontales `Nx1` y verticales `1xN` de 1, 2 y 3 celdas, además
de la esquina `1x1`, para reducir la frecuencia de juntas. Las variantes tienen peso 1;
cada eje requiere una pieza `1x1` de fallback. `corner/1x1` contiene una única
esquina. Esquinas y tramos se reflejan para orientar la banda crema al interior.
Para añadir variantes basta con crear capas en el grupo de tamaño correspondiente
y ejecutar `make compile-assets`, sin registrar IDs en Java.

La puerta lateral usa la familia A de entrada de parque: carcasa azul grisácea más
estrecha y redondeada, indicador ámbar horizontal, doble flecha naranja y una
banda naranja inferior, sin estrellas. Abierta muestra un hueco oscuro y ambos
indicadores encendidos; cerrada muestra persiana azul grisácea y lentes apagadas.
Los indicadores están pintados dentro del sprite y no añaden halos al renderer.
El cuerpo se encastra en los 32 px de la franja del perímetro y solo el cabezal,
de 40 px, sobresale 8 px hacia la room. La región sigue siendo de 48×128 px y
conserva el anclaje y los reflejos de la [presentación de puertas](REMAKE_DIRECTION.md#composición-del-perímetro).
La copia anterior al encastre está en
`design/art/themes/park/doors/backups/doors-before-inset.aseprite`.
La variante crema encastrada se conserva en `backups/doors-before-blue-grey.aseprite`,
junto a la fuente actual. La prueba azul grisácea toma el material de los soportes
y el zócalo del tileset; conserva silueta, naranja, lámparas, hueco y persiana.
La frontal comparte la familia A y el azul grisáceo: dintel redondeado con
piloto ámbar grande integrado en su cara frontal, dobles flechas ascendentes y
bandas naranjas en las jambas. Una única guía luminosa está centrada abajo dentro
de la abertura, sin pilotos inferiores en las jambas ni en las esquinas. Abierta
enciende piloto superior y guía inferior; cerrada muestra el piloto apagado y
oculta la guía tras la persiana. No lleva luz bajo el dintel, estrellas ni halo
exterior. La fuente previa a la familia A está en `backups/doors-before-front-a.aseprite`.

La fuente [doors.aseprite](../design/art/themes/park/doors/doors.aseprite) conserva
cuatro capas: `side_open`, `side_closed` (48×128 px) y `front_open`, `front_closed`
(128×128 px), en canvas de 128×128 y un frame sin tags. El dintel lateral se
adapta a 16 px y el paso llega hasta abajo, sin escalón. Las jambas y el dintel
frontales conservan bandas de 16 px. La referencia lateral actual y sus recortes
están en `design/art/references/environment/doors/reference/park-doors-a-source.png`
y `park-doors-a-source.import.json`; el ajuste de posición y ancho se documenta
en `park-doors-a-inset.import.json`. La variante de color está en
`park-doors-a-blue-grey-source.png` y `park-doors-a-blue-grey-source.import.json`.
La referencia base de la frontal A es `park-doors-front-a-source.png`, con
recortes en `park-doors-front-a-source.import.json`. La guía inferior procede de
`park-doors-front-centered-guide-source.png`. La composición final restaura el
dintel original desde `backups/doors-before-front-guide-light.aseprite`, según
`park-doors-front-final.import.json`, y se muestra a escala nativa en
`park-doors-front-final-native.png`. Las otras pruebas quedan como histórico.

### Sombras verticales

La presentación añade una sombra negra suave a partir del alpha de los módulos del terreno, desplazada solo hacia abajo. Se dibuja sobre las pantallas y detrás de todas las tiles, sin desplazamiento horizontal ni modificación de sus fuentes. La primera prueba usa cuatro pasos de 4 px con opacidades decrecientes. Las siluetas transparentes de las repisas conservan sus huecos.

## Trampas del parque

Ver [diseño de trampas](GAME_DESIGN.md#p7e--trampas-e-infraestructura-del-parque).

La [llama](../design/art/actors/trap/fire.aseprite) usa tres poses de 120 ms en el tag `flame`. El canvas de 36×36 px se centra sobre una tile de 32×32 px y se alinea por abajo. Las puntas pueden sobresalir 2 px por lado y 4 px por arriba.

El tag `ashes` de la misma fuente contiene el fotograma del fuego apagado. Las cenizas ocupan los 6 px inferiores de la celda. La tile 112 de [park_props](../design/game/themes/park/park_props.png) conserva el mismo dibujo como decoración independiente.

Los [cristales](../design/art/actors/trap/glass.aseprite) tienen tres variantes estáticas de 32×32 px en las capas `variant_1`, `variant_2` y `variant_3`. El render se desplaza 2 px hacia abajo respecto a la caja de contacto. `make compile-assets` exporta las tres variantes al atlas y la primera como vista previa de Tiled.

El [panel electrificado](../design/art/actors/trap/electric_panel.aseprite) usa un lienzo de 36×36 px, centrado sobre una tile de 32×32. Las capas separan la base, los pilotos verde y rojo y tres poses de electricidad. `make compile-assets` exporta las capas al atlas y genera una vista previa de 32×32 para Tiled.

`make compile-assets` ejecuta `tools/export_fire.py` para generar `FIRE_FLAME` y `FIRE_ASHES` en `game.atlas`. Las vistas previas de Tiled recortan la primera pose de cada tag a 32×32 px, centrada y alineada por abajo. Ver [colocación en Tiled](REMAKE_DIRECTION.md#fuego).

## Paneles destruibles

Cada entorno puede aportar `design/art/themes/<tema>/breakables/breakable_blocks.aseprite`. La fuente de Park contiene las variantes `light` y `dark` en un único documento de 48×48 px. Cada tag empieza por el bloque intacto de 32×32 centrado en (8,8), seguido de tres frames de rotura de 90 ms (fragmentos en todo el canvas). La caja física permanece en 32×32. Pueden añadirse más frames de rotura al tag; el runtime los reproduce en orden a 90 ms por frame.

`make compile-assets` exporta los tags al atlas de entorno con regiones indexadas `ENV_BREAKABLE_LIGHT` y `ENV_BREAKABLE_DARK`. El runtime elige una variante con la seed visual y posición, utiliza el arte del entorno del piso y recurre a Park si no encuentra la variante. El primer frame de `light` en Park produce `design/game/rooms/tools/breakable_block.png` de 32×32 para Tiled. Ver [autoría de bloques](REMAKE_DIRECTION.md#bloques-destruibles).
