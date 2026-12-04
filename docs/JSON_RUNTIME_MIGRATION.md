# Sustitución del prototipo por el runtime de actores

## Objetivo y lectura obligatoria

**El juego que carga rooms JSON debe ejecutarse íntegramente con la arquitectura de actores y componentes. Estamos sustituyendo su prototipo anterior, no manteniendo dos implementaciones interoperables.** El nombre de trabajo es **runtime de actores**; JSON es el formato de contenido, no otra arquitectura que haya que conservar.

Este documento es la fuente de verdad del alcance, inventario, progreso y procedimiento de esta migración. Debe leerse al retomar el trabajo, también tras una compactación de contexto. Las reglas jugables pertenecen a [GAME_DESIGN.md](GAME_DESIGN.md), la validación a [PROTOTYPE.md](PROTOTYPE.md) y el contrato de contenido a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md). No copiar aquí sus parámetros ni convertir descripciones técnicas antiguas en requisitos de compatibilidad.

## Las tres etapas: no confundirlas

| Etapa | Implementación | Destino |
|---|---|---|
| Campaña TMX legacy | `GameWrapper`, `Entity`, `Avatar`, `MainAvatar`, `Enemy`, `Projectile`, `Bubble`, `EntityState`, `EntityWorld`, factorías y estados originales. | Referencia separada. No adaptarla para soportar el runtime de actores. Su borrado será una decisión posterior. |
| Prototipo de rooms JSON | `RunRuntime`/`AreaRuntime` introdujeron mundos, áreas y reglas nuevas, pero conservaron cuerpos legacy, `GameplayContext`, `EntityFactory` y estados de `MainAvatar`. También introdujeron `Creature extends Avatar` y `CreatureState`. | Sustituir su ejecución y retirar sus adaptadores y callers. No es un segundo modo que debamos mantener funcionando. |
| Runtime de actores | `run/runtime/`, `RuntimeActor`, componentes y FSM común; integra el juego en las mismas rooms y run. | Única implementación de gameplay para rooms JSON. |

El problema original era que cambiar el jugador del prototipo obligaba a adaptar el flujo TMX por compartir `MainAvatar`. Conectar ahora actores nuevos con cuerpos del prototipo reproduce ese problema indirectamente.

La referencia histórica para inspeccionar el prototipo es `e49bd34591759caa579e0c64eb1814c7e3553621`. Es una fotografía del inicio de la sustitución: ya contenía el primer `RuntimeObject` y la FSM generalizada, pero todavía ejecutaba las rooms con entidades antiguas. Los commits posteriores hasta `22ccccf` conectan actores, Walker, jugador, controles, puertas, recogida, portales y visión. No revertirlos para recuperar compatibilidad.

## Reglas que prevalecen al implementar

- No crear puentes entre `RuntimeWorld` y `EntityWorld`: ni daños cruzados, ni visión conjunta, ni conversión de actores en `Avatar`, ni sincronización de cuerpos o posiciones duplicadas.
- No añadir overloads, hooks o adaptadores para mantener funcionando el prototipo. Al migrar un servicio, migrar o desconectar sus callers antiguos del flujo de rooms. Un caller antiguo no justifica conservar una API doble.
- No modificar las clases TMX para acomodar actores. Sí se pueden reescribir o eliminar piezas exclusivas del prototipo, incluida `CreatureState`, y adaptar servicios existentes de `run/` en lugar de duplicarlos por sistema.
- No exigir que todos los mecanismos funcionen durante cada corte. El usuario acepta probar movimiento sin disparos, criaturas sin captura, etc. Una función pendiente se declara pendiente; no se ejecuta mediante el modelo anterior para ocultar el hueco.
- Mantener código antiguo en el repositorio como referencia no significa instanciarlo, actualizarlo ni renderizarlo en la partida nueva. El estado híbrido actual es deuda de migración que se elimina, no un contrato.
- Reutilizar datos, assets, enums útiles y consultas geométricas no equivale a compatibilidad entre runtimes. Antes de reutilizar una clase, comprobar sus dependencias y retirar las que impongan cuerpos, estados o colecciones antiguas. La carpeta o el prefijo `Run` no garantizan independencia.
- Acordar con el usuario las modificaciones de API compartida antes de implementarlas, conforme a `AGENTS.md`. Esta hoja de ruta no aprueba firmas futuras.

