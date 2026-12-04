# Migración de rooms al runtime de actores

## Propósito

Las rooms del remake se ejecutan con el runtime de actores y componentes. JSON es únicamente el formato de contenido; no define una segunda arquitectura.

El runtime de actores sustituyó al prototipo inicial de rooms, que reutilizaba entidades de la campaña original. Tanto el prototipo como el runtime de la campaña se retiraron de `revamp`.

## Referencia histórica

La campaña original está en la rama `master`. El commit de referencia es `a22fee904241e9c591cad048381a3d00d6cbc6af`. Consulta [el diseño histórico](LEGACY_GAME_DESIGN.md) para sus reglas.

Los assets y las fuentes de Tiled se conservan. El [contrato de autoría](REMAKE_DIRECTION.md) describe cómo se compilan los mapas de las salas a los paquetes JSON que lee el juego.

La sustitución del prototipo comenzó en `e49bd34591759caa579e0c64eb1814c7e3553621`. Los commits posteriores incorporaron actores, Walker, Nyam, controles, puertas, portales, percepción y combate.

## Arquitectura objetivo

| Dueño | Responsabilidad |
| --- | --- |
| `RunState` y estado de área | Salud, resolución, recompensas, residentes persistentes y estado de la partida. |
| `RunRuntime` | Cámara, presentación, input global y coordinación de áreas. |
| `AreaRuntime` | Simulación de un área y coordinación de sus actores. |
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

La [guía de actores y componentes con comportamiento](REMAKE_DIRECTION.md#actores-y-componentes-con-comportamiento) concreta dónde colocar la lógica al portar cada capacidad.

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

Estas reglas se resuelven mediante los componentes de combate de los actores.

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
- daño básico al jugador desde el combate de actores;
- Beam, burbujas físicas, emisores `EMPTY` y focos como actores. La atracción y el estallido en cadena se resuelven desde los componentes de cada burbuja.
- El combate de actores evalúa la recompensa de los actores elegibles al confirmar su derrota. Fruta, verdura y dientes son actores desde el vuelo hasta la recogida.
- Al cambiar de room se guardan y restauran los drops activos de cada área, tanto los que vuelan como los recogibles.

### Retirada del prototipo

`AreaRuntime` simula, dibuja y guarda residentes mediante `RuntimeWorld`. Se retiraron el contexto de entidades y los servicios anteriores de física, portales, combate y drops, junto con las ramas del prototipo que quedaban en las entidades de TMX.

La retirada de la campaña original elimina también el selector F11 y el comando `stage`. Los efectos de burbujas especiales siguen fuera del alcance actual.

## Persistencia

`PlacedArea` conserva un `RoomState` con los datos de los drops activos. El snapshot registra el identificador de comida o diente, la fase de vuelo o recogida y los valores de transformada y movimiento. Al reentrar, la factoría reconstruye cada drop con los recursos del runtime nuevo.

El registro de recompensas evaluadas por spawn permanece en `PlacedArea` al sustituir el snapshot. La reentrada aplica las reglas de encuentros del [GDD](GAME_DESIGN.md#p6a--estructura-y-ritmo).

## Reglas de trabajo

- Cada corte elimina sus callers antiguos; no añade compatibilidad indefinida.
- Una capacidad pendiente se declara pendiente en lugar de ejecutarse con el modelo anterior.
- Los sistemas coordinan actores; no duplican en ellos la propiedad de cuerpos ni toda la lógica local.
- La presentación traduce estado a imagen, pero no decide movimiento ni combate.
- Las API compartidas nuevas se acuerdan antes de cambiar sus entradas, salidas u orden de ejecución.
- Tras cada corte se ejecutan `git diff --check` y la compilación pertinente. La validación manual la realiza el usuario; no se lanza la aplicación para obtener logs.

## Criterios de finalización

La migración estará terminada cuando las rooms tengan:

- una única colección propietaria de actores por área;
- una única integración física para sus residentes;
- Beam, burbujas, combate provisional, efectos, drops y persistencia implementados mediante actores;
- resolución, portales, salud, debug y render consultando actores o estado de run;
- ningún caller de `MainAvatar`, `EntityWorld`, `EntityFactory`, `Meal`, `Projectile`, `Bubble` o `EntityState` en el runtime de rooms;
- ningún adaptador dual mantenido únicamente para conservar el prototipo JSON.
