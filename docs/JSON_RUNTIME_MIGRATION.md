# Migración de rooms al runtime de actores

## Propósito

Las rooms del remake se ejecutan con el runtime de actores y componentes. JSON es únicamente el formato de contenido; no define una segunda arquitectura.

Esta migración sustituye el prototipo inicial de rooms JSON, que reutilizaba cuerpos, estados, colecciones y servicios del juego TMX. La campaña TMX permanece separada y no es una compatibilidad que el runtime de actores deba conservar.

La referencia histórica del comienzo de esta sustitución es `e49bd34591759caa579e0c64eb1814c7e3553621`. Los commits posteriores construyeron progresivamente actores, Walker, Nyam, controles, puertas, portales, percepción y el primer combate local.

## Límites arquitectónicos

El runtime de rooms no debe crear, actualizar, renderizar ni consultar estas piezas legacy para suplir capacidades pendientes:

- `MainAvatar`, `Enemy`, `Creature extends Avatar` y `EntityState`;
- `EntityWorld`, `EntityFactory` y cuerpos `Entity`;
- `Meal`, `Projectile` y `Bubble` legacy;
- `GameplayContext` como frontera del remake;
- la física, portales, contactos y combate del prototipo.

Compartir datos, geometría, assets, constantes o utilidades puras sí es válido cuando no arrastra propiedad de cuerpos ni ciclos de actualización antiguos.

El término “híbrido” describe únicamente que algunas reglas jugables sencillas se inspiran en TMX. No autoriza puentes técnicos entre TMX/prototipo y actores.

## Arquitectura objetivo

| Dueño | Responsabilidad |
| --- | --- |
| `RunState` y estado de área | Salud, resolución, recompensas, residentes persistentes y estado de la partida. |
| `RunRuntime` | Cámara, presentación, input global y coordinación de áreas. |
| `AreaRuntime` | Simulación de una área y orden de sus sistemas. No es `GameplayContext`. |
| `RuntimeWorld` | Propiedad, actualización, render y retirada diferida de actores. |
| `RuntimeActor` | Transformada, movimiento, colisión, ciclo de vida y componentes. |
| Componentes y comportamientos | Capacidades locales, decisiones, estados y presentación. |
| Sistemas del runtime | Coordinación compartida: física, portales, contactos, combate, drops y persistencia. |

El orden previsto por frame es:

1. actualización de componentes y comportamientos;
2. ejecución de intenciones;
3. física, terreno y portales;
4. contactos y combate;
5. retirada diferida.

Un actor tiene una única transformada, un único cuerpo lógico y un único propietario. Un actor trasladado entre áreas no se actualiza dos veces en el mismo frame.

`AreaRuntime` delimita la sala en `RuntimeExecutionContext` durante su simulación. `RuntimeWorld` mantiene la colección de actores y cada componente recibe el actor que está actualizando o atendiendo un contacto.

## Alcance jugable actual

### Participantes

- Nyam es un actor propio.
- Walker es la única criatura que se conserva en esta iteración.
- No se portan los comportamientos existentes de Turner, BigWalker, Hopper ni Chaser. Sus comportamientos se rediseñarán en otra iteración; sus apariciones de contenido se retirarán aparte.

### Combate provisional

Se abandona por ahora el sistema complejo de almas, separación, recuperación, remate, latigazo y vuelo de cuerpos.

El combate provisional es deliberadamente sencillo:

- un impacto de burbuja sobre Walker lo paraliza;
- otro impacto válido sobre un Walker paralizado lo derrota;
- un ataque deliberado de Walker puede dañar al jugador;
- el contacto pasivo con una criatura no daña al jugador, salvo que una regla posterior lo cambie explícitamente;
- la derrota, el drop y la resolución del área ocurren una sola vez.

Estas reglas se implementan entre actores. No se reutiliza `RunCombatService` como fachada dual para `Enemy` y actores.

### Capacidades a portar

El runtime de actores debe incorporar, en este orden general:

1. Beam del jugador;
2. burbujas físicas y sus contactos;
3. combate provisional de Walker;
4. emisores de burbujas `EMPTY` de las rooms;
5. drops y pickups;
6. persistencia y restauración;
7. efectos ambientales cuando el GDD defina su comportamiento;
8. resolución de área y limpieza de adaptadores.

