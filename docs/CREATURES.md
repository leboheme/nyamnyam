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
| **Boofs** | Caminan con pausas, giran ante paredes y bordes, persiguen a Nyam en su tramo de plataforma y dañan por contacto. Retoman la patrulla cuando sale de la franja de detección. | Boof con gafas con más alcance visual y Boof cabezón con memoria de la última posición. |
| **Walkers** | Pequeños caminantes con patrulla y daño por contacto. El base huye al recibir daño y puede caer por los bordes durante el pánico. | Respondón que avisa y carga hacia el atacante; explosivo que avisa, carga y detona al contacto o al morir. |
| **Hoppers** | Patrullan y giran ante paredes y bordes. Al detectar a Nyam cerca, avisan, embisten con un salto hacia delante y se recuperan al aterrizar. | Depredador ciego con orejas y garras de topo. El salto es su ataque característico. |
| **Banquis** | Saltan hacia delante repetidamente, con una pausa breve tras aterrizar. Giran ante paredes, pueden caer a plataformas inferiores y dañan por contacto. | Altura, distancia y frecuencia de salto. |
| **Folls** | Bots trabajadores del parque que conservan las rutinas de mantenimiento tras quedar abandonados y funcionar de manera errática. Alternan marcha y pausa, avisan y disparan horizontalmente hacia donde miran antes de reanudar la marcha. | Modelos de distintas formas con una pantalla facial común que muestra expresiones digitales. El modelo base de limpieza tiene una rueda, un cepillo y un emisor en el pecho que originalmente rociaba agua con jabón. |
| **Litos** | Estacionarios, avisan y lanzan periódicamente un proyectil en parábola fija hacia donde miran. El terreno detiene el proyectil. | Variantes móviles, disparos múltiples o hacia ambos lados. |
| **Mbers** | Hongos que recorren el marco superior de la sala boca abajo, giran ante paredes o fin de apoyo, se detienen periódicamente y dejan caer una gota tóxica vertical. | Una variante podría seguir horizontalmente a Nyam. |
| **Rinos** | Planta espinosa adherida a un lateral de la sala. Dispara pequeñas púas horizontalmente hacia su interior a un ritmo fijo; los proyectiles chocan con el terreno. | Variantes móviles y de techo que disparen hacia abajo. |
| **Phants** | Fantasmas que vuelan en diagonal a velocidad constante, rebotan en el perímetro de la sala, atraviesan obstáculos interiores y dañan por contacto. | Se pueden variar velocidad, dirección inicial y tamaño. |
| **Moscas y mosquitos** | Mosca negra suspendida e inofensiva, que se aparta de sus hermanas y cuenta para resolver la sala. Mosca verde que vuela continuamente hacia Nyam, respetando obstáculos, y daña por contacto. | Mosquito rojo que forma un enjambre alrededor de una líder; las seguidoras se lanzan en ráfagas cuando Nyam está cerca por el grafo. |

### Navegación aérea

Las moscas negras, las verdes y la líder roja pueden atravesar cualquier tile salvo las `SOLID`. Las verdes y la líder roja usan un grafo precalculado con esa misma regla. Avanzan hacia un punto estable de cada tile, con margen para su cuerpo, y eligen el siguiente paso al entrar en ella. Cuando Nyam sale del grafo, siguen hacia su última posición válida. Las verdes recuperan una posición libre si aparecen o caen fuera del grafo, se apartan de las hermanas próximas y suavizan la aproximación final para distribuirse alrededor del objetivo. El grafo se recalcula al cambiar la revisión de colisión de la sala.

Hay un único enjambre rojo por room. La primera mosca disponible por orden de incorporación asume el liderazgo y lo conserva hasta quedar atrapada o derrotada. La líder persigue a Nyam por el grafo y respeta el terreno, incluso cuando queda sola. Las demás vuelan hacia puestos móviles alrededor de ella desde su aparición, describiendo una órbita común e ignorando el terreno interior; conservan los límites de la sala. Los puestos se reservan durante la captura. Al perder la líder, la roja disponible más antigua toma el relevo; si está dentro del terreno, recupera una posición libre antes de navegar. Si todas quedan atrapadas, no hay líder ni actor central adicional. La primera liberada asume el liderazgo y las siguientes regresan volando a sus puestos sin buscar rutas individuales.

Las rojas no tienen aviso ni carga: mantienen la persecución de la líder y la órbita de las seguidoras. La líder y las seguidoras siguen siendo atrapables y hacen daño por contacto.

### Captura de criaturas adheridas

