# Nyam Nyam — Dirección técnica del remake

Tiled se usa para autoría y JSON para empaquetar el contenido. Las reglas jugables están en [GAME_DESIGN.md](GAME_DESIGN.md) y la validación en [PROTOTYPE.md](PROTOTYPE.md).

La [guía de arquitectura](ARCHITECTURE.md) describe la organización del código y las fronteras del runtime.

## Autoría de salas

En el TMX de una room, la capa `room` define el material. El grupo `content` contiene un object layer por alternativa de layout; los objetos con nombre de enum (por ejemplo, `WALKER`) se convierten a spawns tipados. Los objetos se alinean a la cuadrícula y usan coordenadas de tiles desde la esquina inferior izquierda en el JSON. `art_files/stages/rooms/everything.tmx` conserva el laboratorio independiente de funcionalidades; no se incluye en el mundo.

### Portales internos — autoría y runtime

La capa opcional de objetos `portals` contiene líneas de dos puntos, de tipo `portal`, sin rotación y alineadas a la cuadrícula. El nombre expresa orientación de salida y pertenencia a una pareja: `N0`, `S0`, `E1`, `W1`, etc. La letra `N/S/E/W` señala hacia fuera; el número agrupa exactamente dos bocas y no establece orden ni identidad individual. Se permiten nombres repetidos: dos `N0` forman una pareja con igual orientación. Los ceros iniciales no crean una pareja distinta (`N00` pertenece a la pareja `0`). `N/S` requieren segmentos horizontales; `E/W`, verticales. No hay propiedades `pair`, `direction` ni modos de entrada/salida en el TMX. El compilador exige parejas de igual longitud y valida nombres, geometría y orientación; omitir la capa conserva el comportamiento anterior.

El compilador traduce el nombre a los campos tipados del JSON: `portals` contiene `pair`, `x`, `y`, `length`, `direction` (`UP/DOWN/LEFT/RIGHT`). Las posiciones son píxeles del interior con origen inferior izquierdo; `RoomLoader` añade el margen implícito y conecta las bocas en `RoomInstance`. No se incorporan imágenes ni referencias de Tiled al runtime.

`RuntimePortalSystem` valida la entrada y el espacio en destino antes de aceptar el tránsito. Mientras el actor cruza, solo su parte visible colisiona con el terreno y su dibujo se recorta en la boca. Al cruzar el centro, la velocidad normal de entrada se proyecta en la normal de salida y la física reinicia los límites del barrido en destino.

Un cruce interno entre áreas se completa después de actualizar ambas. `AreaRuntime` transfiere el mismo actor y la señal del portal actualiza la cámara. Al guardar, un actor que siga entrando vuelve al lado accesible de su boca. Las reglas jugables están en [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala).

El laboratorio `everything.tmx` contiene dos parejas de prueba: `N0` en una plataforma interior con `S0` en el borde superior, y `N1` en el borde inferior con `E1` en el lateral izquierdo. El overlay naranja/azul y sus flechas son provisionales.

### Movimiento propio e inercia compartida

`RuntimeMotion` guarda velocidad efectiva e inercia en cada actor. `setMovementX` combina el movimiento que pide el motor con la inercia horizontal. La gravedad actúa sobre la velocidad efectiva y reduce la inercia vertical de sentido opuesto. La física cancela la inercia normal al bloquear un eje contra terreno y aplica roce a la tangencial. Los snapshots de drops guardan ambas componentes.

### Catálogos de mundo y compilación

Los TMX de diseño siguen separados en `art_files/stages/rooms/world_01/1x1/` (áreas pequeñas) y `1x2/` (grandes). Los nombres identifican los formatos de área definidos en [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales).

`make compile-room` recompila todos los mundos de las carpetas `world_*`, sin argumentos, y reemplaza sus paquetes JSON en `assets/data/worlds/`. Descubre los TMX de `1x1/` y `1x2/` y sus subcarpetas, ordena las rutas y valida todos los mundos en memoria antes de escribir; si una pieza falla, no reemplaza ningún paquete. Las imágenes/tilesets son solo previews de autoría. Para compilar solo un mundo se conserva `make compile-world WORLD=world_01 FORCE=1`; sin `FORCE` ese target rechaza sobrescrituras. El script `tools/compile_stage.py` sigue disponible para laboratorios individuales fuera de los mundos.

