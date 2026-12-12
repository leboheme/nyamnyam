# Nyam Nyam — Dirección técnica del remake

Tiled se usa para autoría y JSON para empaquetar el contenido. Las reglas jugables están en [GAME_DESIGN.md](GAME_DESIGN.md) y la validación en [PROTOTYPE.md](PROTOTYPE.md).

La [guía de arquitectura](ARCHITECTURE.md) describe la organización del código y las fronteras del runtime.

## Autoría de salas

En el TMX de una room, la capa `room` define el material. El grupo `content` contiene un object layer por alternativa de layout; los objetos con nombre de enum (por ejemplo, `WALKER`) se convierten a spawns tipados. Los objetos se alinean a la cuadrícula y usan coordenadas de tiles desde la esquina inferior izquierda en el JSON. `art_files/stages/rooms/everything.tmx` sirve de paleta independiente de materiales, criaturas, objetos y conectores para copiar en Tiled. Queda fuera del catálogo del mundo.

### Portales internos — autoría y runtime

Los portales usan cuadrados de **una tile en `world_01`** (dos en los laboratorios de 16 px) de tipo `portal`, alineados a la cuadrícula. El nombre conserva el prefijo `N/S/E/W` seguido del número de pareja. En el overlay, el prefijo orienta la flecha de la boca. Debe haber exactamente dos bocas de cada pareja. El compilador exporta `pair`, `x`, `y`, `length`, `direction` y `square: true`, con coordenadas en píxeles desde la esquina inferior izquierda del interior.

El tránsito de [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala) dedica 0,18 s al desplazamiento de la cámara y espera 0,5 s en destino antes de que Nyam reaparezca. Al salir se reinicia el barrido del cuerpo para que un salto de posición no genere contactos en el recorrido. La salida cancela la velocidad previa. El sistema comprueba el espacio de salida antes de empezar y al terminar. Si la salida se bloquea, Nyam reaparece donde entró. El overlay coloreado de las bocas es provisional.

### Movimiento propio e inercia compartida

`Motion` guarda velocidad efectiva e inercia en cada actor. `setMovementX` combina el movimiento que pide el motor con la inercia horizontal. La gravedad actúa sobre la velocidad efectiva y reduce la inercia vertical de sentido opuesto. La física cancela la inercia normal al bloquear un eje contra terreno y aplica roce a la tangencial. Los snapshots de drops guardan ambas componentes.

### Catálogos de mundo y compilación

Los TMX de diseño de `world_01` están en `art_files/stages/rooms/world_01/1x1/` y `1x2/`, según [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). Cada pieza describe una room completa. La capa `connectors` usa líneas laterales de 0×2 tiles y cuadrados frontales de una tile. Las dos alturas de una room `1×2` tienen slots laterales numerados por orden ascendente. En las rooms de `world_01`, las puertas laterales pueden colocarse dentro de su módulo si las dos celdas del lado de llegada están despejadas. Tras limpiar el combate, las puertas laterales enlazadas admiten hasta medio cuerpo de Nyam al otro lado de la línea, incluso si hay terreno sólido. Al llegar con el centro de su caja mientras avanza hacia el lado W/E, se activa la transición. Las frontales pueden colocarse en cualquier zona jugable despejada de la sala. El slot determina la conexión en el mapa con independencia de la posición física.

En `world_01`, la capa opcional `objects` reúne portales, emisores de burbujas y atractores. En Tiled, asigna la clase `portal`, `bubbleEmitter` o `attractor` a cada objeto. Los atractores usan la tile correspondiente de `room-tools/room.tsx`. El compilador indica el ID si la clase falta o es desconocida. Los mapas anteriores pueden seguir usando las capas `portals`, `bubbleEmitters` y `attractors` por separado.

`make compile-room` valida todos los mundos de las carpetas `world_*` antes de reemplazar sus paquetes en `assets/data/worlds/`. `make compile-world WORLD=world_01 FORCE=1` recompila un solo mundo. El paquete `nyam-world` (versión 2) incluye el tema y el objeto `rooms` con geometría, conectores, portales y layouts completos por ruta de pieza. `tools/compile_stage.py` permite compilar laboratorios independientes.

### Unidades de la simulación

Una tile equivale a una unidad del mundo. Las posiciones y dimensiones permiten fracciones de tile. Los tiempos se expresan en segundos, las velocidades en tiles/s y las aceleraciones en tiles/s². Las consultas de terreno, la física y la cámara usan esta escala.

