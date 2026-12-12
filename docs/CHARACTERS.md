# Nyam Nyam — Personajes jugables

Nyam, Gluty y Tfly comparten los controles de ataque, pero resuelven el alcance, el control de enemigos y la movilidad con habilidades propias. El [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) recoge las reglas de combate y de las burbujas. El [diseño histórico](LEGACY_GAME_DESIGN.md#playable-characters) describe sus versiones anteriores.

> Este documento recoge el diseño de personajes. El prototipo prueba a Nyam. Ya usa los seis stats acordados. El mínimo de salto al borde está implementado con un valor provisional pendiente de probar en juego. La integración vigente se describe en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Esquema común de ataque

- El botón de melee ataca al pulsar y repite según Cadence mientras se mantiene.
- El botón de activo ejecuta su habilidad al pulsar si está disponible. Ese uso tiene prioridad sobre el melee.
- Al usar el activo empiezan dos tiempos en paralelo. La recuperación bloquea el melee y su barra naranja se vacía durante la espera. El cooldown limita el siguiente uso del activo y su barra azul se llena hasta que está listo.
- El cooldown se conserva al cambiar de sala. Durante ambos tiempos el protagonista se puede mover. Si sigue manteniendo melee, el ataque se reanuda cuando está disponible.
- El activo puede ser un proyectil, una extensión del cuerpo u otro gesto propio del personaje. Los objetos que modifican el activo pueden alterar ese ataque o su efecto.

## Stats y valores iniciales

Los stats pueden cambiar durante una run. Los tiempos de referencia, los coeficientes, la geometría y los efectos del ataque son parámetros de diseño. Un stat compartido puede tener distinto peso según el ataque del personaje. Los valores numéricos de Gluty y Tfly se definirán al prototiparlos.

| Stat | Qué mide o modifica | Nyam | Gluty | Tfly |
| --- | --- | --- | --- | --- |
| `Damage` | Desgaste de referencia. Los ataques aplican su propio coeficiente. | **3**, mínimo **0,5** | Por definir | Por definir |
| `Range` | Alcance adicional. El activo y el melee tienen reglas propias. | **3**, mínimo **0** | Por definir | Por definir |
| `Cadence` | Ataques melee por segundo y cooldown del activo. | **0,8** | Por definir | Por definir |
| `Power` | Recuperación tras lanzar y velocidad de la ejecución a distancia. | **1**, mínimo **0,25** | Por definir | Por definir |
| `Speed` | Factor de velocidad horizontal. | **1**, entre **0,5 y 2** | Por definir | Por definir |
| `Luck` | Reduce o aumenta el instinto direccional de las criaturas. | **1**, entre **0 y 2** | Por definir | Por definir |

Los mínimos y máximos se aplican al valor efectivo antes de calcular sus efectos. La salud del protagonista tiene su propia escala de [dientes](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

En las consultas `sense` de las criaturas, Luck añade `0,10 × (1 − Luck)` a la probabilidad direccional. Luck **0** suma **10 puntos porcentuales**, Luck **1** es neutro y Luck **2** resta **10 puntos porcentuales**. Se suma al modificador de mood y el resultado se limita a 0–1. Si Nyam no está en la dirección consultada, la probabilidad sigue siendo cero. Este efecto no cambia las probabilidades de drops.

## Nyam

Nyam muerde de cerca y dispara un Beam como activo inicial. Puede crear burbujas para apoyarse y rebotar, o capturar a una criatura y acercarse para morder su burbuja. La sacudida de morros indica la recuperación tras el lanzamiento.

### Mordisco

El impacto se comprueba una sola vez por mordisco. El área tiene una base ancha en la cara delantera del cuerpo y un frente redondeado. La altura acompaña la postura de Nyam. El ataque aplica `Damage × 1` tanto a una criatura libre como al cautivo de una burbuja que reviente con el mordisco.

- **Intervalo entre mordiscos** = `1 ÷ Cadence` segundos. Nyam empieza con **1,25 s**. La cadencia del mordisco no tiene un techo adicional.
- **Alcance frontal** = `0,75 × (1 + (Range − 3) ÷ (Range + 9))` tiles, medido desde el borde del cuerpo. Son **0,75 tiles** al empezar, **0,5** en el mínimo y un alcance que se aproxima a **1,5 tiles** con valores extremos.

### Activo: Beam

Nyam dispara el Beam en la dirección hacia la que mira al pulsar. Cada uso tiene el alcance y el efecto completos.

| Magnitud | Regla | Con los stats iniciales |
| --- | --- | --- |
| Cooldown del activo | `0,12 + 3,88 ÷ ∛Cadence` segundos | **4,30 s** |
| Alcance desde el origen del Beam | `1 + Range` tiles | **4 tiles** |
| Desgaste si la captura falla | `Damage` | **3** |
| Velocidad del Beam | `7 × (1 + 0,2 × (Power − 1))` tiles/s | **7 tiles/s** |
| Recuperación del mordisco | `1,5 ÷ (1 + 0,3 × Power)` segundos | **1,15 s** |

En el mínimo de Power, el Beam viaja a **5,95 tiles/s** y la recuperación del mordisco dura **1,40 s**. El Beam intenta capturar al acertar y conserva la resistencia si lo consigue. Si el objetivo es inmune o la captura falla, se aplica desgaste. Si alcanza su límite o topa con terreno, se convierte en burbuja vacía.

### Movimiento

La velocidad horizontal solicitada en suelo y aire es `3,5 × Speed` tiles/s. Agachado, Nyam usa la mitad. Con los stats iniciales son **3,5 tiles/s** en marcha y **1,75 tiles/s** agachado.

Un salto voluntario desde un apoyo hacia un borde detectado cuenta con un mínimo de velocidad horizontal para poder cruzar un hueco de **3 tiles a la misma altura**. Se detecta en el despegue y se mantiene mientras se conserva la dirección del salto. Soltar o invertir la dirección devuelve el control normal. Caminar fuera del borde conserva la caída normal. Falta calibrar el mínimo con la geometría y las colisiones reales.

En suelo, Nyam tarda 85 ms en llegar desde reposo a la velocidad solicitada y 40 ms en frenar desde esa velocidad. Al invertir, primero frena hasta cero y luego acelera en el otro sentido. Son valores provisionales para probar el ajuste de distancia en combate. En el aire, la velocidad de movimiento responde directamente al control.

## Gluty

El activo propuesto de Gluty es un lengüetazo. La lengua sale del cuerpo de Gluty y la retracción comunica la recuperación. Al usarlo, la propuesta es aturdir brevemente al acertar a una criatura o engancharse a un borde para impulsarse hacia él. Eso le daría una forma propia de cruzar huecos.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, el alcance, la regla de enganche y la forma de rematar burbujas quedan por definir.

## Tfly

El activo propuesto de Tfly es un aleteo que aplica un pequeño empujón al enemigo. La recuperación se puede representar con giros de mareo. Su rasgo de movilidad es un **doble salto libre** que le permite ganar tiempo en el aire. Falta definir cómo convive con el rebote común en cantos y plataformas.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, la forma del aleteo y el remate de burbujas quedan por definir.