El archivo declara `format: "nyam-world"`, `version: 1`, `theme: "STATIC_TILES"` y `areas`: un objeto cuyas claves son nombres locales como `1x1/shelves` y cuyos valores contienen la definición completa de cada área (materiales, geometría, conectores, portales, focos, emisores y todos los layouts). No referencia JSON externos, no necesita índice ni carpetas compiladas por pieza. Las parejas, posiciones y layouts se eligen al generar la partida, no se fijan en el paquete. Las dimensiones determinan el formato pequeño/grande.

`WorldLoader` carga y valida el paquete con LibGDX Json. `RoomGenerator` recorre sus claves en orden estable y usa `RoomLoader` para crear instancias independientes desde las definiciones en memoria, tanto para inspección como para cada colocación. Valida dimensiones, escala, portales y llegadas; aplica el theme sin retener la configuración en el estado vivo. Cada `PlacedArea` guarda el nombre local de su pieza y la instancia con el layout elegido.

### Generación de rooms con seed

`RunFactory.createGeneratedFloor()` usa `RoomGenerator`. La unidad de colocación sigue [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). El perfil provisional crea 5–7 rooms y permite hasta 64 intentos completos. Estos límites, la forma de elegir el inicio y la preferencia de ramificación son parámetros de la prueba, no reglas universales del mundo.

El generador carga las piezas del pool, valida sus dimensiones/portales y comprueba llegadas de puertas para el cuerpo base. El inicio se elige entre áreas grandes con accesos en al menos tres lados para favorecer ramas; sigue siendo un límite provisional del perfil de prueba. A partir de ahí se sortean posiciones y formatos disponibles. Si hay emplazamientos para ambos formatos, se elige grande o dividida con el mismo peso. Una grande se sortea entre las que ofrecen el lado de acceso requerido. Las salas divididas usan el pool de áreas pequeñas de [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales).

Cada pareja se intenta hasta 32 veces por selección de room, sin enumerar el producto cartesiano de todo el pool. Debe ofrecer al menos una puerta exterior en el lado requerido y, si ambas tienen boca, longitudes compatibles. Una sola boca queda inactiva, según el contrato existente. La validación global rechaza las combinaciones que dejen un área aislada, por ejemplo una zona sin puertas emparejada con otra sin boca. Estas restricciones no acoplan nombres de piezas ni fijan orientaciones de portal por posición.

Al colocar una room, se enlazan las puertas libres compatibles con todos sus vecinos ya colocados. Se prefieren los slots inferiores/superiores equivalentes; después se emparejan los restantes, pudiendo enlazar alturas diferentes. La compatibilidad no exige igualdad de píxeles, altura o índice; usa el lado cardinal (`RoomConnector.Side`) y los accesos normalizados del formato. El enlace guarda explícitamente room, área y slot de destino y es bidireccional. Las puertas que no encuentran pareja quedan cerradas. Puede haber bucles.

El candidato completo debe tener una rama hacia al menos tres rooms distintas, un callejón sin salida, conexiones en ambos ejes y mezcla de formatos si el catálogo ofrece rooms divididas. Dos puertas al mismo vecino cuentan como un único vecino para esa condición. `FloorConnectivityValidator` exige después que todas las áreas sean alcanzables desde la room inicial, área 0: ni dos mitades aisladas se fusionan por compartir casilla ni una zona opcional sin puertas queda descartada si se llega por portal. Si falla, se reintenta dentro del límite y se informa de la seed y la última causa al agotarlo.

Una única instancia de `java.util.Random` gobierna cantidad, posiciones, áreas y layouts. `RoomLoader.loadRandom()` elige independientemente una alternativa nombrada de cada pieza; no hay números de layout fijados en Java ni relación entre las poblaciones de las dos mitades. Los nombres deben ser únicos. La elección se conserva en `RoomInstance` al volver a entrar, junto con el registro de recompensas por spawn de esa colocación. Los distintos usos de una pieza pueden tener poblaciones diferentes y nunca comparten la instancia mutable.

