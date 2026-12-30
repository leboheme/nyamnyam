# Nyam Nyam — Arquitectura del revamp

El revamp organiza el juego en actores compuestos. Un actor representa algo que existe en la escena, como Nyam o una burbuja. Sus componentes reúnen el estado y la lógica de sus capacidades. El área de la room gestiona el ciclo de vida de sus actores y la simulación compartida.

Las reglas jugables viven en [GAME_DESIGN.md](GAME_DESIGN.md). La autoría, el contenido y la integración de las mecánicas se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Actores y componentes

- Un actor tiene identidad, transformada y ciclo de vida propios. Puede participar en la escena aunque sea invisible.
- Un componente puede guardar estado, tomar decisiones y reaccionar a contactos o impactos. El callback recibe al actor dueño. Las capacidades reutilizables se comparten por composición cuando aparece un segundo uso.
- El montaje de un actor de runtime vive en la factoría de su familia. La factoría instancia el actor, configura su transformada y compone sus componentes y su presentación. Los estados y componentes piden la creación a esa factoría cuando les toca generar un actor.
- Cada clase declara su responsabilidad en un Javadoc breve junto a su definición. La guía recoge las fronteras entre piezas y los criterios para diseñarlas.

La fábrica de criaturas compone el dibujo propio de cada especie con `CreaturePresentationRenderer`. La capa común lee el combate y el enfado, aplica el tinte y pasa un desplazamiento visual al dibujo. La posición del actor y sus cajas siguen siendo datos de simulación. `BubbleRenderer` usa el tipo expuesto por `BubbleCapture` para componer la pose del cautivo y lee los temporizadores y el empuje de la burbuja para elegir su presentación.

### Cómo elegir dónde implementar una regla

Empieza por identificar quién posee el estado que cambia. Mantén una única fuente de verdad para cada dato y expresa los cambios mediante operaciones del dominio. Por ejemplo, `CreatureComponent` gestiona el enfado y su duración. La captura le comunica qué ha ocurrido mediante `onCaptured` y `onReleased`. Así, la burbuja puede suspender y liberar al actor sin conocer sus reglas de enfado.

