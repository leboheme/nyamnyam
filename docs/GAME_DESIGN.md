# Nyam Nyam — Game Design

> Fuente de verdad del diseño del remake. Reconciliado el 27/11/2026 con la iteración de combate arcade y las decisiones sobre el parque y la navegación. No describe necesariamente lo ya implementado.

## Cómo leer este documento

- **Acordado:** dirección adoptada, aunque falten valores o implementación. El texto normativo y las tablas de reglas pertenecen a esta categoría salvo indicación contraria.
- **Hipótesis / propuesta / candidato:** opción para validar; no se convierte en requisito por aparecer aquí.
- **Pendiente:** decisión todavía abierta. No debe resolverse silenciosamente al implementar.

El alcance inmediato, su secuencia y los criterios de prueba viven únicamente en [PROTOTYPE.md](PROTOTYPE.md). Las expansiones sin compromiso viven en [IDEAS.md](IDEAS.md). La dirección técnica está en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md); el comportamiento anterior, en [LEGACY_GAME_DESIGN.md](LEGACY_GAME_DESIGN.md).

La escala visual, anatomía compartida y convenciones de producción de assets se definen únicamente en [ART_GUIDE.md](ART_GUIDE.md).

## Visión general

Un glotón visita un gigantesco parque gastronómico de experiencias peligrosas. Explora sus hábitats, captura y remata criaturas, recoge comida y obtiene platos que transforman su build. Objetivo de ritmo: tours estándar de unos 15–20 minutos, ampliables mediante rutas extra.

El remake no tiene score: ningún combate, recogida ni otro evento concede puntos, y no hay recompensa, vida extra ni progresión vinculada a puntuación. El score del TMX legacy es comportamiento histórico pendiente de retirar al completar la migración.

## P1 · Premisa global

«Un glotón se apunta a un tour por un gigantesco parque gastronómico de experiencias peligrosas, dispuesto a probarlo todo sin imaginar lo que habita en sus recintos».

Se elige un único personaje por run; la mini-intro del folleto funciona con cualquiera.

La motivación es absurda y sencilla: probar comida extraordinaria, no salvar el mundo. El parque contiene hábitats auténticos, artificiales o importados de lugares extraordinarios. Puede haber conexiones reales con otros universos, pero no hace falta explicarlas ahora. Sus límites y bloqueos de seguridad justifican salas independientes incluso en ambientes que parecen abiertos.

Esta premisa del parque sustituye como marco principal al tour libre entre universos; conserva su libertad temática.

Nombre y organización del parque, origen de las criaturas, motivación de los enemigos y desenlaces quedan abiertos. Una intro breve puede mostrar la oferta del parque y la glotonería del protagonista; su guion y duración no están decididos. «All you can eat… as long as you can eat» es un lema candidato, no texto final.

## P2 · Mundos y transiciones

Zonas temáticas de libertad caricaturesca: calles arcade, cavernas, bosques, mundos tecnológicos, etc. Una zona puede representar un lugar aparentemente externo sin dejar de ser un recinto del parque. La distinción entre mundo temático y área procedural se mantiene; no está fijado cuántas áreas forman un mundo ni cuántos mundos entran en una run.

Guía turístico recurrente vinculado al parque: criatura con gorro, banderilla o paraguas. Espera profesionalmente a sus clientes; su historia sigue abierta.

**Candidato narrativo:** empezar por recintos cutres con empleados disfrazados de monstruos y progresar hacia fauna auténtica, peligro y ambientes cada vez más disparatados. No es una regla de generación ni fija la historia de los empleados.

Como posibilidad para una transición entre zonas, el guía engulle al personaje y lo deja caer cómicamente en el siguiente destino. No se fija todavía una presentación única.

Entre áreas puede abrir puertas, persianas, ascensores u otros pasos; no se fija un tipo único. Las tiendas, restaurantes, máquinas expendedoras, chefs y vendedores clandestinos encajan como servicios o actividades del complejo.

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

Mecánicas de navegación específicas por mundo son posibles; el wrap-around vertical de Bubble Bobble queda como opción temática, no regla universal.

## P3 · Bosses y manjares

Dirección preferida: safari culinario. Los bosses pueden ser criaturas extraordinarias o guardianes de un manjar (por ejemplo, una dragona que protege un huevo).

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