Con el mismo pool, contenido, versión del algoritmo y seed se reproducen áreas, posiciones, layouts y enlaces. No modifica el sorteo actual de drops ni promete una simulación de combate idéntica entre ejecuciones.

La validación no hace pathfinding ni demuestra que todos los saltos o combates sean resolubles. Las plantillas siguen requiriendo revisión jugable. Toda la generación sucede antes de cambiar el runtime; una seed o catálogo rechazado no cambia el modo de navegación que ya estaba activo.

### Navegación y persistencia del recorrido

Empezar o continuar desde el menú inicia una partida nueva en `world_01` con una seed aleatoria. `seed <n>` utiliza el mismo inicio con una seed explícita; `seed` consulta mundo, seed, room, área actual, ruta de pieza y layout. El comando ya no acepta otro mundo. `restart` reconstruye el mismo recorrido con salud y estados de una run nueva.

`FloorState` conserva la seed y las colocaciones. Solo la room visitada tiene runtime, con todas sus áreas vivas. Las transiciones por puerta guardan los residentes de todas ellas y crean las simulaciones de la room de destino; Nyam llega al área y acceso indicados por el enlace. El estado de salud vive en `RunState`; el material mutable y la resolución viven en el área. La reconstrucción aplica las [reglas de reentrada](GAME_DESIGN.md#p6a--estructura-y-ritmo).

Las puertas consultan exclusivamente el combate de su área: rojo mientras está pendiente, verde al resolver y gris sin enlace. La navegación consulta la resolución de [P7.A](GAME_DESIGN.md#p7a--ciclo-básico-de-combate). La contención lateral permite introducir medio cuerpo antes de cruzar por el centro. Norte/sur conservan el paso frontal del rectángulo 2×3. La llegada y reentrada siguen el [contrato de puertas](#llegada-fuera-de-las-puertas-y-reentrada-inmediata), sin bloquear input ni desarmar temporalmente la entrada.

El minimapa se muestra en las partidas generadas, ocupando provisionalmente el espacio del botón de pausa. El color distingue áreas según la [representación del mapa](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). Las marcas distinguen los accesos laterales por altura; el encabezado muestra seed y room actual. Sigue siendo una vista completa de debug sin niebla de exploración. El procedimiento y los resultados de verificación viven en [PROTOTYPE.md](PROTOTYPE.md#objetivo-actual--movilidad-y-terreno).

### Llegada fuera de las puertas y reentrada inmediata

`RoomNavigation` detecta el cruce al pasar el centro del cuerpo por la puerta. `RoomEntryResolver` coloca todo el cuerpo al lado interior de la boca lateral; la condición de cruce por el centro basta para evitar retornos automáticos. En puertas frontales N/S, la llegada queda a un lado del rectángulo completo, preferentemente con apoyo, y con el cuerpo despejado de terreno. Se conserva la posibilidad de llegada aérea que ya existía para esos accesos si no hay apoyo lateral. El apoyo superior de gallery se ha ensanchado para admitir esa llegada sin caída.

Los layouts de contenido declaran enemigos con los nombres de `CreatureType`. El compilador de mundos y la lectura del JSON rechazan nombres desconocidos. La factoría de actores define la composición de cada especie.

### Cámara

La cámara sigue al protagonista dentro de los límites de la sala. Limita la velocidad de seguimiento a partir de su velocidad física y recupera distancia de forma proporcional. Usa el tiempo del frame y toma la posición inicial directamente al entrar. Al redimensionar, conserva la posición.

### Materiales y doble salto

El tileset compartido `room-tools/materials.tsx` asigna SOLID, PLATFORM y REBOUND a los códigos de celda `s`, `p` y `r`. El compilador sigue aceptando el nombre histórico `floor` como SOLID. El runtime de actores usa `RoomMaterial` tanto para celdas como para cajas de actores. Las cajas empiezan en DEFAULT y las burbujas usan REBOUND. La física resuelve el rebote sobre cajas de actores y comunica el resultado del contacto. El motor de Nyam consulta las tiles REBOUND para el doble salto del [GDD](GAME_DESIGN.md#p7--combate-recursos-y-supervivencia).

`RoomInstance` cachea los laterales expuestos de superficies con espacio jugable encima. Al mutar el terreno actualiza la celda, sus vecinos laterales y el inferior. Al pulsar salto se consultan únicamente las celdas que toca el cuerpo lógico. Nyam usa 28×28 para terreno y conserva su sprite de atlas y su hitbox de contactos con inset.

`RuntimePlayerMotor` gestiona la carga según las [reglas de movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional). El factor de velocidad vertical se ajusta en `PrototypeBalance.DOUBLE_JUMP_FACTOR`.

`PrototypeBalance.NYAM_SHOT_FORWARD_FRACTION` controla la posición horizontal del centro del BEAM normal, reflejada al mirar a la izquierda. El cuerpo lógico del BEAM tiene 16 px de altura (`BEAM_LOGICAL_HEIGHT`), centrado verticalmente en Nyam; el sprite conserva su tamaño y se centra sobre ese cuerpo. Al crearlo, su cara de avance puede ajustar el origen vertical hasta 8 px (`BEAM_ORIGIN_VERTICAL_ADJUSTMENT`) para aprovechar una abertura próxima, sin desplazarlo horizontalmente. `RuntimePlayerFireController` coloca el proyectil y `RuntimeBeamController` se encarga de su recorrido.

El alcance de Beam suma `BASE_ATTACK_RANGE_TILES` y `NYAM_ATTACK_RANGE_BONUS_TILES` de `PrototypeBalance` y convierte el resultado a píxeles. La distancia limita el recorrido del proyectil desde su origen; la anchura del cuerpo del BEAM puede hacer que contacte con un enemigo antes de que su centro recorra toda esa distancia.

Al convertirse en burbuja, el BEAM conserva el centro como origen de referencia. `BubbleTerrain.findFreePosition()` busca la posición libre más cercana dentro de 16 px por eje (`BUBBLE_SPAWN_ADJUSTMENT`), usando caras de tiles como candidatos. Si no cabe el cuerpo completo de la burbuja, esta revienta. Se mantiene la explosión por solapamiento con el tirador al acabar un disparo bloqueado, así como el retraso existente de conversión BEAM→burbuja; no hay inmunidad especial para saltar sobre una recién creada.

### Combate y ciclo de vida

El [ciclo básico de combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) fija las reglas jugables. Beam y burbujas entregan impactos a `RuntimeCombatComponent`. `RuntimeCombatSystem` confirma la derrota y solicita la retirada en `RuntimeWorld`. La recompensa se evalúa antes de retirar al actor.

### Física de sala y vuelos de drops

`RuntimeDropComponent` lleva el vuelo inicial y habilita la recogida al aterrizar. El mismo actor entra entonces en la física común como cuerpo desplazable. La factoría y el estado guardado reconstruyen ese actor en su fase de vuelo o recogida al reentrar. `PlacedArea` conserva el snapshot en `RoomState`: identificador, fase, transformada y movimiento. El registro de recompensas evaluadas por spawn se conserva cuando se sustituye el snapshot.

### Recursos, carga y derrota

`ToothHealth` guarda la salud de la partida en unidades enteras de medio diente. `RunSurvivalService` señala la derrota con `GameState.LOSE`. `GameStatus` notifica cambios de pantalla y conserva datos de perfil del menú y la tienda. Las reglas de salud viven en [P7.C](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

### Configuración y herramientas de balance

- `PrototypeBalance`: constantes de balance del revamp agrupadas por supervivencia, burbujas, física de items y vuelos, con unidades/comentarios. Incluye tolerancias numéricas separadas de los controles de balance. Editar y recompilar; sin loader ni configuración en caliente.
- `EnemyDropConfig`: implementa los [perfiles de recompensa](GAME_DESIGN.md#p9a--comida-bebidas-y-economía).
- `PickupType`: define los IDs de diente. Los IDs 5–9 quedan reservados. La identidad persistente se lee del ID explícito del enum.
### Controles y consola

| Acción | Teclado |
| --- | --- |
| Moverse | A/D o ←/→ |
| Disparar | J |
| Saltar y rebotar | K |
| Overlay de navegación y percepción | F10 |

Las acciones de juego mantenidas se procesan por separado de las acciones puntuales del menú. `GamePad` envía las cuatro acciones táctiles de movimiento, ataque y salto a `RunRuntime`. En Desktop, `DebugConsole` ofrece `seed`, `restart`, `killall`, `spawn` y `stats`. `spawn list` muestra los IDs disponibles y `stats` consulta la Cadence base. Las pruebas están en [PROTOTYPE.md](PROTOTYPE.md).

### Emisores de burbujas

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
quedan pendientes de diseño.
Los contactos y las cadenas siguen las reglas del [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

## IA de enemigos · primeros caminantes

El ID `WALKER` del layout crea un actor de 16×16 con `RuntimeCreatureComponent` y `RuntimeWalkerController`. La dirección inicial viene del layout. La presentación usa un sprite provisional que se tiñe de azul al detectar peligro mortal y durante la mecha. El estallido se resuelve en `RuntimeCombatSystem` y la derrota usa el mismo flujo de recompensa que cualquier otra causa. El [GDD](GAME_DESIGN.md#ritmo-y-personalidad-de-los-primeros-enemigos) describe el comportamiento. Walker es la única especie disponible.

### Consultas de terreno y capacidades compartidas

`TerrainQueries`, en `screen.game.room`, consulta la geometría del área. No depende de `Enemy`, facción, objetivo, estado ni contexto de run. Recibe un `CollisionWorld`, la geometría del cuerpo y una dirección explícita; no retiene ni modifica el rectángulo recibido. Las posiciones y distancias están en píxeles del mundo, con distancias no negativas. Cualquier entidad puede usarla, incluidos aliados y neutrales. Los comportamientos nuevos pasan su rectángulo de colisión existente sin crear uno por consulta.

- `hasSupportAt()`: cara de apoyo bajo un punto dentro del recinto, incluyendo suelo implícito y superficies de exclusión.
- `hasGroundAhead()`: aplica la consulta de apoyo al pie delantero tras un desplazamiento solicitado; el inset se proporciona explícitamente.
- `hasWallAhead()`: comprueba el recinto barrido y las caras laterales en las filas que ocupa el cuerpo completo.
- `hasClearanceOverWall()`: mide el muro desde los pies dentro de la distancia dada, limita anchura/altura y comprueba espacio sobre el despegue y el obstáculo. No comprueba grounded, habilidades ni estados; esas condiciones pertenecen a decisión/ejecución.
- `isAreaClear()`: espacio sin material ni exclusiones; deliberadamente más restrictivo que la colisión de plataformas atravesables desde abajo.

Las consultas recorren directamente filas y columnas afectadas, sin barridos por píxel, simulación, objetos temporales ni recorridos de toda la sala. Usan materiales, área jugable y tipos de colisión ya disponibles en `CollisionWorld`; no mantienen una segunda caché geométrica. Los cambios de material siguen siendo visibles mediante la actualización local de colisiones de `RoomInstance`. Esto no representa una medición de rendimiento en HTML/móvil.

`TileType` declara una única vez sus caras de apoyo y bloqueo lateral. Sus métodos de colisión y las consultas leen esas mismas propiedades; La percepción no confunde celda ocupada con bloqueo en todas las direcciones. La consulta de recinto es geométrica general; no aplica la excepción específica del protagonista al atravesar parcialmente puertas abiertas.

### Visión de actores

`VisionField` guarda alcance, pendiente y umbral de muestras. `VisionQueries.observe()` rellena el array del llamador con actores activos visibles de su área y excluye al observador. Walker interpreta ese resultado en su controlador. `TerrainQueries.hasLineOfSight()` recorre las celdas y consulta su opacidad.
