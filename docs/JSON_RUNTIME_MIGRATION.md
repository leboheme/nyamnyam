# Migración del runtime JSON a objetos propios

## Propósito y límites

Este documento conserva el **plan de migración**. El contrato que ya funciona se describe en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md), las reglas del juego en [GAME_DESIGN.md](GAME_DESIGN.md) y las comprobaciones jugables en [PROTOTYPE.md](PROTOTYPE.md). Los nombres y firmas que se proponen aquí aún no son un contrato implementado.

La meta es que las rooms JSON simulen jugador, criaturas, proyectiles, burbujas y, cuando convenga, pickups mediante objetos del runtime JSON. La lógica TMX legacy sigue disponible durante la migración. No se añadirán hooks a `Entity` ni se modificarán `EntityState`, `Avatar`, `MainAvatar`, `Projectile`, `Bubble` o `EntityWorld` para acomodar la nueva arquitectura. `Creature` y `CreatureState` sí pertenecen al flujo JSON y pueden migrarse o retirarse. Al final, el código legacy sin consumidores podrá eliminarse en un paso separado.

La migración se hará por cortes jugables: cada corte debe dejar el flujo JSON utilizable y permitir comparar su comportamiento anterior y posterior. Un puente temporal se ubicará en `run/`, con un dueño y una fecha de retirada claros; no debe convertirse en una nueva dependencia del código legacy.

## Estado al redactar este plan

| Parte | Estado |
|---|---|
| `ActorStateMachine` | Hecho. Ya coordina las acciones de `Creature` y no depende de `EntityState`. |
| `ActorController`, `PlayerInput` y `PlayerInputController` | Hechos como primer corte de entrada. El controlador todavía llama a `MainAvatar`. |
| `RuntimeActor` y componentes propios | Primer corte creado en `run/runtime/`: cualquier participante de escena tiene transformada, movimiento, colisión, ciclo de vida y render opcional. `RuntimeWorld` posee actores, actualización básica, render y retirada diferida; `RuntimeActorBehavior` es un componente opcional, `RuntimeCreatureComponent` contiene la identidad de una criatura, `RuntimeCombatComponent` su participación en combate y `RuntimeIntentComponent` separa decisión y ejecución. `AreaRuntime` orquesta `RuntimeIntentSystem`, `RuntimePhysicsSystem` y `RuntimeCombatSystem`. Los `WALKER` del layout ya se crean en este runtime. |
| `Creature` | Sigue heredando de `Avatar`; `CreatureState` adapta la FSM al ciclo y la animación de `Entity`. |
| Mundo y sistemas JSON | `AreaRuntime` todavía usa `EntityWorld` y residentes legacy. |

## Contrato a cerrar antes del paso 2

El objeto común necesita **transformada** (posición, tamaño y orientación), **movimiento** (velocidad, aceleración e inercia si procede), **colisión** (forma/capa y actividad), **ciclo de vida** (activo, retirada y limpieza) y **presentación** (sprite/animación o dibujo provisional). Un actor añade un controlador opcional que convierte input, percepción u otra fuente en intención. La FSM pertenece al controlador o al comportamiento, no al render.

Hay que acordar expresamente las entradas, salidas y reglas de la API compartida antes de codificarla, como exige `AGENTS.md`. En concreto:

1. **Datos y propiedad:** qué guarda `RuntimeActor`, qué guarda cada componente y quién asigna el ID estable. Evitar duplicar posición o velocidad en sistemas distintos.
2. **Orden por frame:** muestreo de input/percepción, decisión, movimiento, colisiones y contactos, presentación y retirada. Las mutaciones durante una iteración deben diferirse cuando puedan invalidarla.
3. **Colisión:** qué expone un objeto al sistema físico y cómo se expresan suelo, paredes, portales y cuerpos no sólidos. Reutilizar geometría de room sin hacer que el objeto nuevo herede de `Entity`.
4. **Ciclo de vida:** diferencia entre desactivar colisiones, mantener un vuelo o animación y retirar el objeto definitivamente; quién libera los recursos y cuándo.
5. **Presentación:** cómo elige animación a partir del estado físico y de la intención, y quién posee atlas y renderers. El render no cambia el comportamiento.

