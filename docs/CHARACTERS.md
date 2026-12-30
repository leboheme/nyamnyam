# Nyam Nyam — Personajes jugables

Nyam, Gluty y Tfly comparten los controles de ataque, pero resuelven el alcance, el control de enemigos y la movilidad con habilidades propias. El [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) recoge las reglas de combate y de las burbujas. El [diseño histórico](LEGACY_GAME_DESIGN.md#playable-characters) describe sus versiones anteriores.

> Este documento recoge el diseño de personajes. El prototipo prueba a Nyam. El mínimo de salto al borde está implementado con un valor provisional pendiente de probar en juego. La integración vigente se describe en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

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
| `Range` | Alcance adicional. El activo y el melee tienen reglas propias. | **2,2**, mínimo **0** | Por definir | Por definir |
| `Cadence` | Ataques melee por segundo y cooldown del activo. | **1,2** | Por definir | Por definir |
| `Power` | Recuperación tras lanzar y velocidad de la ejecución a distancia. | **1**, mínimo **0,25** | Por definir | Por definir |
| `Speed` | Velocidad horizontal adicional en m/s. | **0,8**, entre **0 y 2,7** | Por definir | Por definir |
| `Luck` | Modifica las tiradas de instinto de las criaturas. | **1**, entre **0 y 2** | Por definir | Por definir |
| `Size` | Multiplicador del tamaño del ataque. | **1**, entre **0,4 y 3** | Por definir | Por definir |

Los mínimos y máximos se aplican al valor efectivo antes de calcular sus efectos. La salud del protagonista tiene su propia escala de [dientes](GAME_DESIGN.md#p7c--supervivencia-cuatro-dientes).

En las tiradas de instinto, Luck añade `0,10 × (1 − Luck)` a la probabilidad del resultado desfavorable para Nyam. Luck **0** suma **10 puntos porcentuales**, Luck **1** es neutro y Luck **2** resta **10 puntos porcentuales**. Se suma al modificador de enfado y el resultado se limita a 0–1. Este efecto no cambia las probabilidades de drops.

## Nyam

### Ataque principal

Nyam dispara el Beam en una de ocho direcciones, independientemente de su movimiento. Mantener el control repite el disparo; la velocidad y el alcance son iguales en las diagonales.

| Magnitud | Regla | Con los stats iniciales |
| --- | --- | --- |
| Intervalo entre disparos | `1 ÷ Cadence` segundos | **≈ 0,83 s** |
| Alcance desde el origen | `2 + Range` m | **4,2 m** |
| Desgaste por impacto | `Damage` | **3** |
| Velocidad | `7 × (1 + 0,2 × (Power − 1))` m/s | **7 m/s** |
| Tamaño | Tamaño base del Beam × `Size`, tanto visual como físico | **× 1** |

Consulta el [ciclo básico de combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) para las reglas de captura.

### Movimiento

La velocidad horizontal solicitada en suelo y aire es `3 + Speed` m/s. Va de **3 a 5,7 m/s** y Nyam empieza con **3,8 m/s**. Agachado, usa la mitad y empieza con **1,9 m/s**.

En una prueba anterior, con el salto normal de 2,1 m, la velocidad base de **3 m/s** permitió cruzar un hueco de **3 m a la misma altura** con `Speed = 0`. Esta observación queda pendiente de revisar con la [altura de salto actual](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional).

En suelo, Nyam tarda 85 ms en llegar desde reposo a la velocidad solicitada y 40 ms en frenar desde esa velocidad. Al invertir, primero frena hasta cero y luego acelera en el otro sentido. Son valores provisionales para probar el ajuste de distancia en combate. En el aire, la velocidad de movimiento responde directamente al control.

## Gluty

El activo propuesto de Gluty es un lengüetazo. La lengua sale del cuerpo de Gluty y la retracción comunica la recuperación. Al usarlo, la propuesta es aturdir brevemente al acertar a una criatura o engancharse a un borde para impulsarse hacia él. Eso le daría una forma propia de cruzar huecos.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, el alcance, la regla de enganche y la forma de rematar burbujas quedan por definir.

## Tfly

El activo propuesto de Tfly es un aleteo que aplica un pequeño empujón al enemigo. La recuperación se puede representar con giros de mareo. Su rasgo de movilidad es un **doble salto libre** que le permite ganar tiempo en el aire. Falta definir cómo convive con el rebote común en cantos y plataformas.

El ataque corto sigue el esquema melee común. Su presentación, los stats iniciales, la forma del aleteo y el remate de burbujas quedan por definir.
