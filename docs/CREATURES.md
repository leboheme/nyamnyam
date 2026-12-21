# Nyam Nyam — Familias de criaturas

La referencia de *The Binding of Isaac* (TBOI) es cómo se reconocen familias como las arañas, los Gapers o los Mulligans. En Nyam Nyam, cada familia comparte una anatomía reconocible, una forma de moverse y ciertas capacidades. Sus subespecies pueden variar el ritmo, el ataque o la reacción a Nyam. La silueta y el movimiento ayudan a anticipar por dónde puede llegar una criatura. Sus gestos y rasgos particulares indican cómo amenaza.

Los enemigos del [legacy](LEGACY_GAME_DESIGN.md#enemies) sirven como punto de partida para reinventar familias. El comportamiento histórico se conserva en ese documento y en la rama `master`.

## Criterios de diseño

Las criaturas comunes usan patrones breves, repetitivos y fáciles de reconocer. La dificultad se construye combinando poblaciones y geometría. Cada familia tiene una locomoción y una amenaza características; las variantes pueden cambiar el ritmo, el ataque o una reacción. Para definir una especie, basta con concretar su apariencia, movimiento, condiciones de ataque, reacciones especiales y valores de resistencia, velocidad y daño.

Un salto cíclico o una embestida con salto son patrones de movimiento. La decisión de cruzar un hueco, buscar otra altura o planificar una ruta terrestre queda reservada principalmente a Tenants y bosses, que pueden tener movilidad y comportamiento más elaborados. Las moscas perseguidoras tendrán una navegación aérea básica compartida para rodear obstáculos.

## Familias

La tabla recoge el diseño acordado para las versiones base y las variantes propuestas. La sección de implementación indica cuáles están disponibles en juego y las diferencias pendientes.

| Familia | Comportamiento base | Variantes y notas |
| --- | --- | --- |
| **Boofs** | Caminan con pausas, giran ante paredes y bordes, persiguen horizontalmente mientras ven a Nyam y dañan por contacto. Retoman la patrulla al perderlo de vista. | Boof con gafas con más alcance visual y Boof cabezón con memoria de la última posición. |
| **Walkers** | Pequeños caminantes con patrulla y daño por contacto. El base huye al recibir daño y puede caer por los bordes durante el pánico. | Respondón que avisa y carga hacia el atacante; explosivo que avisa, carga y detona al contacto o al morir. |
| **Hoppers** | Patrullan y giran ante paredes y bordes. Al detectar a Nyam cerca, avisan, embisten con un salto hacia delante y se recuperan al aterrizar. | Pendiente adaptar la versión existente, retirando la persecución continua y el salto de huecos durante la patrulla. |
| **Banquis** | Saltan hacia delante repetidamente, con una pausa breve tras aterrizar. Giran ante paredes, pueden caer a plataformas inferiores y dañan por contacto. | Altura, distancia y frecuencia de salto. |
| **Folls** | Alternan marcha y pausa, avisan y disparan horizontalmente hacia donde miran antes de reanudar la marcha. Disparo periódico y detenido por el terreno. | Puede existir una variante que se oriente hacia Nyam antes de disparar. |
| **Litos** | Estacionarios, avisan y lanzan periódicamente un proyectil en parábola fija hacia donde miran. El terreno detiene el proyectil. | Variantes móviles, disparos múltiples o hacia ambos lados. |
| **Mbers** | Hongos que recorren el marco superior de la sala boca abajo, giran ante paredes o fin de apoyo, se detienen periódicamente y dejan caer una gota tóxica vertical. | Una variante podría seguir horizontalmente a Nyam. |
| **Rinos** | Planta espinosa adherida a un lateral de la sala. Dispara pequeñas púas horizontalmente hacia su interior a un ritmo fijo; los proyectiles chocan con el terreno. | Variantes móviles y de techo que disparen hacia abajo. |
| **Phants** | Fantasmas que vuelan en diagonal a velocidad constante, rebotan en el perímetro de la sala, atraviesan obstáculos interiores y dañan por contacto. | Se pueden variar velocidad, dirección inicial y tamaño. |
| **Moscas y mosquitos** | Mosca negra suspendida, quieta e inofensiva, que cuenta para resolver la sala. Mosca roja que vuela continuamente hacia Nyam, respetando obstáculos, y daña por contacto. | Mosquito que alterna pausas y ráfagas hacia la posición objetivo al iniciar cada ráfaga. |

### Navegación aérea

Las moscas rojas y los futuros voladores que necesiten rodear obstáculos podrán usar un grafo básico precalculado a partir de los espacios transitables de la cuadrícula. Se buscará una ruta cuando el camino directo esté bloqueado, teniendo en cuenta el tamaño de la criatura. El grafo deberá reflejar los cambios de colisión de los paneles destruibles. Empezaremos con las moscas negras y rojas; los mosquitos llegarán después. Queda por definir y validar el contrato técnico de la navegación cuando se implemente la familia.

### Captura de criaturas adheridas

Mbers y Rinos comparten una excepción prevista al ciclo de captura. Al agotarse su resistencia, la parte viva queda en la burbuja y el micelio o las raíces permanecen inactivos en su anclaje original. Rematar la captura mata definitivamente a la criatura original. Si caduca, desaparece el contenido de la burbuja y la criatura rebrota en su anclaje con la recuperación de resistencia y el enfado del ciclo general. La raíz y el contenido de la burbuja representan una sola criatura a efectos del encuentro y de la recompensa. La regeneración puede mostrarse con una animación de rebrote. Esta mecánica queda pendiente de implementación.

## Criaturas implementadas

Walkers, Hoppers y Boofs son el punto de partida del bestiario. Las demás familias de la tabla quedan como líneas de diseño. Las reglas generales de daño y captura pertenecen al [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

La marcha en suelo de las criaturas actuales usa 180 ms para alcanzar su velocidad de marcha desde parado y 40 ms para frenar desde esa velocidad. Al invertir el rumbo, primero frenan y luego aceleran. El ajuste se aplica al merodeo, la persecución y la frenada al entrar en la pausa de Boof.

| Enemigo | Comportamiento y personalidad |
| --- | --- |
| **Walker** | Camina a ráfagas, se para un instante para mirar al otro lado y se gira ante paredes y bordes. Al recibir un impacto, huye del origen durante 2,25 s, rebota contra paredes y se deja caer por los bordes. |
| **Walker respondón** | Comparte el merodeo. Al recibir un impacto, se orienta hacia el atacante y avisa durante 0,15 s. Luego carga mordiendo durante un máximo de 0,65 s y se recupera durante 0,4 s. |
| **Walker explosivo** | Comparte el merodeo. Al recibir un impacto, avisa durante 0,15 s en la dirección del atacante. Luego carga durante un máximo de 0,75 s. Si toca a Nyam durante la carga, explota al instante. Si sobrevive, se recupera durante 0,4 s. |
| **Hopper** | Merodea de lado a lado y se acerca si ve a Nyam dentro de 5 m. En ambos casos puede cruzar un hueco de un metro con un salto bajo. Si puede aterrizar, hace un sorteo al llegar al borde: parte del 30 %, suma 20 puntos si ve a Nyam y suma la probabilidad direccional de su mood y del Luck de Nyam (con Luck 1: 15 puntos neutral, 30 enfadado, 0 asustado) si Nyam está hacia ese lado. Si descarta el salto, se gira. Si ve a Nyam en el mismo tramo de plataforma y hay menos de 1,5 m entre sus cuerpos en horizontal, avisa durante 0,4 s y embiste durante un máximo de 0,45 s. Conserva el rumbo de la embestida aunque pierda el suelo. Después se recupera durante 0,6 s. |
| **Boof** | Alterna marcha y pausa, gira ante paredes y bordes y persigue horizontalmente mientras ve a Nyam. Pierde la persecución al dejar de verlo y retoma la patrulla. Tiene 9 de resistencia y quita medio diente por contacto. |

Boof, Hopper y todos los Walkers infligen medio diente por contacto corporal. Las cargas del respondón y del Hopper usan el cuerpo de la criatura. El Walker explosivo detona al contactar durante su carga. El Dummy es seguro al tacto.

Los Walker reaccionan a los golpes y al desgaste que los deja libres. Los disparos sucesivos siguen desgastando sin reiniciar la huida ni la secuencia de aviso, carga y recuperación. El aviso aparece sobre la criatura en amarillo para el mordisco y en rojo para el estallido. Los Walkers fijan el rumbo al empezar el aviso. Sus cargas terminan al agotar su tiempo, encontrar una pared o perder el suelo al salir por un borde. El Walker explosivo también explota al agotar la resistencia. El estallido daña a Nyam, cubre un radio de 0,75 m y alcanza a cada objetivo con una zona vulnerable dentro del radio, incluso si hay terreno de por medio. La derrota por el estallido sigue el cierre normal de la sala.

Walker base y Hopper tienen 6 de resistencia. Walker respondón y Walker explosivo tienen 12. Walker base cuenta como enemigo a efectos del cierre de sala aunque huya de Nyam.

El Dummy de práctica recibe desgaste y muestra el mismo destello y vibración que las demás criaturas. Al ser derrotado sale despedido y reaparece un Dummy nuevo en su punto de aparición original, con sus 12 de resistencia y su orientación inicial. Su derrota no genera recompensas.


### Boof — estado del prototipo

Boof alterna marchas de 1,5 a 3,5 s con pausas de 0,5 a 1 s. Gira al iniciar una pausa, bien porque termina su marcha o porque encuentra una pared o un borde. Busca a Nyam en un campo frontal de 10 m de profundidad y 8° a cada lado de la horizontal. Si lo ve, pasa de 1,72 m/s en marcha a 2,15 m/s en persecución. Desde la velocidad de marcha tarda 180 ms en alcanzar la de persecución. Si pierde de vista a Nyam, vuelve inmediatamente a la patrulla. Si encuentra un límite de su plataforma, gira y pausa.

Los impactos de desgaste conservan el comportamiento activo. Su locomoción se limita a marchar sobre apoyos; las caídas físicas involuntarias siguen siendo posibles. Las maniobras deliberadas de salto de huecos, subida y bajada de plataformas que se probaron en la versión anterior quedan disponibles como capacidades compartidas para Tenants y otras criaturas avanzadas. La memoria de persecución queda como posible rasgo del Boof cabezón.

La sala `boofs` sirve para comprobar el nuevo comportamiento según la [guía de validación](PROTOTYPE.md#combate-burbujas-y-derrota). La apariencia bípeda azul de Boof recupera los rasgos del original y se adapta a la escala de Nyam según la [guía de arte](ART_GUIDE.md#criaturas-redondas-en-aseprite).

### Muñeco de prácticas

Tiene 12 de resistencia y parpadea al recibir impactos. Sale de la burbuja con la resistencia completa para poder repetir la prueba y sigue la regla general de enfado al escapar.
