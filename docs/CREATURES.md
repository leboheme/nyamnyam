# Nyam Nyam — Familias de criaturas

La referencia de *The Binding of Isaac* (TBOI) es cómo se reconocen familias como las arañas, los Gapers o los Mulligans. En Nyam Nyam, cada familia comparte una anatomía reconocible, una forma de moverse y ciertas capacidades. Sus subespecies pueden variar el ritmo, el ataque o la reacción a Nyam. La silueta y el movimiento ayudan a anticipar por dónde puede llegar una criatura. Sus gestos y rasgos particulares indican cómo amenaza.

Los enemigos del [legacy](LEGACY_GAME_DESIGN.md#enemies) sirven como punto de partida para reinventar familias. La columna de referencia resume su conducta histórica en `master`. Las familias pueden tomar otras direcciones en el revamp.

## Familias

| Familia | Identidad en el revamp | Referencia legacy |
| --- | --- | --- |
| **Moscas y mosquitos** | Voladores de movimiento libre. | Familia nueva en este esquema. |
| **Walkers** | Caminantes que funcionan en cantidad. Reaccionan al sentirse amenazados. Ya existen el base, el respondón y el explosivo. | Familia del revamp. La marcha con pausas tiene un precedente en Boof. |
| **Hoppers** | Caminan y saltan distancias cortas. Preparan una embestida. Ya existe la variante base y queda por explorar que salte durante la carga. | Familia del revamp. Los saltos al borde de Boof son un precedente parcial. |
| **Boofs** | Caminan con pausas y dañan por contacto. Saltan huecos. Suben a plataformas atravesables. | Boof alternaba marcha y pausas, y podía saltar ante un borde o hacia una altura superior. |
| **Phants** | Voladores de movimiento diagonal y ataque cuerpo a cuerpo. | Phant se movía en diagonal, rebotaba entre suelo y techo e invertía el rumbo al chocar con paredes. |
| **Rinos** | Caminan y embisten con el cuerno. Ideas de variantes con dos o tres cuernos, cuerno lanzable o cuerno bumerán. | Rinos caminaba y soltaba un cuerno que caía en vertical. |
| **Litos** | Caminan y expulsan proyectiles por el «culo-cabeza». | Lito lanzaba dos rocas en arco, una hacia cada lado, mientras caminaba. |
| **Folls** | Tiradores, homólogos a distancia de los Boofs. | Foll compartía el ciclo de marcha y pausa de Boof y disparaba energía horizontal después de la pausa. |
| **Mbers** | Trepadores que caminan por cualquier superficie y pueden dejarse caer. | Mber usaba gravedad invertida, seguía la X de Nyam desde el techo y dejaba caer ácido. |
| **Banquis** | Saltimbanquis. Su locomoción se basa en encadenar saltos. | Banqui alternaba una pausa breve con un salto hacia delante. |

## Criaturas implementadas

Walkers, Hoppers y Boofs son el punto de partida del bestiario. Las demás familias de la tabla quedan como líneas de diseño. Las reglas generales de daño y captura pertenecen al [GDD](GAME_DESIGN.md#p7a--ciclo-básico-de-combate).

La marcha en suelo de las criaturas actuales usa 180 ms para alcanzar su velocidad de marcha desde parado y 40 ms para frenar desde esa velocidad. Al invertir el rumbo, primero frenan y luego aceleran. El ajuste se aplica al merodeo, la persecución y la frenada al entrar en la pausa de Boof.

| Enemigo | Comportamiento y personalidad |
| --- | --- |
| **Walker** | Camina a ráfagas, se para un instante para mirar al otro lado y se gira ante paredes y bordes. Al recibir un impacto, huye del origen durante 2,25 s, rebota contra paredes y se deja caer por los bordes. |
| **Walker respondón** | Comparte el merodeo. Al recibir un impacto, se orienta hacia el atacante y avisa durante 0,15 s. Luego carga mordiendo durante un máximo de 0,65 s y se recupera durante 0,4 s. |
| **Walker explosivo** | Comparte el merodeo. Al recibir un impacto, avisa durante 0,15 s en la dirección del atacante. Luego carga durante un máximo de 0,75 s. Si toca a Nyam durante la carga, explota al instante. Si sobrevive, se recupera durante 0,4 s. |
| **Hopper** | Merodea de lado a lado y se acerca si ve a Nyam dentro de 5 tiles. En ambos casos puede cruzar un hueco de una tile con un salto bajo. Si puede aterrizar, hace un sorteo al llegar al borde: parte del 30 %, suma 20 puntos si ve a Nyam y suma la probabilidad direccional de su mood y del Luck de Nyam (con Luck 1: 15 puntos neutral, 30 enfadado, 0 asustado) si Nyam está hacia ese lado. Si descarta el salto, se gira. Si ve a Nyam en el mismo tramo de plataforma y hay menos de 1,5 tiles entre sus cuerpos en horizontal, avisa durante 0,4 s y embiste durante un máximo de 0,45 s. Conserva el rumbo de la embestida aunque pierda el suelo. Después se recupera durante 0,6 s. |
| **Boof** | Alterna entre caminar y hacer pausas. Salta huecos de hasta una tile si puede aterrizar a la misma altura con al menos medio cuerpo sobre el apoyo, con el doble de su velocidad horizontal de marcha. Puede saltar en vertical hacia una plataforma atravesable hasta tres tiles por encima, con un ápice 0,25 tiles por encima del destino, si cabe durante la subida y puede aterrizar con medio cuerpo apoyado. Sus sorteos de salto al merodear parten de 60 % para huecos, 40 % para subir y 30 % para bajar; conservan los pequeños bonos de altura existentes y suman el instinto direccional si Nyam está hacia el destino (con Luck 1: 15 puntos neutral, 30 enfadado, 0 asustado). Durante una persecución cruza un hueco viable sin sorteo. Se gira al pausar o si encuentra un obstáculo que no puede cruzar. Tiene 9 de resistencia y quita medio diente por contacto. |

Boof, Hopper y todos los Walkers infligen medio diente por contacto corporal. Las cargas del respondón y del Hopper usan el cuerpo de la criatura. El Walker explosivo detona al contactar durante su carga. El Dummy es seguro al tacto.

Los Walker reaccionan a los golpes y al desgaste que los deja libres. Los disparos sucesivos siguen desgastando sin reiniciar la huida ni la secuencia de aviso, carga y recuperación. El aviso aparece sobre la criatura en amarillo para el mordisco y en rojo para el estallido. Los Walkers fijan el rumbo al empezar el aviso. Sus cargas terminan al agotar su tiempo, encontrar una pared o perder el suelo al salir por un borde. El Walker explosivo también explota al agotar la resistencia. El estallido daña a Nyam, cubre un radio de 0,75 tiles y alcanza a cada objetivo con una zona vulnerable dentro del radio, incluso si hay terreno de por medio. La derrota por el estallido sigue el cierre normal de la sala.

Walker base y Hopper tienen 6 de resistencia. Walker respondón y Walker explosivo tienen 12. Walker base cuenta como enemigo a efectos del cierre de sala aunque huya de Nyam.

El Dummy de práctica recibe desgaste y muestra el mismo destello y vibración que las demás criaturas. Al ser derrotado sale despedido y reaparece un Dummy nuevo en su punto de aparición original, con sus 12 de resistencia y su orientación inicial. Su derrota no genera recompensas.


### Boof — estado del prototipo

El merodeo, el daño de contacto y ambos saltos están implementados. Las poses de Boof distinguen marcha, pausa, persecución, ascenso y caída. La sala `boofs` sirve para observar el comportamiento en la [prueba de movilidad y terreno](PROTOTYPE.md#objetivo-actual--movilidad-y-terreno).

BOOF alterna la marcha con un estado de pausa de 0,5 a 1 segundo. Al entrar en la pausa, elige la dirección y tira para intentar subir o bajar. Mantiene la orientación anterior durante la pausa y aplica la nueva al salir. Las probabilidades base son 40 % para subir y 30 % para bajar. La posición de Nyam favorece su lado en 5 puntos y da prioridad a la maniobra hacia su altura con otros 5 puntos en esa tirada. En esta versión comprueba la maniobra desde el lugar de la pausa. El salto de hueco durante el merodeo conserva su tirada del 60 %.

BOOF busca a Nyam en un campo frontal estrecho de 10 tiles de profundidad y 8° a cada lado de la horizontal. Cuando lo ve, lo persigue en su lane. Pasa de 1,72 tiles/s en marcha a 2,15 tiles/s en persecución. Desde la velocidad de marcha tarda 180 ms en alcanzar la de persecución. Si lo pierde de vista, sigue a esa velocidad hacia la última posición horizontal donde lo vio. Cuando Nyam queda fuera de vista y detrás de BOOF, este evalúa una vez si abandonar: 15 % neutral, 0 % enfadado y 30 % asustado. Vuelve a la pausa al llegar o si encuentra un obstáculo que no puede cruzar. Durante la persecución puede saltar un hueco si su arco actual permite aterrizar. La subida y la bajada voluntarias pertenecen a la patrulla. Queda por validar el comportamiento en juego.

### Muñeco de prácticas

Tiene 12 de resistencia y parpadea al recibir impactos. Sale de la burbuja con la resistencia completa para poder repetir la prueba y sigue la regla general de enfado al escapar.