## Arquitectura acordada

`RuntimeActor` representa cualquier participante de escena: jugador, criatura, proyectil, burbuja, pickup o efecto cuando necesite ciclo de vida propio. Se configura mediante composición; no habrá una subclase por especie ni una nueva jerarquía `Avatar`.

| Dueño | Responsabilidad |
|---|---|
| `RunState`, colocaciones y estado de área | Estado de partida, mapa generado, salud, resolución, recompensas y residentes persistentes. No poseen cuerpos legacy. |
| `RunRuntime` | Coordina las áreas de la room visible, entrada, cámara, presentación y transferencias diferidas entre áreas. |
| `AreaRuntime` | Orquesta la simulación local, terreno, sistemas e integración con el estado del área. No actúa como `GameplayContext` de entidades antiguas. |
| `RuntimeWorld` | Escena local: propiedad, identidad, actualización y retirada de actores. No es el mundo generado de la run ni un segundo orquestador de reglas. |
| `RuntimeActor` y componentes | Una transformada, un movimiento, una colisión y un ciclo de vida por actor; capacidades y lógica local compuestas; presentación opcional. |
| Controlador / comportamiento / FSM | Input o percepción → decisiones. Los estados reutilizables contienen el ciclo de sus acciones, timers y solicitudes de efectos. Evitar trasladar toda su lógica al `update` del controlador. |
| Motor y sistemas compartidos | Ejecutan intenciones y resuelven integración, terreno, contactos, portales y combate entre actores. Los sistemas se justifican por coordinación compartida; no extraer toda lógica local a sistemas como en un ECS. |
| Renderer | Traduce estado físico y de comportamiento a presentación. No cambia decisiones, orientación o movimiento para seleccionar animación. |

El orden actual de actores en el área es actualización de componentes/comportamientos → ejecución de intención → física/portales → combate → retirada diferida. Las transferencias entre áreas se completan después de actualizar ambas. Conservar este contrato al conectar nuevas capacidades; cualquier cambio necesario se plantea explícitamente. No duplicar integración ni actualizar dos veces un actor trasladado.

Un enemigo capturado conserva una propiedad clara y única: no puede seguir actualizándose simultáneamente como actor libre y cautivo. La forma concreta del componente de captura queda por acordar al portar ese corte.

## Inventario del prototipo y destino

Este inventario identifica piezas que hay que inspeccionar al portar cada capacidad; no exige conservar sus clases o firmas.