Los emisores actuales crean únicamente burbujas `EMPTY` directamente en `RuntimeWorld`. No usan `EntityFactory`, `Meal`, `Projectile` ni `Bubble` legacy. Las variantes `SPIKES` y `TORNADO` quedan fuera hasta que el GDD defina sus reglas.

## Estado de la migración

### Ya existe en actores

- `RuntimeActor`, componentes, `RuntimeWorld` y ciclo de vida;
- intenciones y FSM común;
- Nyam con movimiento, salto, animación y cámara;
- controles de teclado y táctiles;
- Walker con movimiento, terreno, percepción, huida y estallido;
- física y portales internos de actores;
- daño básico al jugador desde el combate de actores.

### Primer trabajo pendiente: retirar el híbrido

`AreaRuntime` todavía ejecuta simultáneamente el prototipo y el runtime nuevo. Hay que retirar del camino de rooms:

- `EntityWorld` y `GameplayContext`;
- creación legacy de enemigos y comidas;
- `RunPhysicsSystem` y `RoomPortalService`;
- `BubbleContactSystem` y `RoomBubbleEmitterService` antiguos;
- `RunCombatService` basado en entidades;
- `RunDropService` basado en `Meal` y pickups legacy;
- render, debug y getters que consultan `MainAvatar` o `EntityWorld`.

Durante este corte puede faltar temporalmente Beam, burbujas, drops y comidas. No se sustituyen silenciosamente por entidades antiguas.

### Actores nuevos preparados antes de conectarlos

Los actores de Beam, burbuja, drops y efectos se crean primero como piezas aisladas del runtime. Esta fase no modifica `AreaRuntime`, factorías de rooms, contenido ni sistemas de actualización.

### Después del corte aislado

La conexión se hará por incrementos pequeños:

- Beam que vuela y expira;
- burbuja vacía y conversión Beam → burbuja;
- impacto y paralización/derrota de Walker;
- burbujas ambientales `EMPTY`;
- drops en vuelo, aterrizaje y recogida;
- snapshots de datos y restauración;
- resolución, debug y retirada del código exclusivo del prototipo.

## Persistencia

Los snapshots contienen datos, nunca instancias, cuerpos pooled ni recursos de render.

La persistencia debe conservar:

- residentes relevantes del área;
- drops ya materializados y aún no recogidos;
- vuelos que deban restaurarse según el corte vigente;
- recompensa reclamada por spawn, sin volver a sortearla al reentrar.

La implementación actual de `RoomState` todavía contiene tipos y restauración ligados a `Meal`; se sustituirá junto con drops y pickups.

## Reglas de trabajo

- Cada corte elimina sus callers antiguos; no añade compatibilidad indefinida.
- Una capacidad pendiente se declara pendiente en lugar de ejecutarse con el modelo anterior.
- Los sistemas coordinan actores; no duplican en ellos la propiedad de cuerpos ni toda la lógica local.
- La presentación traduce estado a imagen, pero no decide movimiento ni combate.
- Las API compartidas nuevas se acuerdan antes de cambiar sus entradas, salidas u orden de ejecución.
- El código TMX se conserva intacto salvo que exista una tarea independiente para la campaña legacy.
- Tras cada corte se ejecutan `git diff --check` y la compilación pertinente. La validación manual la realiza el usuario; no se lanza la aplicación para obtener logs.

## Criterios de finalización

La migración estará terminada cuando las rooms tengan:

- una única colección propietaria de actores por área;
- una única integración física para sus residentes;
- Beam, burbujas, combate provisional, efectos, drops y persistencia implementados mediante actores;
- resolución, portales, salud, debug y render consultando actores o estado de run;
- ningún caller de `MainAvatar`, `EntityWorld`, `EntityFactory`, `Meal`, `Projectile`, `Bubble` o `EntityState` en el runtime de rooms;
- ningún adaptador dual mantenido únicamente para conservar el prototipo JSON.

El borrado o rediseño de la campaña TMX es un trabajo separado.