No fijar una jerarquía, un ECS, pooling general ni interfaces para cada componente antes de que el primer corte con `Creature` demuestre que hacen falta.

## Secuencia de implementación

### 1. FSM común — hecho

`ActorStateMachine` ya generaliza la FSM de la criatura. Conservarla como fuente de la acción actual. La animación física de salto/caída sigue temporalmente en `CreatureState` hasta migrar el cuerpo.

### 2. Base de objetos JSON

El primer corte implementado en `run/runtime/` contiene `RuntimeActor`, `RuntimeTransform`, `RuntimeMotion`, `RuntimeCollision`, `RuntimeLifecycle`, `RuntimeRenderer`, `RuntimeSpriteRenderer`, `RuntimeWorld`, `RuntimeComponent`, `RuntimeActorBehavior`, `RuntimeCreatureComponent`, `RuntimeCombatComponent`, `RuntimeCombatSystem`, `RuntimeIntent`, `RuntimeIntentComponent` y `RuntimePhysicsSystem`. Un actor no hereda de `Entity`; el mundo posee los actores, actualiza los activos, traduce intención, dibuja los que tienen presentación y retira al final del frame los marcados. Los componentes se inicializan al añadirse, reciben la actualización del actor y se liberan al retirar este. `RuntimeMotion.affectedByGravity` configura la caída sin reutilizar la semántica física de `CollisionLayer` legacy. `RuntimeCreatureComponent` aporta especie, talla, rol de sala y perfil de drop; no decide ni mueve. `RuntimeCombatComponent` permite recibir un impacto y solicitar retirada, todavía sin drops, almas ni animaciones de derrota. `RuntimeIntentComponent` contiene la intención efímera producida por el comportamiento y consumida por física/combate. `RuntimeActorBehavior` conecta un `ActorController` opcional. La física del área seguirá siendo propietaria de la integración del movimiento y de la resolución de colisiones.

`RuntimeWorld` actualiza los comportamientos y posee los actores, pero no decide intención ni resuelve combate. `AreaRuntime` ejecuta la secuencia local: mundo, `RuntimeIntentSystem`, `RuntimePhysicsSystem`, `RuntimeCombatSystem` y limpieza. La intención, la física y el combate reciben así el contexto de la sala. Los `WALKER` del layout JSON ya se crean en `RuntimeWorld` con `RuntimeCreatureFactory`; por ahora no reciben impactos del proyectil legacy ni generan drops. Sus estados de avance y retroceso consultan suelo y paredes para terminar el movimiento. `VisionQueries` observa también actores activos del runtime con la misma geometría; Walker puede detectar a Nyam y huir hasta agotar una distancia corta o encontrar un obstáculo. F10 dibuja su cono potencial. La huida necesita validación jugable.

**Salida:** un objeto JSON puede tener identidad, transformada, movimiento, colisión, presentación y ciclo de vida sin heredar de `Entity`.

### 3. Creature completo

Migrar `Creature` y su comportamiento a ese objeto. La FSM decide y actualiza; la presentación traduce acción y estado físico a sprite sin decidir movimiento. Trasladar la lógica útil de `CreatureState` y retirarlo cuando no tenga consumidores. Mantener el comportamiento de Walker, incluida percepción, reacción, muerte y portales.

**Salida:** una criatura JSON se crea, se mueve, colisiona, recibe ataques, se dibuja y se retira sin `Avatar` ni `EntityState`.

### 4. Jugador

Hacer que `PlayerInputController` controle un actor JSON. Transformar input en intención y trasladar movimiento, salto, doble salto, disparo, daño y tránsito por portales. La animación sigue la intención y la física; la salud permanece en el estado de la run. Retirar del flujo JSON las llamadas a `MainAvatarStateFactory`.

