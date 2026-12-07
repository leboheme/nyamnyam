# Nyam Nyam — Game Design

> Fuente de verdad del diseño del remake. Actualizado con el lore del parque subterráneo abandonado y la iteración de combate arcade. No describe necesariamente lo ya implementado.

## Cómo leer este documento

- **Acordado:** dirección adoptada, aunque falten valores o implementación. El texto normativo y las tablas de reglas pertenecen a esta categoría salvo indicación contraria.
- **Hipótesis / propuesta / candidato:** opción para validar; no se convierte en requisito por aparecer aquí.
- **Pendiente:** decisión todavía abierta. No debe resolverse silenciosamente al implementar.

El alcance inmediato, su secuencia y los criterios de prueba viven únicamente en [PROTOTYPE.md](PROTOTYPE.md). Las expansiones sin compromiso viven en [IDEAS.md](IDEAS.md). La dirección técnica está en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md); el comportamiento anterior, en [LEGACY_GAME_DESIGN.md](LEGACY_GAME_DESIGN.md).

La escala visual, anatomía compartida y convenciones de producción de assets se definen únicamente en [ART_GUIDE.md](ART_GUIDE.md).

## Visión general

Nyam, un pequeño glotón que acaba de quedarse solo, sale de su hogar para buscarse la vida en un gigantesco parque temático subterráneo abandonado. Explora sus barrios, se enfrenta a criaturas, recoge comida y obtiene platos que transforman su build. El objetivo aspiracional de duración de una run se define en P6.A.

El remake no tiene score: ningún combate, recogida ni otro evento concede puntos, y no hay recompensa, vida extra ni progresión vinculada a puntuación.

## P1 · Premisa global

Todo sucede en un gigantesco parque temático subterráneo, abandonado hace mucho tiempo. Las criaturas supervivientes de sus diferentes mundos han formado barrios, sociedades y ecosistemas entre las antiguas instalaciones. El parque ya no funciona como tal: sus habitantes han hecho de él su mundo.

Nyam es un chiquitín adorable y glotón que habita este lugar. No pretende salvar el mundo, descubrir su origen ni resolver el misterio del parque: simplemente tiene que buscarse la vida. El hambre le empuja a salir; la glotonería es un rasgo de personalidad, no la explicación de todo el universo.

Se elige un único personaje por run. Nyam, Gluty y Tfly son variantes del protagonista: comparten su lugar en la premisa y el arranque narrativo, con apariencia, personalidad y habilidades propias. No implica que sean compañeros que coexisten ni transformaciones literales de Nyam; no es necesario explicar su relación dentro del mundo.

### Comienzo, tono y narrativa

La primera room de cada run representa el hogar del protagonista. Contiene al personaje, el cadáver de quien había sido su dueño, mentor o cuidador, y algunos drops junto al cuerpo. Su identidad, relación exacta y circunstancias de la muerte quedan abiertas. El tratamiento de esta escena y la intro se resolverán al final del desarrollo; esta premisa no amplía el alcance inmediato del prototipo.

El tono combina criaturas adorables y un mundo hostil, humor absurdo, negro y grotesco, decadencia y caricatura. La narrativa será visual: cinemáticas breves al inicio y al final, escenarios, personajes y detalles ambientales. No habrá conversaciones ni exposición narrativa mediante textos; se conservan los textos funcionales de objetos y gameplay. Mostrar hechos sin explicar necesariamente su significado, confiando en la interpretación del jugador.

Quién construyó el parque, por qué era subterráneo, qué provocó su abandono, qué existe fuera, el origen del protagonista y su destino final son incógnitas deliberadamente abiertas. No es necesario resolverlas para desarrollar el juego.

Esta premisa sustituye al parque gastronómico operativo y su tour turístico. El folleto, el guía recurrente y la progresión de empleados disfrazados a fauna real dejan de formar parte de la dirección vigente.

## P2 · Mundos y transiciones

Los mundos representan diferentes barrios y ecosistemas subterráneos del antiguo parque, con libertad temática: calles arcade, cavernas, bosques, zonas tecnológicas, etc. Algunos son salvajes; otros tienen sociedades más civilizadas. Unos conservan las instalaciones originales y otros han sido transformados por sus habitantes. En todos puede haber enfrentamientos. Comparten pasado y geografía sin exigir una apariencia uniforme.

