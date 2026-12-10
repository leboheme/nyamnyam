# Nyam Nyam — Personajes jugables

Nyam, Gluty y Tfly comparten los controles de ataque, pero resuelven el alcance, el control de enemigos y la movilidad con habilidades propias. El [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) recoge las reglas de combate y de las burbujas. El [diseño histórico](LEGACY_GAME_DESIGN.md#playable-characters) describe sus versiones anteriores.

> Este documento recoge el diseño de personajes. El prototipo prueba a Nyam. Ya usa los cinco stats acordados. El mínimo de salto al borde está implementado con un valor provisional pendiente de probar en juego. La integración vigente se describe en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Esquema común de ataque

- El botón de melee ataca al pulsar y repite según Cadence mientras se mantiene.
- El botón de activo carga el ataque a distancia y tiene prioridad sobre el melee. Soltar tras el tiempo mínimo ejecuta el ataque cargado. La proporción de barra llena va de 0 a 1 y el efecto especial se habilita con la barra llena.
- Tras lanzar, el protagonista puede moverse mientras se recupera. Ambos ataques quedan bloqueados hasta que termine la recuperación. La misma barra que muestra la carga se vacía durante la espera. Cada personaje puede representar el esfuerzo con su propia animación. Si el jugador sigue manteniendo melee, el ataque se reanuda cuando está disponible.
- El ataque cargado puede ser un proyectil, una extensión del cuerpo u otro gesto propio del personaje. Su ciclo se define en cada kit.

## Stats y valores iniciales

Los stats pueden cambiar durante una run. Los tiempos de referencia, los coeficientes, la geometría y los efectos del ataque son parámetros de diseño. Un stat compartido puede tener distinto peso según el ataque del personaje. Los valores numéricos de Gluty y Tfly se definirán al prototiparlos.

| Stat | Qué mide o modifica | Nyam | Gluty | Tfly |
| --- | --- | --- | --- | --- |
| `Damage` | Desgaste de referencia. Los ataques aplican su propio coeficiente. | **3**, mínimo **0,5** | Por definir | Por definir |
| `Range` | Alcance adicional. El ataque cargado y el melee tienen reglas propias. | **3**, mínimo **0** | Por definir | Por definir |
| `Cadence` | Ataques melee por segundo y capacidad de la barra de carga. | **0,8** | Por definir | Por definir |
| `Power` | Recuperación tras lanzar y velocidad de la ejecución a distancia. | **1**, mínimo **0,25** | Por definir | Por definir |
| `Speed` | Factor de velocidad horizontal. | **1**, entre **0,5 y 2** | Por definir | Por definir |
| `Luck` | TODO. Se definirá cuando exista una tirada concreta que pueda modificar. | Pendiente | Pendiente | Pendiente |

Los mínimos y máximos se aplican al valor efectivo antes de calcular sus efectos. La salud del protagonista tiene su propia escala de [dientes](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

## Nyam

Nyam muerde de cerca y carga un Beam en la boca. Puede crear burbujas para apoyarse y rebotar. A carga máxima puede capturar a una criatura y acercarse para morder su burbuja. La sacudida de morros indica la recuperación tras el lanzamiento.

### Mordisco

El impacto se comprueba una sola vez por mordisco. El área tiene una base ancha en la cara delantera del cuerpo y un frente redondeado. La altura acompaña la postura de Nyam. El ataque aplica `Damage × 1` tanto a una criatura libre como al cautivo de una burbuja que reviente con el mordisco.

- **Intervalo entre mordiscos** = `1 ÷ Cadence` segundos. Nyam empieza con **1,25 s**. La cadencia del mordisco no tiene un techo adicional.
- **Alcance frontal** = `0,75 × (1 + (Range − 3) ÷ (Range + 9))` tiles, medido desde el borde del cuerpo. Son **0,75 tiles** al empezar, **0,5** en el mínimo y un alcance que se aproxima a **1,5 tiles** con valores extremos.

### Carga y Beam

El Beam requiere mantener su botón al menos **0,12 s** y se lanza en la dirección hacia la que mira Nyam al soltar. Tras ese umbral, la barra acumula una unidad por segundo. La referencia común es **4 s desde la pulsación a Cadence 1**. La capacidad de llenado se divide por la raíz cúbica de Cadence.

| Magnitud | Regla | Con los stats iniciales |
| --- | --- | --- |
| Tiempo hasta carga máxima | `0,12 + 3,88 ÷ ∛Cadence` segundos | **4,30 s** |
| Alcance desde el origen del Beam | `1 + Range × carga` tiles | **2,5 tiles** a media carga y **4** a carga máxima |
| Desgaste al acertar | `Damage × (0,5 + 0,5 × carga)` | De **1,5** a **3** |
| Velocidad del Beam | `7 × (1 + 0,2 × (Power − 1))` tiles/s | **7 tiles/s** |
| Recuperación tras soltar | `1,5 × carga ÷ (1 + 0,3 × Power)` segundos | **0,58 s** a media carga y **1,15 s** a carga máxima |

En la tabla, `carga` es la proporción de barra llena. Range modifica el alcance al soltar. Cadence determina el tiempo de llenado. En el mínimo de Power, el Beam viaja a **5,95 tiles/s** y la recuperación a carga máxima dura **1,40 s**.

A carga máxima el Beam intenta capturar al acertar. Una captura exitosa conserva la resistencia del enemigo. Si el objetivo es inmune o la captura falla, se aplica el desgaste del impacto. Si el Beam alcanza su límite o topa con terreno, se convierte en burbuja vacía.

### Movimiento

La velocidad horizontal en suelo y aire es `3,5 × Speed` tiles/s. Agachado, Nyam usa la mitad. Con los stats iniciales son **3,5 tiles/s** en marcha y **1,75 tiles/s** agachado.

Un salto voluntario desde un apoyo hacia un borde detectado cuenta con un mínimo de velocidad horizontal para poder cruzar un hueco de **3 tiles a la misma altura**. Se detecta en el despegue y se mantiene mientras se conserva la dirección del salto. Soltar o invertir la dirección devuelve el control normal. Caminar fuera del borde conserva la caída normal. Falta calibrar el mínimo con la geometría y las colisiones reales.

Queda para otra iteración revisar la aceleración al arrancar, frenar y girar.

## Gluty

El ataque cargado de Gluty es un lengüetazo. La lengua sale del cuerpo de Gluty y la retracción comunica la recuperación. A carga máxima, la propuesta es aturdir brevemente al acertar a una criatura o engancharse a un borde para impulsarse hacia él. Eso le daría una forma propia de cruzar huecos.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, el alcance, la regla de enganche y la forma de rematar burbujas quedan por definir.

## Tfly

El ataque cargado de Tfly es un aleteo. A carga máxima, la propuesta es que aplique un pequeño empujón al enemigo. La recuperación se puede representar con giros de mareo. Su rasgo de movilidad es un **doble salto libre** que le permite ganar tiempo en el aire. Falta definir cómo convive con el rebote común en cantos y plataformas.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, la forma del aleteo y el remate de burbujas quedan por definir.