| Capacidad anterior | Lugares de referencia | Destino de la sustitución |
|---|---|---|
| Entrada y jugador | `PlayerInputController`, `MainAvatar`, `MainAvatarStateFactory`, `Entity`/estados de movimiento | `RuntimePlayerController`, motor y componentes del actor. Retirar llamadas antiguas del flujo de rooms. |
| Criaturas | `Creature`, `CreatureState`, `WalkerInstinct`, familias `EnemyBehavior`, Turner/BigWalker/Hopper/Chaser y sus clases | Actores configurados por especie, FSM y capacidades compuestas. Portar una especie cada vez; no crear las pendientes con `EntityFactory`. |
| Movimiento y contactos | `GameWrapperAssistant`, `CollisionBody`, `RunPhysicsSystem`, `EntityWorld` | Física de actores. Recuperar las reglas necesarias sin integrar también cuerpos antiguos. |
| Terreno y navegación | `RoomInstance`, materiales, `CollisionWorld`, `RoomCollisionWorld`, `NavigationCollisionWorld`, `TerrainQueries`, `RoomNavigation` | Conservar geometría y contenido útiles; adaptar fronteras que dependan de `MainAvatar`. |
| Portales | `RoomPortalService`, cuerpos `CollisionBody`, transferencia de `MainAvatar` | `RuntimePortalSystem`, mismo actor y traslado diferido. Retirar conexiones y render de portales del prototipo. |
| Percepción | `VisionQueries`, `VisionField`, `VisionTrait`, debug de avatares | Observar solo actores y terreno. Reutilizar consulta geométrica; retirar callers/overloads del prototipo, no crear un API paralelo por compatibilidad. |
| Disparo | Estados de `MainAvatar`, `Projectile`, `ProjectileStateFactory`, `EntityFactory` | Acción del jugador y proyectil actor: creación, vuelo, impacto, expiración y beam → burbuja. |
| Burbujas y contactos | `Bubble`, `BubbleContactSystem`, `BubbleTerrain`, `BubbleAttractionService` | Actores y componentes; contactos y cadenas entre actores. Reutilizar cálculos puros de terreno/atracción cuando proceda. |
| Emisión ambiental | `RoomBubbleEmitterService`, `EntityFactory.bubble`, efectos Spikes/Tornado | Emisores crean burbujas actor y efectos actor. Ningún fallback a proyectiles legacy. |
| Combate, almas y derrota | `RunCombatService`, `CombatResident`, `SeparatedSoul`, `DefeatedBodyFlight`, `CreatureBurst` | Interacciones y ciclos de vida del runtime de actores. Conservar la dirección jugable vigente, no reducir permanentemente todo impacto a retirar al enemigo. |
| Daño y salud | `RunSurvivalService`, `ToothHealth`, estados de muerte de `MainAvatar` | Reutilizar salud de run y servicio adaptado al jugador actor; retirar entrada antigua del flujo de rooms. |
| Drops y pickups | `RunDropService`, `DropLaunch`, `RunPickup`, `Meal`, `EntityFactory`, estados de comida | Residentes del runtime de actores, con vuelo, recogida, efectos y persistencia. No mantener física/colecciones alternativas para conservarlos. |
| Resolución y puertas | `RoomCompletionService`, `EntityWorld.hasUnresolvedEnemies`, vuelos del servicio de combate | Estado de combate de actores y área; considerar roles y fases pendientes según diseño, sin sumar resultados de ambos modelos. |
| Persistencia | `RoomState`, `PlacedArea`, reclamación de recompensa por spawn, guardado de drops | Datos de residentes y restauración en actores, sin referencias a entidades pooled ni duplicar recompensas. |
| Pantalla, consola y debug | `GameScreen`, getters de `RunRuntime`, `NavigationDebugRenderer` | Consumidores de actores/estado de run. Retirar getters de `MainAvatar` y comandos conectados al combate antiguo. |

## Auditoría actual — 4 de diciembre de 2026

### Ya conectado en actores

- Base compositiva: `RuntimeActor`, componentes, `RuntimeWorld`, factorías y FSM común `ActorStateMachine`.
- Walker: cuerpo, terreno, avance/retroceso/observación, visión, huida y F10. Su comportamiento puede necesitar más refinamiento; no se ha portado todo el bestiario.
- Nyam: cuerpo propio, movimiento, salto mantenido, margen de entrada al aterrizar, salto aéreo condicionado, animación y cámara. No se crea un `MainAvatar` duplicado.
- Teclado y controles táctiles; puertas y traslado por portales del mismo actor, con impulso e inercia.
- Recogida usando la caja del jugador actor, **pero los objetos recogidos siguen perteneciendo al prototipo**. Esto no completa la migración de drops.

### Cambios locales aún sin commit

El árbol de trabajo contiene el estallido del Walker: estados de proximidad fatal y mecha, `RuntimeCombatSystem` aplicado solo a actores locales, daño mediante `RunSurvivalService`, invulnerabilidad y presentación de derrota. Compila; necesita validación jugable. La proximidad fatal vuelve a observar a intervalos y cancela al perder visión o distancia. El jugador parpadea durante la invulnerabilidad y los efectos del estallido siguen avanzando durante la derrota. No confundir estos cambios con el estado del último commit ni descartarlos al retomar.

Esta implementación todavía tiene límites: otros actores requieren capacidad de recibir golpes; no están conectados disparo, extracción/remate, drops ni el ciclo completo de derrota. Un impacto solicita retirada en el primer componente de combate. No es la regla final para cualquier enemigo.