El catálogo conserva el formato de autoría. En `world_01` cada celda de autoría mide 32 px y el tileset de materiales en Tiled usa `room-tools/materials-32.tsx`. Al construir una sala, `RoomLoader` normaliza las coordenadas de puertas, portales y emisores a partir del tamaño de tile del catálogo. Los spawns y atractores ya se exportan en tiles. El margen implícito sigue siendo de una tile. El prototipo dibuja el terreno con formas planas sobre el fondo diurno del atlas legacy. SOLID, UPPER_HALF y SLAB son oscuros y PLATFORM es una línea discontinua del mismo color. Las superficies finas se dibujan con 4 px a la escala de autoría. La interfaz conserva sus coordenadas de pantalla.

### Generación reproducible

El generador valida dimensiones y llegadas de puertas. Una seed elige una room base inicial, emplazamientos disponibles y un layout por colocación. El perfil actual busca de cinco a siete rooms, una bifurcación, un callejón sin salida, conexiones en ambos ejes y al menos una room alta. Cada pieza reserva toda su huella. Dos puertas compatibles conectan cuando sus módulos son vecinos y los lados se oponen. El enlace bidireccional guarda room y slot. Los vecinos compatibles pueden cerrar bucles y los accesos sin enlace quedan cerrados. Si el catálogo incluye `1x1/intro`, esa pieza se usa como inicio fijo y se excluye de las colocaciones posteriores.

Se valida la conectividad del recorrido completo. La misma seed, catálogo y versión del algoritmo reproducen el recorrido y su población inicial. Cada colocación tiene su propia instancia mutable. La validación no comprueba que sea posible completar a pie todos los encuentros o saltos.

### Navegación y persistencia del recorrido

Empezar o continuar desde el menú abre una partida generada en `world_01`. `seed <n>` carga una seed explícita y `seed` muestra mundo, room, pieza y layout. `restart` reconstruye el recorrido con el estado inicial.