El combate conserva una base arcade de plataformas, captura y remate. Las reglas y transiciones se definen únicamente en [P7.A](#p7a--ciclo-básico-de-combate); el uso común de burbujas y las diferencias por personaje, en [P8](#p8--personajes-y-uso-compartido-de-burbujas).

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

## P6 · Tours, áreas y generación

### P6.A · Estructura y ritmo

Hipótesis NO comprometida: 3 mundos

Run = tour; mundo = destino temático del parque; área = grupo conectado de salas generadas con ambientación y catálogo de contenido coherentes; sala = arena independiente de exploración, combate o evento. Cada sala tiene un único desafío y estado aunque ocupe varios módulos en el mapa. La cantidad de áreas por mundo y mundos por run sigue abierta.

En el juego final, las salidas de una sala de combate se bloquean mientras su desafío está pendiente y se habilitan al resolverlo; tipos de sala especiales podrán tener otras reglas. Solo hay una sala activa a la vez. Al regresar durante la misma run se conservan sus cambios relevantes; el contenido exacto a persistir se decidirá al incorporarlo. La prueba inicial de navegación no incluye enemigos ni bloqueos.

Un área puede favorecer recorridos horizontales o verticales sin prohibir ramificaciones en el otro eje. Se busca una geografía legible en el minimapa, con callejones sin salida y regresos comprensibles.

Objetivo aspiracional de tour estándar: 15–20 min, aún no contrastado con contenido ni ritmo real.

Builds OP pueden ser rapidísimas; una build mediocre puede ser difícil, pero no debería forzar runs normales de ~40 min por falta de poder.

Recompensas y exploración no deben depender exclusivamente de matar bosses.

Antes de fijar cantidad de mundos/áreas, medir el tiempo real de una sala y una primera área. Aún faltan mundos, enemigos rediseñados, bosses, tiendas y generación; el ritmo no se puede estimar de forma fiable solo con la estructura teórica.

### P6.B · Progresión

Dentro de la run se exploran platos, caramelos, stats, activas y mutaciones; todavía no forman un catálogo definitivo. Un objeto puede corregir debilidades de la build. Las frutas y verduras se recogen sin efecto mientras se decide su función.

Entre runs: candidatos a desbloqueo son personajes, objetos, destinos, eventos y rutas. No se ha decidido progresión permanente de stats.

Final principal y desenlaces alternativos se trabajarán al desarrollar historias/lore.

### P6.C · Mapa modular y salas artesanales

La referencia conceptual es la separación de *The Binding of Isaac* entre cuadrícula del área, huella de sala, posiciones de puertas, layouts artesanales y minimapa. No implica reproducir su algoritmo ni igualar su escala.

El generador coloca salas en una cuadrícula de **módulos lógicos 1×1** con vecinos N/S/E/O. Un módulo no equivale a una sala. Las plantillas actuales se construyen con módulos de tamaño físico estándar y pueden recortar su área jugable mediante máscaras de exclusión; así se obtienen salas de distintas formas sin cambiar su huella lógica. La ocupación modular determina su posición y sus posibles vecinos en el mapa, no obliga a alinear físicamente las puertas de salas distintas. El tamaño y las máscaras de las plantillas actuales se especifican en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#autoría-modular--contrato-inicial-de-huellas-y-conectores).

La huella es un conjunto conexo de módulos: admitir 1×1, 1×2, 2×1, 2×2 y L con sus variantes diseñadas. No girar automáticamente plataformas o TMX jugables. Una L deja un hueco lógico donde puede colocarse otra sala. Los límites entre módulos de la misma sala no crean paredes ni puertas. Solo se carga y simula una sala física a la vez, así que sus medidas en tiles no tienen que alinearse con las de sus vecinas.

Cada plantilla declara conectores disponibles mediante **módulo local + lado exterior N/S/E/O + posición física de acceso en la sala**. Como máximo hay un conector por lado de cada módulo; una sala 2×2 puede, por ejemplo, tener dos conectores oeste frente a dos salas 1×1 distintas. No hay conector exterior en una arista compartida por dos módulos de la misma sala. Como regla inicial, todos los pares de conectores compatibles que queden enfrentados entre módulos de salas vecinas se enlazan, incluso si forman un bucle. La mera vecindad sin ese par no crea conexión. Los conectores sin pareja quedan cerrados con geometría válida. Las conexiones activas son bidireccionales y estables durante la run.

La posición física de una puerta pertenece a su plantilla y no tiene que coincidir en píxeles con la de la sala vecina. Al cruzarla se carga la otra sala y se coloca al personaje en un punto seguro asociado al conector de llegada. Accesos activables y rutas interiores deben poder recorrerse con el movimiento básico de los personajes, sin exigir mejoras. Se probarán conexiones laterales y verticales desde el primer prototipo de navegación.

Como criterio inicial de geometría, los accesos laterales ofrecen 3 tiles de alto (48 px) y los verticales 2 tiles de ancho (32 px). Son huecos de nivel, no tamaños de sprite; su paso real se validará con las hitboxes y el salto base. Un acceso vertical puede ser un hueco para saltar o caer, sin exigir tubo, ascensor ni interacción.

El minimapa debe mostrar huellas modulares, conexiones y sala actual de forma estable. Las salas de varios módulos aparecen como una sola sala. La orientación, selección de plantillas, tamaño del área, ramas, bucles, sala inicial/final y navegación tras un boss se concretarán mediante prototipos. Antes de implementar hay que precisar coordenadas de conectores, tratamiento de los no utilizados, llegada segura y prevención de transiciones inmediatas de vuelta.

La preferencia anterior por probar solo puertas laterales queda sustituida por la prueba de accesos N/S/E/O. Siguen pendientes las presentaciones visuales definitivas de puertas, secretos y salas exteriores; una sala secreta puede compartir la ambientación de su área.

### P6.D · Portales dentro de una sala

**Acordado para la primera prueba:** una room puede contener parejas de bocas ortogonales bidireccionales, independientes de las puertas entre rooms y disponibles durante el combate. Cada boca señala hacia fuera; se entra en sentido contrario. Las dos bocas deben tener el mismo tamaño, validado al compilar el TMX. Podrían representarse como tubos más adelante; no se fija ese arte ahora.

Cualquier entidad que quepa puede entrar. Una sola instancia y representación recorre la boca: se ve entrar progresivamente y no aparece en el destino hasta haberse metido entera. Entonces sale progresivamente por la otra boca. Hasta entrar entero, el avance depende de la física y del control normales y se puede retroceder. Tras el traslado, la salida es un tramo protegido: conserva la velocidad reorientada, sin gravedad, frenado, IA, acciones ni avance de estados/temporizadores hasta quedar completamente fuera. No se impone una velocidad nueva ni una pausa artificial. Los contactos con otras entidades se suspenden mientras el cuerpo atraviesa la boca.

Se conserva la posición proporcional sobre el segmento y se reorienta la velocidad según ambas bocas. La gravedad mantiene su dirección habitual fuera del tránsito. La salida debe admitir el cuerpo completo sin incrustarlo en terreno. La cámara se recoloca directamente al pasar el protagonista al destino; conserva el suavizado de pequeñas correcciones durante el movimiento normal.

**Física compartida del prototipo:** la velocidad efectiva de cada cuerpo combina movimiento propio e inercia. El control del jugador, la IA y el guiado modifican el movimiento propio; los impulsos externos afectan a la inercia. Esta no se amortigua en el aire ni por pulsar en contra: ese control solo contrarresta el movimiento total. Un contacto con terreno bloquea la componente normal y el roce disipa la tangencial; las paredes implícitas del recinto y los marcos son superficies físicas, no los contactos entre entidades. El portal conserva la velocidad efectiva como inercia reorientada, sin duplicarla ni añadir una bonificación por cruce.

La caída propia mantiene una velocidad terminal común del mundo, independiente de la inercia externa. Una caída a 200 px/s puede convertirse en 200 px/s de inercia lateral al atravesar una pareja girada; el movimiento propio se suma aparte. Los límites normales no deben borrar el componente de inercia. Las futuras fuerzas ambientales podrán usar el mismo componente, sin definir todavía corrientes ni sus reglas.

## P7 · Combate, recursos y supervivencia

### P7.A · Ciclo básico de combate

Ataque válido → captura inmediata en burbuja física → alcanzar o manipular la burbuja → remate válido → DERROTADO → evaluación del drop.

El proyectil de Nyam es un ataque con aspecto propio; su apariencia de burbujita no lo convierte en una burbuja física. Al impactar a un enemigo común capturable lo captura de un golpe, sin resistencia, Power ni daño previo acumulado. Si no impacta, al agotar su recorrido o tocar terreno se convierte en burbuja vacía, como en el flujo actual y el legacy. El arte del proyectil debe distinguirlo de la burbuja física.

Vocabulario de diseño compartido: NORMAL, ENFADADO, ATURDIDO y DERROTADO. Timeout es un evento, no un estado. Son estados conceptuales; no obligan a una arquitectura exclusiva: ENFADADO puede coexistir con otros comportamientos del enemigo.

Transiciones de referencia: NORMAL → ENFADADO; NORMAL/ENFADADO → ATURDIDO; ATURDIDO → ENFADADO al escapar por timeout; ATURDIDO → DERROTADO por remate válido.

Se mantiene la utilidad de las burbujas como apoyo en plataformas. El prototipo incluye burbujas ambientales generadas por emisores de sala: vacías, de pinchos y de tornado. Comparten la física de las demás burbujas y siguen los attractors, sin pasillos de AIR. Los efectos especiales se reutilizan del legacy y quedan pendientes de refinar. La autoría y los parámetros provisionales están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#emisores-de-burbujas-en-rooms-json); el estado de validación, en [PROTOTYPE.md](PROTOTYPE.md#emisores-de-burbujas--primera-prueba-desktop-validada).

Prototipo inicial: cuando una captura expira, el enemigo escapa y pasa a ENFADADO. Es una regla de prueba, no una reacción universal definitiva; las especies podrán reaccionar de otra forma más adelante. No hay resistencia que restaurar.

El enemigo aturdido queda capturado dentro de una burbuja, sin necesitar un estado conceptual adicional. Una burbuja no derrota por sí sola: la derrota exige un remate válido.

Reglas de interacción acordadas y probadas en el prototipo:

- Una burbuja puede estar vacía o contener un enemigo; ambas comparten movimiento, contacto y estallido. Las capturas no se representan como caramelos.
- Al avanzar lateralmente, en suelo o aire, el protagonista desplaza las burbujas que toca para reunirlas; no las lanza con un impulso lateral. Una burbuja que llega lateralmente al protagonista quieto lo empuja. La compresión contra terreno o contra un cluster demasiado denso acumula presión hasta el estallido; agrupar con espacio libre no lo hace. Los impactos suficientemente fuertes pueden romperlas directamente.
- Desde abajo, el contacto suave empuja y un impacto fuerte revienta. Quedarse quieto no genera presión por sí solo; una compresión que aumente demasiado la densidad sí puede generarla.
- Al caer sobre una burbuja, mantener salto permite rebotar conservándola; sin salto se revienta.
- Las burbujas pueden solaparse para formar clusters, sin separarse automáticamente ni fusionarse. Cada una conserva su cautivo y temporizador. La densidad mide el solapamiento local: estar denso no provoca estallidos por sí solo; la presión aparece al intentar comprimir más allá del límite. Esta interacción está en prueba y requiere validación jugable.
- Un estallido se propaga entre burbujas en contacto, con una tolerancia técnica mínima; las paredes bloquean la conexión. La propagación no depende de qué haya provocado el estallido. Actualmente el protagonista es quien inicia los estallidos.
- Tocar una pared por sí solo frena la burbuja, sin romperla. Disparar sin espacio contra una pared puede reventarla por compresión contra el propio protagonista.
- Expirar es distinto de estallar: elimina la burbuja, libera al cautivo si lo tiene y no inicia cadenas ni remata otras capturas.
- El contacto de un enemigo con una burbuja existente, vacía, ocupada o ambiental, no constituye un ataque válido y nunca lo captura por sí solo.

La sala queda con el combate resuelto cuando no quedan enemigos libres ni cautivos. La comida, los pickups y las burbujas vacías pendientes no lo bloquean. En las salas de combate del área modular, las salidas enlazadas permanecen cerradas hasta resolver el combate, incluidos los cuerpos derrotados pendientes de aterrizar y terminar su desaparición. Entonces se abren y permanecen abiertas al regresar; las salas vacías permiten salir desde el inicio. Otras reglas de acceso por tipo de sala quedan para futuras iteraciones. No hay mensaje, WIN, avance automático ni premio por convertir aire en verduras.

### P7.B · Ataque libre y comida común

El ataque básico no consume salivación ni otro recurso. Mantener pulsado dispara conforme a la Cadence base. Las burbujas vacías pueden servir de apoyo en plataformas; no se recogen para recargar ataques.

Frutas y verduras siguen apareciendo como drops y conservan su vuelo, aterrizaje y física. Al tocarlas, se comen y desaparecen siempre, sin curar, recargar recursos, modificar stats ni conceder puntos. Sus identificadores y arte se conservan mientras se decide su función futura.

### P7.C · Supervivencia: cuatro dientes

Concepto: cuando el protagonista se queda sin dientes, no puede continuar comiendo en el tour. Los cuatro tipos previstos se describen abajo; el prototipo empieza con **tres contenedores normales llenos**, no cuatro. Límite provisional: ocho espacios en total.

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
- No hay invencibilidad ni bloqueo inicial al entrar en la sala JSON. Tras recibir daño sí existe una ventana de invulnerabilidad, de duración provisional.

Los dientes pueden aparecer al rematar enemigos, nunca por capturar o escapar. Las probabilidades y cantidades iniciales son de prueba. Colmillo e implante son contenido acordado para incorporar después de validar la base, no ideas descartables. No se han definido medias piezas para esos otros tipos.

Representación provisional: cuadrados con borde blanco, interior oscuro para contenedor vacío, blanco para vida normal y beige verdoso para caries; relleno por mitades. Se usa en pickups y en el HUD arriba a la izquierda. El arte definitivo sigue pendiente. La secuencia y los valores de implementación viven en [PROTOTYPE.md](PROTOTYPE.md).

### P7.D · Estadísticas y atributos

| Stats candidatas universales (5) | Ámbito por definir |
| --- | --- |
| Speed | Movimiento |
| Cadence | Frecuencia de ataque |
| Shot Speed | Velocidad del proyectil de ataque |
| Luck | Probabilidades |
| Bubble Duration | Tiempo de vida de la burbuja, con mínimo jugable |

No reintroducir Power, resistencia general ni salivación como stats del prototipo. Vida máxima/espacios de salud siguen siendo una capacidad distinta. Los efectos exactos de estas candidatas sobre Gluty y Tfly quedan abiertos.

Size y Range dejan de ser stats universales. Tamaño de personaje/burbujas, longitud de la lengua, empuje y trayectorias especiales pueden cambiar mediante efectos concretos.

Bubble Duration no obliga a que el temporizador del enemigo aturdido sea idéntico al de una burbuja vacía; el ATURDIDO mantiene su propia lógica.

No permitir que mejoras/penalizaciones de salto hagan imposible acceder a salidas obligatorias con el movimiento base.

## P8 · Personajes y uso compartido de burbujas

Los personajes comparten la física de burbujas, pero pueden tener ataques y formas de remate diferentes; las salas obligatorias siguen siendo transitables con el movimiento base. Esta iteración solo prueba a Nyam.

| Personaje | Ataque y generación | Rasgo propio |
| --- | --- | --- |
| Nyam | Lanza un proyectil; si falla, este se convierte en burbuja vacía. | Captura de un impacto válido y remate por contacto. |
| Gluty | Lengüetazo. | Posible remate a distancia con lengua; reglas exactas pendientes. |
| Tfly | Aleteo. | Posible empuje o remate de burbujas contra superficies; reglas exactas pendientes. |

Burbujas vacías y con enemigo usan una entidad de burbuja común, con propiedades generales y mutaciones compartidas. Durante la captura, la burbuja posee la instancia del enemigo y suspende su actualización y colisiones independientes; escapar devuelve esa misma instancia al mundo y rematar la resuelve una sola vez. La frontera técnica se documenta en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#runtime-json-implementado).

Las formas concretas de remate de Gluty y Tfly, incluido el posible empuje de burbujas de Tfly contra superficies, siguen abiertas y no forman parte de la prueba de Nyam.

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

## P9 · Objetos, pools y kit mínimo de prototipo

### P9.A · Comida, bebidas y economía

| Familia | Función / estado |
| --- | --- |
| Frutas | Drops que se comen sin efecto por ahora; función futura pendiente. |
| Verduras | Drops que se comen sin efecto por ahora; función futura pendiente. |
| Caramelos | Subidones temporales conocidos: ventaja intensa + efecto secundario cómico. Cada variedad tiene temporizador independiente; se solapan. Envoltorio sorpresa elige uno de los efectos conocidos. |
| Refrescos agitados | Consumibles relativamente escasos; se colocan a los pies y explotan tras aviso. Herramienta ofensiva y para abrir caminos. |
| Platos preparados | Pasivas de estadísticas y mutaciones; identidad gastronómica se asignará después de definir los efectos. |
| Cócteles | Objetos de una pool especial de coctelería, no clase mecánica exclusiva. |
| Tickets | Vales oficiales del parque válidos en todas sus zonas; economía aún sin implementar. |
| Aires | Elementos ambientales; los efectos especiales (tornado, pinchos, etc.) podrán reutilizarse como mutaciones o activas. |

Presentación de recompensas acordada para el prototipo: al rematar, el cuerpo del enemigo sale en parábola, gira y puede rebotar en los límites laterales de la sala, atravesando su geometría interior. Es un efecto visual breve que se desvanece, sin IA, colisiones de combate ni espera para resolver al enemigo.

Los drops sorteados salen simultáneamente, cada uno con su propia parábola y giro, más exagerados que el cuerpo. Rebotan en los límites exteriores, atraviesan la geometría interior al subir y aterrizan sobre la primera superficie cruzada al caer. Durante el vuelo son una presentación visual: no se recogen ni chocan con entidades. Al aterrizar se convierten en comida o pickups físicos y pueden recogerse. Si no hay recompensa, solo sale el cuerpo: no se transforma más tarde en comida.

Los perfiles de drops pueden variar por tipo de enemigo, con un perfil común de respaldo. El efecto de la familia recogida es independiente del enemigo de procedencia. Dificultad, Luck y otros criterios futuros no tienen reglas implementadas todavía; disponer de perfiles no autoriza a inventarlas. Los pickups usan IDs numéricos explícitos y estables, independientes de sus nombres provisionales.

Refrescos: propuesta de explosión circular de 1,5 tiles, bloqueada por obstáculos; rompe tiles destructibles y accesos/cofres específicos. Una explosión no atraviesa los tiles que acaba de destruir.

Hay obstáculos rompibles señalizados y paredes secretas aparentemente normales. No se contemplan reacciones en cadena por defecto.

Se retiran los boosts de oruga/huevo como mascotas asociadas a Tfly/Gluty; sus sprites podrán reutilizarse.

### P9.B · Tipos de objeto, pools y calidad

Tipos: pasivas permanentes, pasivas temporales y activas recargables, preparadas manualmente.

Los objetos sueltos (`FREE`) caen y chocan entre sí. Las frutas y verduras se recogen siempre, aunque hoy no produzcan efecto; los pickups con efecto condicionado permanecen si no pueden aplicarse. El protagonista atraviesa los objetos no recogibles desplazándolos gradualmente, sin usarlos como plataformas ni quedar bloqueado. Los enemigos ignoran los objetos sueltos.

Los objetos anclados (`ANCHORED`) conservan su posición relativa a un soporte, como un pedestal o un cofre. No se empujan por separado: si el soporte se mueve, se mueven con él. Un objeto anclado que no se pueda recoger bloquea al protagonista. Esta categoría tiene soporte de colisión, pero todavía no hay contenido JSON de pedestales o cofres. Los futuros refrescos/bombas interactuarán con protagonista, enemigos y objetos `FREE`; su comportamiento jugable aún no está implementado en JSON.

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

## Próximos temas de diseño

**Pendiente:** balance definitivo de valores, duraciones, probabilidades y distribución de dientes; escala de daño y drops por dificultad/contexto; HUD y arte definitivos. El prototipo ya fija una regla de derrota, medias piezas y una representación temporal, sin convertir sus números en balance final.

**Pendiente tras P10:** diseñar enemigos y bosses, incluidas las reacciones por especie al escapar. Generación y navegación tienen dirección acordada en P6.C, pero sus reglas concretas y la duración efectiva de las runs requieren prototipos.