| Necesidad actual | Dónde resolverla | Ejemplo |
| --- | --- | --- |
| Cambiar una regla de una capacidad existente | Método del componente que posee el estado | `CreatureHealth.restoreHalf()` |
| Dar una capacidad opcional a ciertos actores | Componente que la factoría añade según la especie | `CreatureFactory` omite `BubbleCapturable` para Walker X |
| Permitir distintas interpretaciones de una misma operación | Interfaz que los componentes implementan directamente | `PlayerComponent`, `CreatureHealth`, `FireComponent` y `BreakableComponent` implementan `Health` |
| Variar la conducta conservando el estado común | Estrategia dentro del componente | `CreatureComponent` delega en `CreatureStrategy` |
| Organizar una conducta en fases con entrada, salida y transiciones | Máquina de estados dentro de la estrategia | `FSMCreature` |
| Comunicar un hecho a otros componentes del mismo actor | Evento local mediante una interfaz específica | `CaptureHandler` |
| Resolver interacciones entre actores en un orden compartido | [Sistema](#cuándo-crear-un-sistema) | `CombatSystem`, `PhysicsSystem` |

Elige cada pieza por la necesidad que resuelve. Si un componente puede implementar el contrato por sí mismo, una clase que solo reenvía llamadas añade otra dependencia a cada consumidor.

El emisor describe el impacto y el receptor interpreta sus consecuencias. Por ejemplo, `CombatSystem` comprueba el solape y entrega el impacto. `Health.receiveDamage` devuelve si el receptor lo aceptó porque el proyectil necesita saber si ha consumido un contacto. En cambio, los eventos de captura comunican un hecho ya confirmado. Si un sistema necesita preguntar por una especie concreta, revisa si la factoría puede expresar esa diferencia al componer el actor.

Durante el prototipo, cuando se acuerde sustituir un contrato, migra sus consumidores en el mismo cambio y retira la API anterior. Conserva una vía de compatibilidad solo si hay una necesidad concreta.

## Contexto de ejecución

`RoomRuntime` abre `RoomSimulationContext` durante la simulación de su sala y restaura el contexto anterior en `finally`. Los accesos tipados a la sala activa, su geometría de colisión, su área de actores y su servicio de combate fallan fuera de ese tramo.

Cuando una capacidad necesita uno de esos servicios durante la simulación, lo consulta en el punto de uso. Por ejemplo, un ataque consulta el área para buscar objetivos y el servicio de combate para entregar los impactos. `RoomSimulationContext.currentPlayer()` da acceso directo al actor del protagonista de la sala, incluso durante una suspensión temporal de su colisión. La room conserva la propiedad de las instancias y los constructores reciben los datos de configuración propios de cada capacidad.

La construcción y el render ocurren fuera del contexto. Por ejemplo, el overlay de depuración lee la caja activa del componente de ataque. Para incorporar otro servicio al contexto, comprueba que pertenezca a la sala activa y se necesite durante la simulación.

El paquete `run/runtime` contiene las piezas compartidas de los actores y los sistemas de simulación. Sus subpaquetes `bubble`, `drop`, `effect`, `player` y `projectile` agrupan las capacidades propias de cada familia. Las definiciones y la geometría de salas viven en `room`; los cerebros y estados de criaturas viven en `run/creatures`. Los nombres de las clases de actor omiten el prefijo `Runtime` porque su paquete ya establece ese contexto.

`RunRuntime` muestrea los controles en `PlayerInput`. Durante la simulación, el controlador de Nyam lee esa muestra mediante `RoomSimulationContext.currentPlayerInput()`.

`RunState` conserva una sola instancia mutable de `CharacterStats` durante la run. `PlayerComponent` la referencia y expone `getStat(Stat)` a las capacidades del actor y a las consultas de IA; el motor y el ataque no retienen otra referencia a las stats.

## Cuándo crear un sistema

Empieza por montar el actor con sus componentes y registrarlo en el área. Si la decisión pertenece al actor, el componente puede tomarla incluso cuando necesita consultar a otros actores. Una burbuja puede detectar solapes, decidir cuándo estalla y avisar a sus vecinas. Cada vecina procesa el impacto según su propio estado.

Un sistema tiene sentido cuando varios actores necesitan una resolución común y un orden compartido. La física es el ejemplo central. Integra el movimiento, decide qué superficie se cruzó primero y comunica el resultado del contacto. El componente del actor interpreta ese resultado según su comportamiento. El perfil de terreno pertenece a `ActorCollision`; `PhysicsSystem` aplica una vista de `CollisionWorld` según el perfil, y la navegación usa la misma interpretación de las tiles cuando corresponde. Los perfiles y su asignación se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#física-de-sala-y-vuelos-de-drops).

`PhysicsSystem.resolveRebound()` busca el primer cruce desde arriba entre un actor con `Rebound` y una superficie con `ReboundSurface`. Nyam decide si puede rebotar mediante `Rebound.canRebound(actor)`. La burbuja ofrece apoyo mediante `BubbleComponent.canReboundFrom()` hasta que se solicita el estallido. La física ajusta la posición y llama a `Rebound.rebound(actor)`.

Los componentes que implementan `MovementHandler` pueden limitar el tiempo de integración con `limitMovementTime()`. La física comunica el desplazamiento efectivo mediante `onMovementStep()` y el bloqueo mediante `onTerrainContact()` antes de continuar con el siguiente eje. Desactivar la colisión o retirar al actor interrumpe el movimiento. Los actores creados durante la integración empiezan a moverse en el siguiente ciclo.

El combate resuelve los contactos entre cajas de ataque y zonas vulnerables. Los actores activan sus ataques y eligen cuándo pedir su resolución. Un proyectil, por ejemplo, puede hacerlo por tramos de vuelo. Las cajas de combate pueden seguir las dimensiones del cuerpo. Las capas físicas se ocupan de las interacciones de movimiento.

## Decisión y percepción

Los enemigos toman sus decisiones en sus controladores y las expresan como intenciones que ejecuta la simulación común. Una máquina de estados permite organizar comportamientos con fases y transiciones. Por ejemplo, una criatura puede pasar de merodear a huir y reaccionar de otra forma al quedarse sin salida. Cada enemigo define sus propias decisiones y puede reutilizar la máquina de estados si su comportamiento la necesita.

`CreatureComponent` reúne la identidad y el comportamiento de la criatura. La factoría registra el componente antes de iniciar la estrategia para que la acción inicial pueda consultar las propiedades de la criatura. En cada actualización, el componente procesa el temporizador del enfado antes de llamar a `CreatureStrategy.update`. `FSMCreature` implementa la estrategia con una FSM y un cerebro. El cerebro registra sus estados y transiciones. Las reacciones compartidas de daño y derrota siguen en `FSMCreature` por ahora.

La factoría añade `BubbleCapturable` a los actores que admiten captura. Esta capacidad comunica los eventos a los componentes del actor que implementan `CaptureHandler`. Tras suspender al cautivo, `BubbleCapture` dispara `onCaptured`. `CreatureComponent` cancela el enfado y avisa a la estrategia. La FSM vuelve a la acción inicial y los estados de ataque liberan su activación al salir. Si la burbuja caduca, `onReleased` se dispara tras reactivar al actor y restaurar su resistencia parcial. La criatura se enfada y la FSM entra en `HURT`. El estallido solicita la derrota directamente.

El cerebro decide cuándo actuar y cómo encadenar acciones. Los estados reutilizables ejecutan acciones configurables y gestionan su entrada, actualización y salida. Al añadir una acción que pueden compartir varios cerebros, se implementa en un estado independiente. Los umbrales, probabilidades y decisiones de transición propios de cada criatura quedan en su cerebro.

Los cerebros y los estados de criatura usan `AiQueries` como entrada única para percepción, terreno, escala de sala y proyección de movimiento. Esta fachada obtiene los datos de la sala y delega los cálculos en `TerrainQueries` y `MovementProjectionQueries`. No entrega el actor del protagonista a los cerebros y filtra su actividad. `TerrainQueries` recibe geometría explícita y también sirve a otros sistemas sin depender de la run; `MovementProjectionQueries` calcula con velocidades y gravedad explícitas. El cerebro decide cuándo consultar, aplica los límites de locomoción de la criatura y elige su acción. Por ejemplo, Boof consulta el rumbo mediante `AiQueries.nextPlatformStepToPlayer()` y usa `SupportedAdvanceState` para avanzar mientras haya espacio y apoyo. Las consultas y los estados de salto y descenso siguen disponibles para criaturas con movilidad avanzada.

El enfado es independiente de la acción actual. `AiQueries.rollAgainstPlayer(observer, baseChance)` realiza una única tirada y devuelve `true` para el resultado potencialmente perjudicial para Nyam. Con Nyam inactivo devuelve `false`. Aplica el [enfado del observador](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y la [suerte de Nyam](CHARACTERS.md#stats-y-valores-iniciales) y limita la probabilidad final a 0–1. El comportamiento decide cuándo tirar y qué resultado perjudica a Nyam. Para decisiones indiferentes al jugador, como la duración de una patrulla, usa la aleatoriedad ordinaria.

`WalkerFamilyComponent` recibe los contactos de cada Walker. El cerebro configura la acción de alarma, la probabilidad de correr hacia Nyam y, para Walker X, la reacción al tocar a Nyam en carga. La acción actual determina si puede recibir o transmitir la alarma. Al salir de patrulla por contagio, el componente consulta `AiQueries.playerPosition()` y fija el rumbo una vez para esa reacción.

La regla de percepción también se aplica al acceso indirecto. Un estado que lee geometría mediante `RoomSimulationContext.currentTerrain()` está consultando terreno. Entregar un ataque al servicio de combate mediante `currentCombat()` forma parte de la resolución de impactos.

La física, la construcción de la sala y los overlays que visualizan el precálculo pueden acceder directamente a la geometría. El [contrato técnico](REMAKE_DIRECTION.md#consultas-de-terreno-y-capacidades-compartidas) describe las consultas disponibles.

Una consulta compartida sirve cuando varios comportamientos necesitan la misma información. Un componente conserva el estado y toma las decisiones de su actor. Un sistema coordina los casos que requieren una resolución común entre actores.

## Simulación y límites

La room coordina las fases de actualización. Los componentes deciden qué hacer, se aplican las intenciones, la física resuelve el movimiento y el combate procesa los impactos. La retirada de actores se difiere hasta el final de la simulación. `ActorWorld.add()` llama a `ActorComponent.onSpawn()` y la retirada o descarga llama a `dispose()`. `TerrainOccupancy` registra una celda física durante ese ciclo; la sala conserva la geometría base y el registro libera únicamente su contribución. Las consultas de terreno siguen usando la geometría efectiva de la sala. El precálculo de plataformas se invalida mediante la revisión de colisión, sin modificar los contratos de `AiQueries`.

El estado de partida y el estado de cada room se mantienen separados de las definiciones de contenido. Las reglas de juego independientes de plataforma viven en `core`. La pantalla coordina entrada, interfaz y transiciones. Los recursos de presentación se cargan y descargan con la pantalla que los utiliza.

## Composición visual del terreno

`RoomRenderer` delega las rooms con arte pintado en `RoomVisualRenderer`, que dibuja las celdas de `RoomVisualConfig` sin consultar colisiones. Las texturas referenciadas pertenecen a `MediaManager.GAME`. Para formatos anteriores, compone terreno visual, bordes finos y caras físicas fuera de la simulación. `RoomTileCatalog` carga las piezas y pesos del tema; la elección de base usa una seed independiente del azar de gameplay. La cuadrícula de caras es propiedad de `RoomInstance` y no se deriva del dibujo. El loader es la frontera de compatibilidad para los catálogos antiguos. Los detalles de autoría pertenecen al [contrato de presentación](REMAKE_DIRECTION.md#presentación-modular-del-escenario).