Las rooms corresponden a antiguos recintos e instalaciones. Los enemigos son habitantes salvajes o civilizados; los bosses, grandes criaturas o habitantes singulares. Comerciantes locales, espacios olvidados y recorridos alternativos encajan en este mundo. La expresión visual del antiguo parque se concretará en el diseño artístico.

La organización del mundo temático y sus rooms se define en P6. Las transiciones pueden usar puertas, persianas, ascensores u otros pasos, sin fijar una presentación única. Los portales podrían ser tecnología heredada del parque, pero esa justificación sigue siendo candidata.

**Posibilidad narrativa:** rutas entre mundos que determinen historias y desenlaces distintos, independientemente de la build. Cada recorrido podría revelar fragmentos del pasado, incluso interpretaciones aparentemente contradictorias. No se fija todavía árbol de rutas, revelaciones ni finales.

Mecánicas de navegación específicas por mundo son posibles; el wrap-around vertical de Bubble Bobble queda como opción temática, no regla universal.

## P3 · Bosses y manjares

Los bosses pueden custodiar manjares (por ejemplo, una dragona que protege un huevo).

El boss entrega una recompensa gastronómica que afecta a la build. No hay crafting.

Los chefs funcionan mejor como locales/encuentros especiales, no como requisito para todos los bosses.

Los nombres, criaturas y manjares absurdos se decidirán por mundo.

| Pool | Identidad |
| --- | --- |
| Shop | Comida comercial, snacks, productos corrientes |
| Boss | Manjares exóticos, legendarios o custodiados |
| Chef | Platos de autor y alta cocina experimental |
| Contrabando | Comida sospechosa y mercancía arriesgada |

Las pools solo definen procedencia. No exigen sistemas de objetos separados; un objeto puede pertenecer a más de una.

## P4 · Combate arcade

### P4.A · Núcleo común