### Acoplamientos que deben desaparecer

1. `AreaRuntime implements GameplayContext`: aún posee `EntityWorld`, carga `Enemy`/`Meal` con `EntityFactory`, mantiene métodos de contexto antiguos y actualiza/renderiza ambos conjuntos. El fallback de especies no migradas no es arquitectura válida.
2. Dos físicas en el área: `RunPhysicsSystem` para residentes del prototipo y `RuntimePhysicsSystem` para actores. El primero debe salir de la partida nueva.
3. Dos sistemas de portales: `RunRuntime` conecta ambas parejas, consume avisos de ambos y `AreaRuntime` guarda ambos tránsitos. Retirar el camino `RoomPortalService` y `transferPlayerTo`; conservar el de actores.
4. `RoomCompletionService` combina `EntityWorld`, `RunCombatService` y `RuntimeWorld`. Sustituirlo por resolución basada únicamente en actores y estado del área.
5. `RunSurvivalService` ya no expone `hit(MainAvatar)` ni un `DeathPoseState` de `EntityState`. Se retiró su hook de `GameplayContext`/`MainAvatar` y la llamada del estallido antiguo. El servicio atiende solo al jugador actor; el resto de la ejecución híbrida del área sigue pendiente de desconexión.
6. `RunDropService` recoge con el jugador nuevo, pero crea `Meal` y mantiene `DropLaunch`/`RunPickup` bajo la física anterior. `RoomState.restore()` vuelve a esos servicios.
7. `RoomBubbleEmitterService`, `BubbleContactSystem` y `RunCombatService` siguen ejecutando mecanismos antiguos. Estar en `run/` no los convierte en capacidades migradas.
8. `VisionQueries` contiene entradas para ambos modelos; `RunRuntime` dibuja percepción de ambos. Retirar los callers del prototipo y su camino obsoleto; conservar la geometría útil.
9. `RunRuntime.getMainAvatar()` y getters de servicios antiguos siguen expuestos. `GameScreen` y comandos de depuración conservan consumidores; auditarlos al desconectar el prototipo.

**Estos puntos son defectos pendientes de la sustitución, no excepciones autorizadas.** No ampliarlos para conectar la siguiente función.

## Secuencia de trabajo desde aquí

### 1. Cerrar el corte Walker–Nyam y desmontar la ejecución híbrida

Revisar los cambios locales de daño conforme a las reglas anteriores. Retirar del camino activo del área la creación, actualización, física, contactos, portales y render del prototipo; adaptar resolución, debug y consumidores de pantalla a lo realmente disponible en actores. Migrar o desconectar entradas antiguas de servicios reutilizados, sin tocar TMX para acomodarlos.

Es aceptable que temporalmente no aparezcan comidas, emisores o especies aún no portadas. Hacer explícito qué contenido no está soportado; no sustituir silenciosamente otra especie por Walker ni recurrir a `EntityFactory`. La forma de comunicar contenido pendiente se decide al implementar, sin inventar texto de producto.

**Salida:** la room ejecuta solo actores Nyam/Walker con movimiento, percepción, daño y navegación; ninguna función pendiente dispara el runtime anterior. Registrar qué capacidad quedó pendiente y qué callers se retiraron.

### 2. Disparo y proyectil

Conectar acción del jugador a un proyectil actor y portar origen, alcance, geometría, vuelo, colisión, impacto y expiración. Preparar su conversión en burbuja sin crear una `Bubble` antigua. Consultar los ajustes existentes y las reglas vigentes antes de fijar valores.

**Salida:** disparo propio comprobable; no `MainAvatarStateFactory`, `Projectile` ni estados/factorías legacy en su ejecución.

### 3. Burbujas y ciclo de combate vigente

Portar burbujas, atracción, contactos, rebote del jugador, agrupación, presión/cadenas y expiración; integrar el ciclo vigente de almas/cuerpo/remate y restitución cuando corresponda según diseño. No asumir que la descripción histórica de captura en burbuja sigue siendo la regla final. Acordar propiedad, eventos y API antes del corte.