**Primer corte en curso:** un único actor de jugador en `RuntimeWorld` posee transformada, movimiento, colisión y presentación. `RuntimePlayerController` recibe `PlayerInput` y escribe intención; `RuntimePlayerMotor` aplica caminar, salto mantenido y un salto aéreo al volver a pulsar cerca de un apoyo definido por la room. `RuntimePhysicsSystem` integra el movimiento y resuelve terreno. `RuntimePlayerRenderer` elige `STAND`, `WALK`, `JUMP` o `FALL` tras la física, con el arte existente. La cámara ya sigue el actor. Teclado y `GamePad` alimentan el mismo input de movimiento y salto; el botón de acción ya llega al input, aunque el disparo no está conectado. El daño sigue pendiente. No se crea una segunda instancia de `MainAvatar` para el jugador JSON.

La navegación entre rooms ya usa la caja del actor JSON; una puerta enlazada y desbloqueada permite entrar hasta medio cuerpo, como antes. `RunDropService` usa la misma caja para recoger comida y pickups, y permite crear un pickup de depuración junto a Nyam. `RuntimePortalSystem` recibe los subpasos de `RuntimePhysicsSystem`, conserva el actor durante la entrada parcial y lo coloca completo al cruzar el centro. `RunRuntime` transfiere el mismo actor entre áreas después de actualizar ambas; el componente de movimiento cambia entonces su room. El impulso de salida conserva solo la velocidad perpendicular a la boca y la inercia se atenúa al tocar terreno. Esta migración compila, pero espera validación manual de cruces locales, cruces entre áreas y entrada invertida. `RunSurvivalService`, `RunCombatService` y `BubbleContactSystem` aún consumen `MainAvatar`; las siguientes iteraciones conectarán daño, disparo y el recorrido del proyectil hasta el impacto o la burbuja. Las clases TMX permanecen intactas. La percepción de Walker leerá después la caja del actor nuevo dentro de `RuntimeWorld`.

**Salida:** la room JSON se puede jugar sin `MainAvatar`.

### 5. Proyectiles y burbujas

Migrar el proyectil de disparo, vuelo, impacto y desaparición. Conservar la conversión de un beam fallido en burbuja y su interacción con terreno y portales. Después migrar las burbujas vacías, ambientales y llenas, con cautivos, contactos, agrupaciones, cadenas, attractors y expiración. Mantener explícita la propiedad del enemigo capturado y su restitución o retirada.

**Salida:** jugador, criatura, proyectil y burbuja JSON interactúan sin usar los estados ni cuerpos legacy de esos tipos.

### 6. Sistemas y mundo JSON

Conectar progresivamente el contenedor JSON a física, combate, portales, drops, persistencia de room, render y debug. `EntityWorld` es compartido con TMX: permanecerá intacto mientras el flujo JSON migra a su propio contenedor. Migrar pickups solo si su ciclo de vida o física lo requieren; no anticiparlo por simetría.

**Salida:** el área JSON actualiza y presenta sus residentes desde una única fuente de propiedad, sin colecciones paralelas indefinidas.

### 7. Creación y contenido

Crear una factoría propia del runtime JSON para construir los tipos ya migrados. Las definiciones de rooms y mundos contienen datos y enums de contenido; no referencias a clases legacy ni lógica de construcción. No cambiar el formato compilado por motivos internos si los datos actuales bastan.

**Salida:** la carga de una room JSON no necesita `EntityFactory` ni clases de entidad legacy para sus residentes migrados.

### 8. Integración y retirada

Comprobar conjuntamente jugador, criaturas, disparos, burbujas, portales, drops, cambio de área y persistencia en las rooms actuales. Retirar importaciones y puentes del runtime JSON cuando ya no tengan consumidores. Solo después evaluar la eliminación de código legacy que haya quedado realmente sin uso.

**Salida:** el flujo JSON es autosuficiente; TMX se conserva hasta que se decida retirar su campaña.

## Cómo avanzar y verificar

Trabajar en un paso cada vez y anotar qué dependencias JSON se eliminaron. Tras cada corte, ejecutar `git diff --check` y la compilación pertinente; la validación jugable la hará el usuario cuando requiera arrancar la aplicación. No crear ni cambiar tests salvo petición expresa. No hacer commits sin petición explícita en ese turno.

El siguiente trabajo es cerrar el contrato del paso 2 con sus entradas, salidas y reglas. El código de `Creature` será el primer caso de uso y la prueba de que el contrato tiene el tamaño adecuado.