El combate conserva una base arcade de plataformas y combate en dos pasos. Las reglas y transiciones se definen únicamente en [P7.A](#p7a--ciclo-básico-de-combate); el uso común de burbujas y las diferencias por personaje, en [P8](#p8--personajes-y-uso-compartido-de-burbujas).

Engullir y escupir no son capacidades universales. La posible expansión está en [IDEAS.md](IDEAS.md).

## P5 · Tiendas y eventos

Primero, salas independientes que ofrecen objetos. Las situaciones cómicas permiten expandir narrativamente más adelante sin aumentar el alcance inicial. Los contenedores de recompensas pueden representarse como neveras portátiles, tuppers, microondas o bolsas térmicas del parque; esas apariencias no crean sistemas mecánicos distintos.

| Escenario | Función inicial / posibilidades |
| --- | --- |
| Tienda | Comida rápida, vending o food truck acorde al mundo; opción común |
| Restaurante — chef | Platos especiales de la pool Chef; detalles de acceso y descuentos pendientes. |
| Restaurante — contenedores | Sobras peligrosas: posible coste de vida y objetos potentes; excluye entrar al chef |
| Vendedor clandestino | Gabardina, ítems de diversas pools; coste en salud o mucho dinero |
| Repartidor interdimensional | Pedido desde teléfono/cabina; entrega idealmente en la sala del teléfono |

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

## P6 · Runs, áreas y generación

### P6.A · Estructura y ritmo

Hipótesis NO comprometida: 3 mundos

Una run es el recorrido del protagonista por un mundo. Una room es un recinto continuo de simulación y combate. Solo se simula la room visitada y las puertas exteriores se habilitan cuando se resuelve su combate.

Al salir y volver a entrar, un encuentro pendiente se reinicia. Una room resuelta conserva su estado. Los drops pendientes, incluidos los que siguen en vuelo, se conservan. Se registra la evaluación de recompensa de cada enemigo aunque no produzca un drop, y reiniciar el encuentro no permite repetir el sorteo.

Se busca una geografía legible en el minimapa, con callejones sin salida y regresos comprensibles.

Objetivo aspiracional de run estándar: 15–20 min, aún no contrastado con contenido ni ritmo real.

Builds OP pueden ser rapidísimas; una build mediocre puede ser difícil, pero no debería forzar runs normales de ~40 min por falta de poder.

Recompensas y exploración no deben depender exclusivamente de matar bosses.

Antes de fijar la extensión del recorrido, medir el tiempo real de una room y de un primer recorrido conectado. Aún faltan mundos, enemigos rediseñados, bosses, tiendas y generación; el ritmo no se puede estimar de forma fiable solo con la estructura teórica.

### P6.B · Progresión

Dentro de la run se exploran platos, caramelos, stats, activas y mutaciones. Un objeto puede corregir debilidades de la build. Los efectos de cada familia pertenecen a [P9.A](#p9a--comida-bebidas-y-economía).

Entre runs: candidatos a desbloqueo son personajes, objetos, destinos, eventos y rutas. No se ha decidido progresión permanente de stats.

Final principal y desenlaces alternativos se trabajarán al desarrollar historias/lore.

### P6.C · Mapa modular y salas artesanales

La room base `1×1` tiene **26×11 tiles de interior** y ocupa una casilla del minimapa. La variante vertical `1×2` tiene **26×22** y ocupa dos casillas contiguas. Ambas conservan la misma escala de juego. La cámara encuadra la room base completa y sigue a Nyam cuando la room supera ese encuadre. Las rooms más anchas quedan abiertas para futuras pruebas.

El generador coloca rooms diseñadas a mano y elige sus poblaciones con una seed. Una room alta puede tener accesos laterales a distintas alturas. Se enlazan las puertas exteriores compatibles de las casillas vecinas. Cada encuentro debe poder resolverse desde sus accesos habilitados con las capacidades básicas del protagonista. La geometría, los enemigos disponibles y los atajos pertenecen a cada pieza. El [contrato de autoría y generación](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación) describe la implementación.

### Movimiento y terreno — prueba provisional

El salto reducido conserva la agilidad horizontal y el control aéreo, pero esquivar no debe permitir abandonar automáticamente el territorio del enemigo. Las capacidades de locomoción base se mantienen conocidas por personaje para diseñar recorridos obligatorios accesibles; las ventajas innatas pueden abrir atajos. Las alturas observadas en una prueba no son una plantilla para todas las rooms.

Nyam puede agacharse con apoyo para avanzar por huecos bajos. La postura reduce su altura a la mitad con los pies fijos y limita su marcha al 50 % de la velocidad normal. Al soltar el control, saltar o perder el apoyo, se incorpora cuando hay espacio suficiente.

El suelo sólido bloquea por todas sus caras. La plataforma fina permite pasar desde abajo o de lado y sostiene al caer. La tile REBOUND es atravesable y sirve de apoyo para el doble salto.

Cada salto normal, incluido el rebote sobre una burbuja, habilita un doble salto. Una nueva pulsación aérea de salto lo consume al tocar de lado un extremo expuesto de SOLID o al atravesar REBOUND. El doble salto inicia un nuevo ascenso con menor velocidad vertical que el salto normal y conserva el movimiento horizontal. Ambos apoyos comparten la carga. Una pulsación fuera de ellos conserva la carga, y mantener el botón permite seguir rebotando sobre burbujas.

Ataques enemigos con preparación/ejecución/recuperación quedan para una iteración posterior.

La referencia de alcance ofensivo es 2 tiles. Nyam tiene una bonificación innata de 2 tiles: su BEAM recorre nominalmente 4 tiles antes de convertirse en burbuja. Por ahora es una constante provisional del revamp.

**Pendiente al incorporar a Gluty, Tfly y los items de alcance:**

- Gluty: probar la lengua como extensión del cuerpo, con ataque de alcance cercano en lugar de un proyectil. Su alcance efectivo sigue abierto.
- Tfly: partir de los 2 tiles de alcance ofensivo base y probar su doble salto innato como ventaja de movilidad. Ajustar cómo convive con el doble salto común apoyado en SOLID o REBOUND, sin permitir atravesar suelo sólido; la altura adicional queda por balancear.
- Item de alcance +2 tiles: incorporarlo junto con la bonificación innata de Nyam a un mismo cálculo de stats del juego. Definir entonces acumulación y límites de bonificaciones; no quedan fijados por la constante actual.

### P6.D · Portales dentro de una sala

Una room puede incluir una pareja de portales bidireccionales como atajo interno, disponible durante el combate. Por ahora solo Nyam puede usarla. Al [interactuar](REMAKE_DIRECTION.md#controles-y-consola) con más de la mitad de su caja de colisión solapada con la boca, Nyam entra en un tránsito breve y reaparece con el cuerpo centrado en la boca de destino. Durante la pausa se suspenden su movimiento y sus contactos. La salida requiere espacio libre y la cámara se coloca en el destino. Otra entrada requiere una pulsación nueva.

Las puertas frontales comparten el gesto y el umbral de solape, y comunican rooms. Las puertas laterales se cruzan caminando. La forma y orientación de las bocas se definen en el [contrato de autoría](REMAKE_DIRECTION.md#portales-internos--autoría-y-runtime).

**Física compartida del prototipo:** la velocidad efectiva de cada cuerpo combina movimiento propio e inercia. El control del jugador, la IA y el guiado modifican el movimiento propio; los impulsos externos afectan a la inercia. Esta no se amortigua por el mero paso del tiempo en el aire ni por pulsar en contra: ese control solo contrarresta el movimiento total. Un contacto con terreno bloquea la componente normal y el roce disipa la tangencial; las paredes implícitas del recinto y los marcos son superficies físicas. Los contactos entre entidades no aplican ese roce. Si un contacto detiene o invierte el movimiento en un eje, debe resolver también su inercia normal: al rebotar sobre una burbuja se cancela la caída previa antes de iniciar el salto, conservando la inercia horizontal.

La gravedad contrarresta primero la inercia vertical ascendente; una vez consumida, acelera la caída propia.

La caída propia mantiene una velocidad terminal común del mundo, independiente de la inercia externa. Los límites normales no deben borrar el componente de inercia. Las futuras fuerzas ambientales podrán usar el mismo componente, sin definir todavía corrientes ni sus reglas.

## P7 · Combate, recursos y supervivencia

### P7.A · Ciclo básico de combate

Beam se convierte en burbuja vacía al alcanzar su límite de distancia o topar con terreno. Al impactar una zona vulnerable de un actor con resistencia, Beam estalla y aplica el Desgaste del protagonista. Walker y Turner empiezan con 6 de resistencia. El Walker respondón, el Walker explosivo, BigWalker y el muñeco de prácticas empiezan con 12. Cuando se agota la resistencia de una criatura capturable, Beam la encierra en una burbuja donde queda suspendida y sigue contando para el encuentro. El aturdimiento se aplica mediante efectos explícitos y termina al expirar su duración o al recibir un golpe que provoque sobresalto o derrota. Las burbujas físicas sirven para rebotar y encadenar estallidos y no infligen daño. El contacto pasivo con ambos no daña a Nyam. El mordisco de Turner y la embestida de BigWalker dañan a Nyam y provocan un sobresalto en otras criaturas. El estallido del Walker explosivo daña a Nyam y derrota a las criaturas alcanzadas que admiten derrota. El muñeco de prácticas parpadea al recibir impactos.

La autoría de emisores y el alcance de las variantes están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#emisores-de-burbujas).

Reventar una burbuja ocupada derrota a la criatura. El muñeco de prácticas sale con la resistencia completa para poder repetir la prueba. Si la burbuja caduca, el cautivo sale con la mitad de su resistencia original, redondeada hacia abajo. Sale enfadado durante 10 s, identificado con un tinte rosa. Durante ese tiempo se mueve un 25 % más rápido, puede quitar un diente por contacto y sus ataques que hacen daño a Nyam infligen al menos un diente. El muñeco de prácticas sigue la misma regla. Volver a capturarlo termina el enfado. Al ser derrotada, la criatura sale despedida girando. Al tocar suelo queda en pose de derrota y se desvanece. El vuelo deja que aparezcan las recompensas y se resuelva la sala en el momento de la derrota.

Reglas de las burbujas físicas:

- La burbuja estalla si el protagonista la alcanza por arriba o por abajo. Las criaturas libres pueden cruzarla. Saltar desde abajo también la revienta si las cajas ya se solapaban. Al caer encima manteniendo salto, el protagonista rebota y la burbuja sigue activa. Si cae sin mantener salto, la revienta. El Beam y los pickups pueden atravesarla.
- El protagonista empuja una burbuja lateralmente cuando avanza de frente contra ella. Si la alcanza de espaldas o la sigue empujando contra una pared, la revienta. También estalla si el empuje la desplaza dos tiles seguidos por encima del umbral de velocidad. Soltar el empuje, cambiar de sentido o bajar del umbral reinicia ese recorrido.
- Las burbujas pueden solaparse y cada una conserva su temporizador. Un estallido alcanza a las burbujas solapadas que estén conectadas sin una pared por medio. Cada burbuja golpea a sus vecinas tras un intervalo breve, de modo que la cadena se ve como un efecto dominó.
- Una pared frena a la burbuja. Si se agota su tiempo de vida, desaparece sin iniciar una cadena.

Cada área queda resuelta cuando no quedan enemigos vivos. La comida, los pickups y las burbujas vacías pueden permanecer al abrirse las salidas enlazadas. Las salidas siguen abiertas al regresar y las salas vacías permiten salir desde el inicio. El [estado de reentrada](#p6a--estructura-y-ritmo) conserva el registro de recompensas.

### P7.B · Ataque libre y comida común

El ataque básico no consume salivación ni otro recurso. Mantener pulsado dispara conforme a la Cadence base. Las burbujas vacías pueden servir de apoyo en plataformas; no se recogen para recargar ataques.

La recogida de comida se describe en [P9.A](#p9a--comida-bebidas-y-economía).

### P7.C · Supervivencia: cuatro dientes

Concepto: cuando el protagonista se queda sin dientes, no puede continuar la aventura. Los cuatro tipos previstos se describen abajo; el prototipo empieza con **tres contenedores normales llenos**, no cuatro. Límite provisional: ocho espacios en total.

Para normales y caries se acuerdan medias piezas: salud y pickups pueden representar medio diente o uno entero. El daño básico inicial es medio diente; sus cantidades y futura escala se ajustarán por configuración y contexto de partida.

| Diente | Efecto acordado |
| --- | --- |
| Normal | Vida recuperable. Al perderlo queda el contenedor/base vacío, que puede rellenarse. |
| Caries | Protección temporal, divisible en mitades. La parte consumida desaparece; no deja contenedor. |
| Colmillo | Protege de un golpe; si el daño fue melee, responde con un mordisco automático. Luego desaparece. Potencia pendiente. |
| Implante | Diente en formación: al cambiar de mundo o al conseguir otro implante pasa a diente normal. |

La grasa protectora y el aumento de tamaño corporal como mecánica quedan descartados.

Reglas acordadas para normales y caries:

- El daño consume primero las caries; después, la vida normal. Los contenedores normales se conservan incluso vacíos.
- El pickup normal rellena vida en contenedores existentes; no crea contenedores nuevos.
- La caries añade protección en espacios adicionales disponibles, sin sustituir contenedores normales vacíos. Dos medias caries comparten un cuadrado; al agotarse desaparece su espacio.
- El límite cuenta contenedores normales, estén llenos o vacíos, y los espacios ocupados por caries. No se supera la capacidad; un pickup que no aporta nada permanece en la sala. Si solo cabe parte de una pieza entera, se aplica esa parte y se consume el pickup.
- La run termina al no quedar ninguna mitad de vida normal ni caries, aunque queden contenedores vacíos. Se desactivan los controles y se deja una espera de presentación con la animación de muerte antes de mostrar Game over; no hay respawn ni consumo de vidas persistentes legacy.
- No hay invencibilidad ni bloqueo inicial al entrar en la sala. Tras recibir daño sí existe una ventana de invulnerabilidad, de duración provisional.

El origen de los drops se describe en [P9.A](#p9a--comida-bebidas-y-economía). Colmillo e implante son contenido acordado para incorporar después de validar la base, no ideas descartables. No se han definido medias piezas para esos otros tipos.

Representación provisional: cuadrados con borde blanco, interior oscuro para contenedor vacío, blanco para vida normal y beige verdoso para caries; relleno por mitades. Se usa en pickups y en el HUD arriba a la izquierda. El arte definitivo sigue pendiente. La validación vive en [PROTOTYPE.md](PROTOTYPE.md).

### P7.D · Estadísticas y atributos

**Desgaste** determina cuánta resistencia quita cada impacto de Beam. Nyam empieza con 3.

| Stats candidatas universales (5) | Ámbito por definir |
| --- | --- |
| Speed | Movimiento |
| Cadence | Frecuencia de ataque |
| Shot Speed | Velocidad del proyectil de ataque |
| Luck | Probabilidades |
| Bubble Duration | Tiempo de vida de la burbuja, con mínimo jugable |

No reintroducir Power, resistencia general ni salivación como stats del prototipo. Vida máxima/espacios de salud siguen siendo una capacidad distinta. Los efectos exactos de estas candidatas sobre Gluty y Tfly quedan abiertos.

Size y Range dejan de ser stats universales. Tamaño de personaje/burbujas, longitud de la lengua, empuje y trayectorias especiales pueden cambiar mediante efectos concretos.

La locomoción base se mantiene fija por personaje durante esta prueba; no incorporar mejoras o penalizaciones que invaliden los recorridos obligatorios. Se revisará el papel de Speed al retomar las mutaciones.

## P8 · Personajes y uso compartido de burbujas

Los personajes comparten la física de burbujas, pero pueden tener ataques y formas de remate diferentes; las salas obligatorias siguen siendo transitables con el movimiento base. Esta iteración solo prueba a Nyam.

| Personaje | Ataque y generación | Rasgo propio |
| --- | --- | --- |
| Nyam | Beam, descrito en [P7.A](#p7a--ciclo-básico-de-combate). | Pendiente de conectar la captura con el estallido. |
| Gluty | Lengüetazo. | Posible remate a distancia con lengua; reglas exactas pendientes. |
| Tfly | Aleteo. | Posible empuje o remate de burbujas contra superficies; reglas exactas pendientes. |

Gluty y Tfly son variantes futuras de ataque. Sus formas concretas de remate siguen abiertas.

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

## P9 · Objetos, pools y kit mínimo de prototipo

### P9.A · Comida, bebidas y economía

| Familia | Función / estado |
| --- | --- |
| Frutas y verduras | Se comen al contacto y desaparecen sin curar, recargar recursos, modificar stats ni conceder puntos. Su función futura sigue pendiente. |
| Caramelos | Subidones temporales conocidos: ventaja intensa + efecto secundario cómico. Cada variedad tiene temporizador independiente; se solapan. Envoltorio sorpresa elige uno de los efectos conocidos. |
| Refrescos agitados | Consumibles relativamente escasos; se colocan a los pies y explotan tras aviso. Herramienta ofensiva y para abrir caminos. |
| Platos preparados | Pasivas de estadísticas y mutaciones; identidad gastronómica se asignará después de definir los efectos. |
| Cócteles | Objetos de una pool especial de coctelería, no clase mecánica exclusiva. |
| Tickets | Moneda candidata: tickets restaurante heredados del antiguo parque. Su justificación, aceptación y economía siguen pendientes; no están implementados. |
| Aires | Elementos ambientales; los efectos especiales (tornado, pinchos, etc.) podrán reutilizarse como mutaciones o activas. |

Presentación de recompensas acordada para el prototipo: al rematar, el cuerpo del enemigo sale en parábola, gira y puede rebotar en los límites laterales de la sala, atravesando su geometría interior. Es un efecto visual breve que se desvanece, sin IA, colisiones de combate ni espera para resolver al enemigo.

Los drops sorteados salen simultáneamente, cada uno con su propia parábola y giro, más exagerados que el cuerpo. Rebotan en los límites exteriores, atraviesan la geometría interior al subir y aterrizan sobre la primera superficie cruzada al caer. Durante el vuelo inicial no se recogen, no chocan con entidades, igual que los cuerpos rematados. Al aterrizar se convierten en comida o pickups físicos: desde entonces pueden recogerse también en el aire. Si no hay recompensa, solo sale el cuerpo: no se transforma más tarde en comida.

La recompensa de un actor con rol de enemigo se evalúa al confirmar su muerte, cualquiera que sea la causa. Los perfiles de drops pueden variar por tipo de enemigo, con un perfil común de respaldo. El efecto de la familia recogida es independiente del enemigo de procedencia. Dificultad, Luck y otros criterios futuros no tienen reglas implementadas todavía; disponer de perfiles no autoriza a inventarlas.

Refrescos: propuesta de explosión circular de 1,5 tiles, bloqueada por obstáculos; rompe tiles destructibles y accesos/cofres específicos. Una explosión no atraviesa los tiles que acaba de destruir.

Hay obstáculos rompibles señalizados y paredes secretas aparentemente normales. No se contemplan reacciones en cadena por defecto.

Se retiran los boosts de oruga/huevo como mascotas asociadas a Tfly/Gluty; sus sprites podrán reutilizarse.

### P9.B · Tipos de objeto, pools y calidad

Tipos: pasivas permanentes, pasivas temporales y activas recargables, preparadas manualmente.

Los objetos sueltos (`FREE`) caen y chocan entre sí. Los pickups con efecto condicionado permanecen si no pueden aplicarse. El protagonista atraviesa los objetos no recogibles desplazándolos gradualmente, sin usarlos como plataformas ni quedar bloqueado. Los enemigos ignoran los objetos sueltos.

Los objetos anclados (`ANCHORED`) conservan su posición relativa a un soporte, como un pedestal o un cofre. No se empujan por separado: si el soporte se mueve, se mueven con él. Un objeto anclado que no se pueda recoger bloquea al protagonista. Esta categoría tiene soporte de colisión, pero todavía no hay contenido de pedestales o cofres. Los futuros refrescos/bombas interactuarán con protagonista, enemigos y objetos `FREE`; su comportamiento jugable sigue pendiente.

Calidad/tier numérico ascendente, inicialmente 0–2 (el kit básico usa sobre todo 0–1); escalable sin nombres de categoría rígidos.

Las pools determinan procedencia (tesoro, tienda, boss, chef, contrabando y coctelería); cada pool tiene su propia distribución de calidades. Un objeto puede pertenecer a varias pools.

Según calidad y reglas configurables puede volver a aparecer un objeto al agotarse una pool. Repetición y acumulación son reglas distintas.

Bonificaciones numéricas por defecto acumulativas linealmente respecto al valor base; objetos específicos podrían modificar el propio valor base. Sin porcentajes fijados.

La comida rápida es un posible grupo temático, no una pool o una calidad: pizzas, burgers, carnes, perritos, sushi de supermercado, kebab, dürum, etc.

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

### P9.C · Stats y mutaciones futuras

Las cinco stats candidatas están en [P7.D](#p7d--estadísticas-y-atributos). El antiguo banco de 21 efectos dependía de Power y Salivation y queda descartado. No hay catálogo de mejoras aprobado para esta iteración.

Una mutación cuantitativa modifica stats; una mecánica añade, elimina o reemplaza habilidades o reglas. Las antiguas mutaciones de debug Burbuja Gigante y Captura Prolongada se retiran de la build actual. Las futuras mutaciones de tamaño, rebote, empuje, velocidad o remate se diseñarán y probarán por separado, sin presuponer sus números ni efectos anteriores.

### P9.D · Activas futuras

Se contempla una activa equipada, con recarga por salas y efectos excepcionalmente fuertes que manipulan el combate. Capturar a todos los enemigos, alterar burbujas existentes o reventarlas son ejemplos exploratorios, no un catálogo ni reglas de activación definitivas. No forman parte de esta iteración.

## P10 · Percepción y primer perseguidor

El primer bestiario se construye a partir de comportamientos sencillos. La variedad de encuentros debe surgir de combinar enemigos y geometría; cada especie no necesita una mecánica exclusiva. Los nombres son provisionales y no fijan su identidad temática ni apariencia final.

### Ritmo y personalidad de los primeros enemigos

| Enemigo | Comportamiento y personalidad |
| --- | --- |
| **Walker** | Camina a ráfagas, se para un instante para mirar al otro lado y se gira ante paredes y bordes. Al recibir un impacto, huye del origen durante 5 s, rebota contra paredes y se deja caer por los bordes. |
| **Walker respondón** | Comparte el merodeo. Al recibir un impacto, carga mordiendo hacia la X que tenía el atacante. Puede dañar a Nyam durante la carga. |
| **Walker explosivo** | Comparte el merodeo y la carga. Si toca a Nyam durante la carga, explota al instante. |
| **Turner** | Pequeño, nervioso y curioso. Cuando lo molestan mientras está en el suelo y libre de una maniobra ofensiva, corre hasta dos tiles en sentido contrario al tirador y después mira hacia el origen del disparo. Alterna caminatas y pausas, gira ante paredes y evita perder apoyo. Si ve a una criatura mayor a su altura, puede seguirla despacio y retroceder cuando se acerca demasiado. Nyam cuenta como criatura mayor para esta prueba. Si una pared o un borde le corta la retirada, tiembla y se abalanza en un salto corto hacia la amenaza. Puede morder una vez durante el cruce e intenta aterrizar al otro lado para escapar. |
| **BigWalker** | Grandullón lento y asustadizo. Deambula con pausas y se gira ante paredes y bordes. Cuando un golpe lo sobresalta, tiembla y sale en estampida hacia donde ya miraba. Embiste una vez por objetivo alcanzado con la parte frontal del cuerpo. Se detiene ante una pared o un borde, o cuando se le pasa el impulso de huir. Tras una pausa vuelve a deambular. |
| **Hopper** | Merodea de lado a lado y se acerca si ve a Nyam dentro de 10 tiles. En ambos casos puede cruzar un hueco de una tile con un salto bajo. Si puede aterrizar, hace un sorteo al llegar al borde. Salta el 30 % de las veces, el 45 % si Nyam está hacia ese lado fuera de su visión y el 65 % si lo ve hacia ese lado. Si descarta el salto, se gira. Si ve a Nyam en el mismo tramo de plataforma y hay menos de 3 tiles entre sus cuerpos en horizontal, prepara brevemente una embestida. Conserva el rumbo de la embestida aunque pierda el suelo. |
| **Chaser** | Patrulla y utiliza la visión para localizar al protagonista. Persigue horizontalmente su última posición observada e intenta saltar muros con una respuesta más inmediata que Hopper. Un muro que no considera saltable lo detiene durante la persecución. Si pierde la pista, investiga mirando a ambos lados antes de volver a patrullar; detectar de nuevo al objetivo interrumpe la búsqueda. |

Los Walker reaccionan a los golpes y al desgaste que los deja libres. Los disparos sucesivos siguen desgastando sin reiniciar la huida o la carga. Ambas cargas toman la dirección del origen del impacto y siguen hasta una pared o hasta perder el suelo. Pueden salir por el borde de una plataforma y vuelven al merodeo en cuanto pierden el suelo. El Walker explosivo es inmune a la captura y también explota al agotar la resistencia. El estallido cubre un radio de 1,5 tiles y alcanza a cada objetivo con una zona vulnerable dentro del radio, incluso si hay terreno de por medio. La derrota por el estallido sigue el cierre normal de la sala.

El papel de una criatura en la sala es independiente de su conducta: `roomRole = ENEMY` hace que su presencia bloquee la apertura de puertas; `PREY` no la bloquea. Walker es `ENEMY` en esta primera prueba aunque huya de Nyam. Ser presa comestible o actuar agresivamente no se deduce de `roomRole`.

La personalidad de movimiento no introduce nuevas leyes físicas ni cambia sus hitboxes durante las pausas.

### Percepción y búsqueda

La percepción proporciona información; cada comportamiento decide qué hacer con ella. Las consultas sirven para cualquier entidad, incluidos aliados y neutrales. Visión, sonido y olor son canales distintos que podrán combinarse; esta primera prueba incorpora únicamente visión, sin fijar todavía cómo se propagan sonidos u olores.

La visión usa un campo triangular orientado y comprueba la oclusión por terreno. La detección requiere varios puntos visibles del cuerpo, que no tienen que ser consecutivos: permite reconocer a un personaje parcialmente expuesto sin exigir una mitad continua. Las entidades no bloquean la vista en esta prueba. La opacidad del material es independiente de sus caras de colisión física. El muestreo y su umbral provisional se documentan en el [contrato técnico de visión](REMAKE_DIRECTION.md#visión-de-actores).

El Chaser solo actualiza la posición conocida cuando ve al protagonista. Si queda oculto, conserva esa información durante un tiempo limitado, sin acceder a su nueva posición. Si alcanza la posición horizontal recordada mientras aún lo ve, espera. Si llega sin volver a verlo o se agota el recuerdo, al estar apoyado se detiene y mira alternativamente hacia ambos lados. Sigue observando durante esas miradas: puede retomar la persecución o, si no lo encuentra, volver a patrullar.

### Límites de esta iteración

Este bestiario no incorpora tiradores. Los saltadores todavía no buscan plataformas superiores ni cruzan huecos intencionadamente. No hay navegación global ni simulación de acciones futuras.

Los comportamientos implementados y la autoría se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ia-de-enemigos--primeros-caminantes). El alcance de las pruebas y qué se ha validado viven en [PROTOTYPE.md](PROTOTYPE.md#alcance-del-revamp).

## Próximos temas de diseño

**Pendiente:** balance definitivo de valores, duraciones, probabilidades y distribución de dientes; escala de daño y drops por dificultad/contexto; HUD y arte definitivos. El prototipo ya fija una regla de derrota, medias piezas y una representación temporal, sin convertir sus números en balance final.

**Pendiente:** continuar el diseño de enemigos y bosses, incluidas las reacciones por especie al escapar. Generación y navegación tienen dirección acordada en P6.C, pero sus reglas concretas y la duración efectiva de las runs requieren prototipos.