Solo la room visitada tiene simulación activa. Al cruzar una puerta se guarda su estado y se reconstruye la room de destino por el slot enlazado. La salud pertenece a la run. La reentrada aplica las [reglas de P6.A](GAME_DESIGN.md#p6a--estructura-y-ritmo).

En el overlay de navegación, las puertas aparecen rojas mientras el combate está pendiente, verdes al resolverse y grises si carecen de enlace. El minimapa dibuja la huella completa de cada room como una sola pieza. La numeración y los marcadores de acceso son de debug.

### Llegada fuera de las puertas y reentrada inmediata

`RoomNavigation` detecta el cruce lateral al pasar el centro del cuerpo por la puerta. `RoomEntryResolver` coloca todo el cuerpo al lado interior de la boca lateral; la condición de cruce por el centro basta para evitar retornos automáticos. En puertas frontales N/S, la llegada queda a un lado del rectángulo completo, preferentemente con apoyo, y con el cuerpo despejado de terreno. Se conserva la posibilidad de llegada aérea que ya existía para esos accesos si no hay apoyo lateral. El apoyo superior de gallery se ha ensanchado para admitir esa llegada sin caída.

Los layouts de contenido declaran enemigos con los nombres de `CreatureType`. El compilador de mundos y la lectura del JSON rechazan nombres desconocidos. La factoría de actores define la composición de cada especie.

### Cámara

La cámara sigue al protagonista dentro de los límites de la sala. Limita la velocidad de seguimiento a partir de su velocidad física y recupera distancia de forma proporcional. Usa el tiempo del frame y toma la posición inicial directamente al entrar. Al redimensionar, conserva la posición. En un tránsito por portal, interpola desde el encuadre actual hasta el de salida y mantiene ese encuadre durante la espera.

### Materiales y doble salto

`PlayerMotor` aplica el stat Speed al movimiento horizontal. Al iniciar un salto con una pulsación nueva y una dirección, consulta `RoomPlatformMap.spanAt()` bajo el centro del cuerpo. Si ese centro está en la última tile de un tramo cuyo extremo en esa dirección es `EDGE`, aplica un mínimo provisional de 5,5 tiles/s mientras se mantenga la dirección. El registro se limpia al aterrizar, rebotar, soltar la dirección o invertirla. El salto asistido no consulta el mapa durante el vuelo. Las reglas de diseño están en [CHARACTERS.md](CHARACTERS.md#movimiento).

El tileset `room-tools/materials-32.tsx` asigna SOLID, PLATFORM, SLAB y UPPER_HALF a los códigos de celda `s`, `p`, `l` y `h`. UPPER_HALF tiene volumen sólido en la mitad superior; las consultas de espacio libre y los perfiles de marcha distinguen esa altura. Los laboratorios antiguos usan `room-tools/materials.tsx`. El compilador sigue aceptando el nombre histórico `floor` como SOLID. El runtime de actores usa `RoomMaterial` tanto para celdas como para cajas de actores. Las cajas empiezan en DEFAULT y las burbujas usan REBOUND. La física resuelve el rebote sobre cajas de actores y comunica el resultado del contacto. El motor de Nyam consulta las franjas de los cantos para el doble salto descrito en las [reglas de movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional).

`RoomInstance` cachea los laterales expuestos de superficies con espacio jugable encima. Al mutar el terreno actualiza la celda, sus vecinos laterales y el inferior. Al pulsar salto se consultan únicamente las celdas que toca el cuerpo lógico. Nyam usa 28×28 para terreno y conserva su sprite de atlas y su hitbox de contactos con inset.

`RoomInstance.getLowGapEdgesAt(col, row)` devuelve los cantos laterales de un apoyo SOLID o SLAB que tenga `UPPER_HALF` justo encima y dos celdas de aproximación despejadas en ese lateral. Cada `RoomLowGapEdge` conserva el lado de entrada, la X del canto y la altura del apoyo en tiles. La room actualiza estos cantos con las mutaciones locales del terreno. Esos cantos sustituyen los de rebote ordinario en la misma boca, tanto en el apoyo como en el techo. F10 los muestra como franjas ámbar.

`PlayerMotor` gestiona la disponibilidad del doble salto según las [reglas de movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional). La altura del doble salto y del rebote sobre burbujas se ajusta en `PrototypeBalance.NYAM_REBOUND_JUMP_APEX_TILES`.

`PlayerMotor` consulta esos cantos locales durante la ventana de una nueva pulsación aérea de salto. La franja de activación tiene 0,1 tile de grosor y una tile de alto, centrada en la superficie del apoyo: cubre media tile de su lateral y media tile del hueco; F10 dibuja esa misma franja. Antes de iniciar la entrada comprueba el espacio de alineación con el cuerpo completo y el destino con el cuerpo agachado mediante `TerrainQueries.isAreaClear()`. La fase de alineación mantiene la caja completa fuera del terreno; al llegar al canto, la fase de entrada reduce la postura y avanza dentro con la física y los contactos activos. Mientras dura el guiado, el motor controla la velocidad y suspende la gravedad, con un límite temporal para liberar al actor si queda bloqueado. Al terminar restablece la gravedad y la postura habitual vuelve a depender del apoyo y del espacio libre.

Al ejecutar el rebote, el motor registra el apoyo para la animación. SIDE indica un canto lateral y guarda la dirección desde Nyam hacia el canto. TOP indica una plataforma sobre Nyam y BOTTOM una burbuja debajo. El dato se limpia al recuperar suelo o cambiar de sala.

La implementación de combate de Nyam usa los valores de `CharacterStats` de la run. El [documento de personajes](CHARACTERS.md) fija las fórmulas. `PlayerFactory` conecta esa instancia con `PlayerBiteController` cada vez que se crea el actor. El controlador calcula el daño, el alcance, la velocidad de vuelo y la recuperación al ejecutar el ataque. El cooldown del activo pertenece a `RunState` y se conserva al cambiar de sala. La sala coordina su resolución tras la física.

Tras la física, `PlayerBiteController` resuelve el rectángulo frontal en cada actualización de la ventana activa del [mordisco](CHARACTERS.md#mordisco). `PlayerRenderer` dibuja dos hileras de dientes de aire sobre ese rectángulo durante el cierre y una nube al terminar. La barra naranja indica la recuperación del mordisco y la barra azul indica cuánto falta para recuperar el activo.

`PrototypeBalance.NYAM_SHOT_FORWARD_FRACTION` controla la posición horizontal del centro del BEAM normal, reflejada al disparar a la izquierda. El cuerpo lógico del BEAM usa la altura `BEAM_LOGICAL_HEIGHT`, centrado verticalmente en Nyam; el sprite conserva su tamaño y se centra sobre ese cuerpo. Al crearlo, su cara de avance puede ajustar el origen vertical hasta `BEAM_ORIGIN_VERTICAL_ADJUSTMENT` para aprovechar una abertura próxima, sin desplazarlo horizontalmente. `PlayerFireController` coloca el proyectil y `BeamController` se encarga de su recorrido.

La fórmula de alcance del Beam se define en el [kit de Nyam](CHARACTERS.md#activo-beam). El límite mide el recorrido desde el origen. La anchura del cuerpo del Beam puede hacer que contacte con un enemigo antes de que su centro recorra toda esa distancia.

Al convertirse en burbuja, el BEAM conserva el centro como origen de referencia. `BubbleTerrain.findFreePosition()` busca la posición libre más cercana dentro de `BUBBLE_SPAWN_ADJUSTMENT` por eje, usando caras de tiles como candidatos. Si no cabe el cuerpo completo de la burbuja, esta revienta. Se mantiene la explosión por solapamiento con el tirador al acabar un disparo bloqueado, así como el retraso existente de conversión BEAM→burbuja; no hay inmunidad especial para saltar sobre una recién creada.

El lanzamiento inicia la recuperación del mordisco, ajustada por Power, y el cooldown del activo, ajustado por Cadence. La sacudida acompaña la recuperación del mordisco. El proyectil sigue su propio ciclo.

### Combate y ciclo de vida

El [ciclo básico de combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) fija las reglas jugables. `AttackComponent` conserva la activación, su `CombatShape` y los contactos ya registrados. `Hurtboxes` define las formas vulnerables. `CombatSystem` coloca ambas formas en el mundo y delega el solape a `CombatOverlap`. Las formas de combate y las cajas físicas se resuelven por separado. Nyam, Walker y Hopper empiezan con una zona del tamaño de su caja corporal. La protección temporal de Nyam deshabilita su zona durante la invulnerabilidad. `CombatSystem` aplica a Nyam el daño en medios dientes. Para las criaturas, su componente de combate registra solicitudes de derrota y el componente de resistencia lleva el desgaste. El sistema confirma la derrota y solicita la retirada en `ActorWorld`. El Beam consulta al sistema de combate en cada tramo del vuelo e intenta capturar al acertar. El desgaste, la resistencia de las criaturas y el daño que propagan las burbujas admiten valores decimales. Los impactos que aplican desgaste pasan por `WearReceiver`, que entrega la reacción a la criatura y solicita su derrota al agotar la resistencia. Las burbujas tienen una zona vulnerable. El mordisco y las explosiones les entregan la fuente y el daño del estallido, que se conserva al encadenar burbujas. La recompensa se evalúa antes de retirar al actor.

### Física de sala y vuelos de drops

`DropComponent` lleva el vuelo inicial y habilita la recogida al aterrizar. El mismo actor entra entonces en la física común como cuerpo desplazable. La factoría y el estado guardado reconstruyen ese actor en su fase de vuelo o recogida al reentrar. `PlacedArea` conserva el snapshot en `RoomState`: identificador, fase, transformada y movimiento. El registro de recompensas evaluadas por spawn se conserva cuando se sustituye el snapshot.

### Salud y derrota

`ToothHealth` guarda la salud de la partida en unidades enteras de medio diente. `RunSurvivalService` señala la derrota con `GameState.LOSE`. `GameStatus` notifica cambios de pantalla y conserva datos de perfil del menú y la tienda. Las reglas de salud viven en [P7.C](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

### Configuración y herramientas de balance

- `PrototypeBalance`: constantes de balance del revamp agrupadas por supervivencia, burbujas, física de items y vuelos, con unidades/comentarios. Incluye tolerancias numéricas separadas de los controles de balance. Editar y recompilar; sin loader ni configuración en caliente.
- `EnemyDropConfig`: implementa los [perfiles de recompensa](GAME_DESIGN.md#p9a--comida-bebidas-y-economía).
- `PickupType`: define los IDs de diente. Los IDs 5–9 quedan reservados. La identidad persistente se lee del ID explícito del enum.
### Controles y consola

| Acción | Teclado |
| --- | --- |
| Moverse | A / D |
| Agacharse | S (mantener) |
| Interactuar con puertas frontales y portales | W |
| Saltar y rebotar | ↑ |
| Bajar por una plataforma fina | S (mantener) + ↑ (pulsar) |
| Morder a la izquierda | ← (mantener para repetir) |
| Morder a la derecha | → (mantener para repetir) |
| Usar el activo de Nyam (Beam) | Espacio (pulsar) |
| Overlay de terreno, percepción y cajas de actores | F10 |
| Tramos caminables y proyecciones de subida por perfil de 0,5, 1, 2 y 3 tiles, y apagado | F11 (cíclico) |

Las flechas fijan hacia dónde mira Nyam desde que se pulsan, aunque el mordisco esté bloqueado. Si se mantienen ambas, se conserva la orientación anterior. A/D mueven a Nyam y pueden volver a orientarlo cuando ha pasado 1 s desde que se soltaron ambas flechas. El botón táctil de ataque repite el mordisco hacia donde mira Nyam. Espacio tiene prioridad si el activo está listo. El Beam usa la orientación resultante al pulsar. Si el activo está en cooldown, el melee puede continuar. Al terminar la recuperación, el mordisco se reanuda si se sigue manteniendo su control. Las acciones de juego mantenidas se procesan por separado de las acciones puntuales del menú. `GamePad` envía las cuatro acciones táctiles de movimiento, ataque y salto a `RunRuntime`. En Desktop, `DebugConsole` ofrece `seed`, `restart`, `killall`, `spawn` y `stats`. `killall` pide la derrota de las criaturas activas y el estallido normal de las burbujas de la sala. `spawn list` muestra los IDs disponibles y `stats` muestra los stats activos de Nyam. `stats <damage|range|cadence|power|speed> <valor>` modifica el stat durante la run y conserva el cambio al cambiar de sala. Las pruebas están en [PROTOTYPE.md](PROTOTYPE.md).

`room <nombre>` busca una pieza en todos los mundos compilados y abre una run de una sola sala con el primer layout del catálogo. Por ejemplo, `room hoppers`. Si el nombre coincide con varias piezas, usa la ruta completa, como `room world_01/1x1/hoppers`. `restart` recarga la misma pieza y `seed <número>` vuelve al recorrido generado.

### Emisores de burbujas

Los emisores usan segmentos polyline de dos puntos, ortogonales, sin rotación
y alineados a la rejilla. El nombre es `Bubble_<Type>_<Direction>`:
`Empty|Spikes|Tornado` y `North|South|East|West`, respetando mayúsculas.
North/South requieren segmento horizontal; East/West, vertical. La longitud mínima
es una tile en `world_01` y dos en los laboratorios de 16 px, para alojar la burbuja. No hay parejas ni rutas `path`.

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
El componente de captura representa al cautivo y aporta el marcador de burbuja
ocupada.
La burbuja detecta el contacto de los actores que componen una caja de interacción
con burbujas. La caja se expresa en fracciones del cuerpo y se barre entre la
posición anterior y la actual. El protagonista usa una caja de la misma huella
que su cuerpo, con respuesta según el lado de contacto. Un efecto con respuesta
de estallido directo puede usar su propia caja desde cualquier lado. El rebote
se resuelve con las cajas físicas y tiene prioridad para ese contacto.

Los contactos y las cadenas siguen las reglas del [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

## IA de enemigos · primeros caminantes

Los IDs `WALKER`, `WALKER_B` y `WALKER_X` comparten patrulla, tamaño y sprite provisional, y cada uno tiene su propio cerebro. La dirección inicial viene del layout. En Walkers, cada layout contiene las tres variantes. Una V identifica al respondón, una X al explosivo y el chevrón del cuerpo indica hacia dónde mira cada uno. El [documento de criaturas](CREATURES.md#criaturas-implementadas) describe su comportamiento. El estado de detonación crea un actor de explosión con la animación del atlas. El combate resuelve su impacto radial al crearlo y el actor se retira al terminar la animación.

### Consultas de terreno y capacidades compartidas

`TerrainQueries`, en `screen.game.room`, consulta la geometría del área. No depende de `Enemy`, facción, objetivo, estado ni contexto de run. Recibe un `CollisionWorld`, la geometría del cuerpo y una dirección explícita; no retiene ni modifica el rectángulo recibido. Las posiciones y distancias están en tiles, con distancias no negativas. Cualquier entidad puede usarla, incluidos aliados y neutrales. Los comportamientos nuevos pasan su rectángulo de colisión existente sin crear uno por consulta.

- `hasSupportAt()`: cara de apoyo bajo un punto o bajo cualquier parte de un segmento horizontal con extremos ordenados de izquierda a derecha. Incluye suelo implícito y superficies de exclusión.
- `hasGroundAhead()`: aplica la consulta de apoyo al pie delantero tras un desplazamiento solicitado; el inset se proporciona explícitamente.
- `hasWallAhead()`: comprueba el recinto barrido y las caras laterales en las filas que ocupa el cuerpo completo.
- `hasClearanceOverWall()`: mide el muro desde los pies dentro de la distancia dada, limita anchura/altura y comprueba espacio sobre el despegue y el obstáculo. No comprueba grounded, habilidades ni estados; esas condiciones pertenecen a decisión/ejecución.
- `isAreaClear()`: espacio sin material ni exclusiones; deliberadamente más restrictivo que la colisión de plataformas atravesables desde abajo.

Las consultas recorren directamente filas y columnas afectadas, sin barridos por píxel, simulación, objetos temporales ni recorridos de toda la sala. Usan materiales, área jugable y tipos de colisión ya disponibles en `CollisionWorld`; no mantienen una segunda caché geométrica. Los cambios de material siguen siendo visibles mediante la actualización local de colisiones de `RoomInstance`. Esto no representa una medición de rendimiento en HTML/móvil.

`TileType` declara una única vez sus caras de apoyo, bloqueo lateral y el inicio vertical del volumen sólido. Sus métodos de colisión y las consultas leen esas mismas propiedades; La percepción no confunde celda ocupada con bloqueo en todas las direcciones. La consulta de recinto es geométrica general; no aplica la excepción específica del protagonista al atravesar parcialmente puertas abiertas.

El mapa de plataformas proyecta cada columna de `PLATFORM` hacia abajo hasta el primer apoyo de la misma columna. Por perfil, agrupa columnas consecutivas con el mismo tramo de origen y destino, y conserva el intervalo horizontal de origen y el desnivel en tiles. En F11 las flechas violetas unen esos apoyos y el número muestra el desnivel. `AiQueries.findPlatformRise(actor, maxRise, apexMargin, minBodyFraction)` busca un apoyo superior alcanzable y `AiQueries.findPlatformDrop(actor, minBodyFraction)` busca el inferior atravesando `PLATFORM`. Por dentro, `TerrainQueries.hasJumpClearance` comprueba el recinto barrido contra los límites y los sólidos, y `TerrainQueries.hasLandingSupport` comprueba que un mismo tramo a la altura de despegue sostiene la fracción de cuerpo pedida en todo el intervalo de aterrizaje. Las consultas usan unidades del mundo. Cada criatura decide si puede ejecutar el salto con su locomoción.

### Proyección de movimiento

`MovementProjectionQueries.landingTime` recibe la velocidad inicial hacia arriba, el desnivel respecto al despegue y la gravedad positiva. Devuelve el tiempo en segundos hasta cruzar esa altura durante el descenso, o `NaN` si queda por encima del ápice. `AiQueries.projectLandingX` delega la proyección de X al volver a la altura de despegue, con velocidad horizontal constante. Las posiciones se expresan en tiles, las velocidades en tiles/s y la gravedad en tiles/s². Las consultas de terreno comprueban después el espacio y el apoyo.

### Visión de actores

`VisionField` guarda alcance, pendiente y umbral de muestras. `RoomSimulationContext.currentPlayer()` entrega directamente el actor del protagonista durante la simulación, incluso si su colisión está suspendida. `AiQueries.canSeePlayer(observer, direction, field, eyeHeightFraction)` comprueba la visibilidad de Nyam desde los ojos del observador y devuelve `false` si Nyam está inactivo. `AiQueries.playerPosition(output)` escribe su centro X y la altura de sus pies y devuelve `true`, o devuelve `false` sin modificar `output` si Nyam está inactivo. `AiQueries.sense(observer, direction, baseChance)` recibe `SenseDirection` y devuelve una probabilidad ajustada por el mood de la criatura y el [Luck vigente de Nyam](CHARACTERS.md#stats-y-valores-iniciales) cuando este está a izquierda, derecha, arriba o abajo según la dirección indicada; no realiza la tirada. En horizontal compara centros y en vertical compara pies. El resultado se limita a 0–1. El cerebro combina el valor con sus otras condiciones y hace la tirada. `VisionQueries` comprueba el campo visual y `TerrainQueries.hasLineOfSight()` recorre las celdas y consulta su opacidad.

`AiQueries.platformBodyGapToPlayer(observer)` mide en tiles la separación horizontal entre el observador y Nyam apoyados en el mismo tramo caminable según el perfil de altura del observador. Devuelve cero si las cajas se tocan o se solapan en X, y `-1` si Nyam está inactivo, falta apoyo o el tramo es distinto.