**Salida:** jugador, criatura, ataque y objetivo interactúan solo como actores; ningún cautivo se actualiza dos veces ni necesita un `Avatar` de respaldo.

### 4. Drops, pickups y estado persistente

Adaptar creación, lanzamiento, aterrizaje, recogida, efectos y guardado/restauración a actores. Mantener el estado de área y control de recompensa por spawn sin duplicación ni exploits al reentrar. Los snapshots contienen datos, no instancias ni recursos de render.

**Salida:** abandonar/revisitar rooms conserva los residentes pertinentes y no reproduce recompensas reclamadas; una sola física y un solo dueño de cuerpos.

### 5. Emisores y efectos ambientales

Crear burbujas ambientales desde definiciones existentes; portar Spikes/Tornado y sus ciclos/portales/expiraciones con la física compartida de actores. No reactivar los servicios antiguos para cubrir tipos pendientes.

**Salida:** contenido ambiental funciona sin `EntityFactory`, `Bubble` o `Projectile` legacy.

### 6. Resto de criaturas e integración final

Portar las especies una a una con composición y estados reutilizables, validando personalidad y capacidades. Revisar resolución por rol, derrota, vuelos, puertas, transferencias, persistencia, render/debug y limpieza de recursos con el conjunto completo. No introducir pathfinding u otra arquitectura no solicitada.

**Salida:** contenido soportado creado por factorías propias; ninguna rama de la partida de rooms depende del modelo de entidades del prototipo. Eliminar adaptadores y código exclusivo del prototipo sin consumidores. El borrado de la campaña TMX es otro trabajo.

## Cómo retomar tras perder contexto

1. Leer `AGENTS.md`, este documento y la sección pertinente de su documento dueño. No deducir requisitos actuales de nombres legacy o de una descripción técnica histórica.
2. Revisar `git status --short`, diff local y últimos commits. No sobrescribir cambios del usuario ni asumir que lo pendiente está commiteado.
3. Localizar el corte activo y seguir sus callers reales desde `GameScreen` → `RunRuntime` → `AreaRuntime` → actores/componentes/sistemas. Comparar el mecanismo antiguo con `git show e49bd345:<ruta>` cuando haga falta; no conectarlo como solución.
4. Antes de editar, identificar dueño de estado, punto de actualización, colecciones consultadas y retirada del camino anterior. Si la propuesta pide aceptar `MainAvatar` y `RuntimeActor` o sumar ambos mundos, volver a diseñarla.
5. Si hace falta cambiar un contrato compartido no acordado, explicar entradas/salidas/reglas y pedir acuerdo. No usar la migración como autorización general de nuevas APIs.
6. Implementar un corte; quitar sus callers obsoletos. Ejecutar `git diff --check` y compilación pertinente. No ejecutar el juego para obtener logs; el usuario valida runtime. No crear/modificar tests ni hacer commits sin petición expresa.
7. Actualizar aquí el progreso real, huecos, validación y siguiente corte. No copiar reglas jugables ni mantener una segunda descripción completa de APIs.

## Criterios de finalización

- La partida de rooms tiene una única colección propietaria de actores por área y una única integración física para sus residentes.
- No crea ni ejecuta `MainAvatar`, `Enemy`, `Creature extends Avatar`, `Meal`, `Projectile`, `Bubble`, `EntityWorld` o `EntityState` para suplir capacidades pendientes.
- Servicios y consultas de gameplay no ofrecen caminos dobles para compatibilidad con el prototipo. Las dependencias compartidas restantes son datos, recursos o utilidades independientes justificadas.
- Cierre, puertas, salud, almas/remate, drops, portales, persistencia y debug consultan el runtime de actores o el estado de run pertinente, no colecciones antiguas.
- Presentación no decide comportamiento; estados/controladores/componentes conservan sus responsabilidades; no hay actualización o propiedad duplicada.
- El juego se ha validado por cortes y conjuntamente, con limitaciones explícitas. La documentación describe la realidad y ninguna instrucción vuelve a autorizar puentes temporales.