Mbers y Rinos comparten una excepción prevista al ciclo de captura. Al agotarse su resistencia, la parte viva queda en la burbuja y el micelio o las raíces permanecen inactivos en su anclaje original. Rematar la captura mata definitivamente a la criatura original. Si caduca, desaparece el contenido de la burbuja y la criatura rebrota en su anclaje con la recuperación de resistencia y el enfado del ciclo general. La raíz y el contenido de la burbuja representan una sola criatura a efectos del encuentro y de la recompensa. La regeneración puede mostrarse con una animación de rebrote. Esta mecánica queda pendiente de implementación.

## Criaturas implementadas

Walkers, Hoppers, Boofs, Banquis, Folls y la familia de moscas son el punto de partida del bestiario. Las demás familias de la tabla quedan como líneas de diseño. Las reglas generales de daño y captura pertenecen al [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

La marcha en suelo de las criaturas actuales usa 180 ms para alcanzar su velocidad de marcha desde parado y 40 ms para frenar desde esa velocidad. Al invertir el rumbo, primero frenan y luego aceleran. El ajuste se aplica al merodeo, la persecución y la frenada al entrar en la pausa de Boof.

| Enemigo | Comportamiento y personalidad |
| --- | --- |
| **Walker** | Camina tranquilamente a ráfagas, se para un instante para mirar al otro lado y se gira ante paredes y bordes. Al recibir un impacto, huye del origen durante 2,25 s, rebota contra paredes y se deja caer por los bordes. |
| **Walker respondón** | Comparte el merodeo. Al recibir un impacto, se orienta hacia el atacante y avisa durante 0,15 s. Luego carga mordiendo durante un máximo de 0,65 s y se recupera durante 0,4 s. |
| **Walker explosivo** | Comparte el merodeo. Al recibir un impacto, avisa durante 0,15 s en la dirección del atacante. Luego carga durante un máximo de 0,75 s. Si toca a Nyam durante la carga, explota al instante. Si sobrevive, se recupera durante 0,4 s. |
| **Hopper** | Patrulla de lado a lado a 1,56 m/s y gira ante paredes y bordes. Si detecta a Nyam por delante o por detrás en el mismo tramo de plataforma y hay menos de 1,5 m entre sus cuerpos en horizontal, se orienta hacia él y mueve las orejas durante el aviso de 0,4 s y salta hacia delante a 5,86 m/s, con impulso vertical de 6,25 m/s. Conserva el rumbo durante el salto y se recupera durante 0,6 s al aterrizar. |
| **Mosca negra** | Permanece suspendida e inofensiva. Solo se mueve para apartarse de otras moscas. Cuenta como enemigo al resolver la sala. |
| **Mosca verde** | Vuela hacia Nyam a 0,78 m/s. Usa la navegación aérea para rodear obstáculos y hace medio diente de daño por contacto. |
| **Mosquito rojo** | Forma un [enjambre con líder](#navegación-aérea). La líder persigue a 0,94 m/s; las demás vuelan hasta 2,81 m/s hacia una órbita de 0,5 m de radio que gira a 2,25 rad/s, atravesando el terreno interior. No avisa ni carga. Hace medio diente de daño por contacto. Valores provisionales. |
| **Foll** | Camina a 1,72 m/s durante 1,5–3,5 s, girando ante paredes y bordes. Se detiene y avisa durante 0,5 s, dispara una bola de saliva espumosa horizontal a 5,47 m/s hacia donde mira y se recupera durante 0,3 s. El terreno detiene el proyectil. Tiene 9 de resistencia y quita medio diente por contacto o disparo. Valores provisionales. |
| **Banqui** | Salta hacia delante a 2,34 m/s con impulso vertical de 7,5 m/s, gira ante paredes durante el salto y espera 0,25 s tras aterrizar. Puede caer a plataformas inferiores. Tiene 6 de resistencia y quita medio diente por contacto. Los valores son provisionales. |
| **Boof** | Alterna marcha y pausa, gira ante paredes y bordes y persigue a Nyam en su tramo de plataforma. Al perderlo retoma la patrulla. Tiene 9 de resistencia y quita medio diente por contacto. |

Los valores de daño de esta sección corresponden al estado neutral. Véase el [multiplicador de enfado](GAME_DESIGN.md#p7a--ciclo-básico-de-combate). Boof, Hopper, Banqui, Foll y todos los Walkers infligen medio diente por contacto corporal. La embestida del respondón y el salto de ataque de Hopper usan el cuerpo de la criatura. El Walker explosivo detona al contactar durante su carga. La mosca verde y el mosquito rojo también infligen medio diente por contacto. La mosca negra y el Dummy son seguros al tacto. Las tres moscas tienen 3 de resistencia; los parámetros de vuelo y resistencia son provisionales.

Un Walker que corre en pánico o en plena carga contagia la alarma por contacto a otro Walker en patrulla que esté receptivo. La variante base entra en pánico y las variantes respondona y explosiva dan su aviso antes de cargar. Al recibir la alarma se decide una vez el rumbo. La probabilidad base de correr hacia Nyam es del 20 % para el Walker base, del 70 % para el respondón y del 80 % para el explosivo. El [enfado](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y la [suerte de Nyam](CHARACTERS.md#stats-y-valores-iniciales) modifican esa probabilidad. En caso de fallo corre en dirección opuesta. Si Nyam está inactivo o alineado verticalmente, conserva su orientación. Cada Walker empieza receptivo. Tras una alarma, debe patrullar durante 3 s antes de volver a asustarse por contagio. Durante ese tiempo sigue reaccionando a los impactos directos.

Los Walkers patrullan a 1,17 m/s y alcanzan 4,69 m/s al huir o cargar. Al caer por un borde durante la carrera siguen avanzando a la mitad de esa velocidad hasta aterrizar. El paso tranquilo contrasta con la carrera rápida, acompañada por pequeñas nubes de polvo. Los Walker reaccionan a los golpes y al desgaste que los deja libres. Los disparos sucesivos siguen desgastando sin reiniciar la huida ni la secuencia de aviso, carga y recuperación. El respondón prepara la embestida tensando su cuerpo y el explosivo muestra la bolsa amarilla agitada con gotas y humo durante el aviso y la carga. Los Walkers fijan el rumbo al empezar el aviso. Sus cargas terminan al agotar su tiempo, encontrar una pared, chocar con una lata o aterrizar después de caer por un borde. Al chocar con la lata pasan a recuperación. El Walker explosivo también explota al agotar la resistencia. El estallido tiene potencia 12, cubre un radio de 0,75 m y alcanza a cada objetivo con una zona vulnerable dentro del radio, incluso si hay terreno de por medio. La derrota por el estallido sigue el cierre normal de la sala.

El movimiento de orejas de Hopper anticipa el salto. Hopper y Boof comparten la [detección por plataforma](GAME_DESIGN.md#percepción-y-búsqueda).

Todos los Walkers tienen 5 de resistencia y Hopper tiene 6. Walker base cuenta como enemigo a efectos del cierre de sala aunque huya de Nyam.

El Dummy de práctica patrulla y da la vuelta al llegar a una pared o al borde de una plataforma. Si no tiene paso en ninguno de los dos sentidos, se queda quieto. Recibe desgaste y muestra el mismo destello y vibración que las demás criaturas. Al ser derrotado sale despedido y reaparece un Dummy nuevo en su punto de aparición original, con sus 12 de resistencia y su orientación inicial. Su derrota no genera recompensas.


### Boof — estado del prototipo

Boof alterna marchas de 1,5 a 3,5 s con pausas de 0,5 a 1 s. Gira al iniciar una pausa, bien porque termina su marcha o porque encuentra una pared o un borde. Al detectar a Nyam en cualquier punto del tramo se orienta hacia él, actualiza el rumbo durante la persecución y pasa de 1,72 m/s en marcha a 2,15 m/s en persecución. Desde la velocidad de marcha tarda 180 ms en alcanzar la de persecución. Si Nyam sale de la franja de detección, vuelve inmediatamente a la patrulla. Si encuentra un límite de su plataforma, gira y pausa.

Los impactos de desgaste conservan el comportamiento activo. Su locomoción se limita a marchar sobre apoyos; las caídas físicas involuntarias siguen siendo posibles. Las maniobras deliberadas de salto de huecos, subida y bajada de plataformas que se probaron en la versión anterior quedan disponibles como capacidades compartidas para Tenants y otras criaturas avanzadas. La memoria de persecución queda como posible rasgo del Boof cabezón.

La sala `boofs` sirve para comprobar el nuevo comportamiento según la [guía de validación](PROTOTYPE.md#combate-burbujas-y-derrota). La apariencia bípeda azul de Boof recupera los rasgos del original y se adapta a la escala de Nyam según la [guía de arte](ART_GUIDE.md#criaturas-redondas-en-aseprite).

### Muñeco de prácticas

Tiene 12 de resistencia y parpadea al recibir impactos. Sale de la burbuja con la resistencia completa para poder repetir la prueba y sigue la regla general de enfado al escapar.
