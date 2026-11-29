# Nyam Nyam — Game Design

> Fuente de verdad del diseño del remake. Actualizado con el lore del parque subterráneo abandonado y la iteración de combate arcade. No describe necesariamente lo ya implementado.

## Cómo leer este documento

- **Acordado:** dirección adoptada, aunque falten valores o implementación. El texto normativo y las tablas de reglas pertenecen a esta categoría salvo indicación contraria.
- **Hipótesis / propuesta / candidato:** opción para validar; no se convierte en requisito por aparecer aquí.
- **Pendiente:** decisión todavía abierta. No debe resolverse silenciosamente al implementar.

El alcance inmediato, su secuencia y los criterios de prueba viven únicamente en [PROTOTYPE.md](PROTOTYPE.md). Las expansiones sin compromiso viven en [IDEAS.md](IDEAS.md). La dirección técnica está en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md); el comportamiento anterior, en [LEGACY_GAME_DESIGN.md](LEGACY_GAME_DESIGN.md).

La escala visual, anatomía compartida y convenciones de producción de assets se definen únicamente en [ART_GUIDE.md](ART_GUIDE.md).

## Visión general

Nyam, un pequeño glotón que acaba de quedarse solo, sale de su hogar para buscarse la vida en un gigantesco parque temático subterráneo abandonado. Explora sus barrios, captura y remata criaturas, recoge comida y obtiene platos que transforman su build. El objetivo aspiracional de duración de una run se define en P6.A.

El remake no tiene score: ningún combate, recogida ni otro evento concede puntos, y no hay recompensa, vida extra ni progresión vinculada a puntuación. El score del TMX legacy es comportamiento histórico pendiente de retirar al completar la migración.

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

La distinción entre mundo temático y área procedural se mantiene; su organización se define en P6. Las transiciones pueden usar puertas, persianas, ascensores u otros pasos, sin fijar una presentación única. Los portales podrían ser tecnología heredada del parque, pero esa justificación sigue siendo candidata.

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

## P6 · Runs, áreas y generación

### P6.A · Estructura y ritmo

Hipótesis NO comprometida: 3 mundos

Run = recorrido del protagonista; mundo = barrio o ecosistema del parque; área = grupo conectado de salas generadas con ambientación y catálogo de contenido coherentes; sala = arena independiente de exploración, combate o evento. Cada sala tiene un único desafío y estado aunque ocupe varios módulos en el mapa. La cantidad de áreas por mundo y mundos por run sigue abierta.

En el juego final, las salidas de una sala de combate se bloquean mientras su desafío está pendiente y se habilitan al resolverlo; tipos de sala especiales podrán tener otras reglas. Solo hay una sala activa a la vez. Al regresar durante la misma run se conservan sus cambios relevantes; el contenido exacto a persistir se decidirá al incorporarlo. La prueba inicial de navegación no incluye enemigos ni bloqueos.

Un área puede favorecer recorridos horizontales o verticales sin prohibir ramificaciones en el otro eje. Se busca una geografía legible en el minimapa, con callejones sin salida y regresos comprensibles.

Objetivo aspiracional de run estándar: 15–20 min, aún no contrastado con contenido ni ritmo real.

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

Se conserva la posición proporcional sobre el segmento. Solo la componente de velocidad perpendicular a la boca de entrada se reorienta hacia la salida; la componente paralela se descarta. Una boca horizontal transfiere la velocidad vertical y una vertical transfiere la horizontal. La gravedad mantiene su dirección habitual fuera del tránsito. La salida debe admitir el cuerpo completo sin incrustarlo en terreno. La cámara se recoloca directamente al pasar el protagonista al destino; conserva el suavizado de pequeñas correcciones durante el movimiento normal.

**Física compartida del prototipo:** la velocidad efectiva de cada cuerpo combina movimiento propio e inercia. El control del jugador, la IA y el guiado modifican el movimiento propio; los impulsos externos afectan a la inercia. Esta no se amortigua por el mero paso del tiempo en el aire ni por pulsar en contra: ese control solo contrarresta el movimiento total. Un contacto con terreno bloquea la componente normal y el roce disipa la tangencial; las paredes implícitas del recinto y los marcos son superficies físicas. Los contactos entre entidades no aplican ese roce. Si un contacto detiene o invierte el movimiento en un eje, debe resolver también su inercia normal: al rebotar sobre una burbuja se cancela la caída previa antes de iniciar el salto, conservando la inercia horizontal. El portal convierte únicamente la componente perpendicular de la velocidad efectiva en inercia de salida, sin duplicarla ni añadir una bonificación por cruce.

La gravedad contrarresta primero la inercia vertical ascendente; una vez consumida, acelera la caída propia. Así, salir hacia arriba no permite quedar suspendido al alcanzar el límite de caída.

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
- Al avanzar lateralmente, en suelo o aire, el protagonista desplaza las burbujas que toca para reunirlas; no las lanza con un impulso lateral. Una burbuja que llega lateralmente al protagonista quieto lo empuja. La compresión contra terreno o contra un cluster demasiado denso acumula presión hasta el estallido; agrupar con espacio libre no lo hace. Si el avance del protagonista no puede desplazar una burbuja bloqueada y la atraviesa, esta revienta sin frenar al protagonista ni pasar a su otro lado. Los impactos suficientemente fuertes pueden romperlas directamente.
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
| Tickets | Moneda candidata: tickets restaurante heredados del antiguo parque. Su justificación, aceptación y economía siguen pendientes; no están implementados. |
| Aires | Elementos ambientales; los efectos especiales (tornado, pinchos, etc.) podrán reutilizarse como mutaciones o activas. |

Presentación de recompensas acordada para el prototipo: al rematar, el cuerpo del enemigo sale en parábola, gira y puede rebotar en los límites laterales de la sala, atravesando su geometría interior. Es un efecto visual breve que se desvanece, sin IA, colisiones de combate ni espera para resolver al enemigo.

Los drops sorteados salen simultáneamente, cada uno con su propia parábola y giro, más exagerados que el cuerpo. Rebotan en los límites exteriores, atraviesan la geometría interior al subir y aterrizan sobre la primera superficie cruzada al caer. Durante el vuelo inicial no se recogen, no chocan con entidades ni atraviesan portales, igual que los cuerpos rematados. Al aterrizar se convierten en comida o pickups físicos: desde entonces pueden recogerse también en el aire y atravesar portales conforme a la física normal. Si no hay recompensa, solo sale el cuerpo: no se transforma más tarde en comida.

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

## P10 · Percepción y primer perseguidor

El primer bestiario se construye a partir de comportamientos sencillos. La variedad de encuentros debe surgir de combinar enemigos y geometría; cada especie no necesita una mecánica exclusiva. Los nombres son provisionales y no fijan su identidad temática ni apariencia final.

### Ritmo y personalidad de los primeros enemigos

| Enemigo | Comportamiento y personalidad |
| --- | --- |
| **Walker** | Pequeño y decidido: avanza en ráfagas cortas, descansa brevemente y continúa en el mismo sentido. Gira ante paredes y cae por los bordes. No persigue al protagonista. |
| **Turner** | Pequeño e inquieto: alterna ráfagas, pausas e idas y vueltas. Cambia de sentido al terminar un descanso normal, ante paredes y antes de perder el apoyo de su plataforma. La pausa posterior a un giro por obstáculo no provoca otro giro. |
| **BigWalker** | Caminante más grande y lento, de apariencia pesada: mantiene marchas largas, hace descansos más prolongados y una pausa al girar. Cae por los bordes y no persigue al protagonista. |
| **Hopper** | Caminante que intenta superar muros bajos. Se detiene para preparar el salto, conserva el rumbo en el aire y se recupera al aterrizar. Si descarta el obstáculo, gira; si choca durante el intento, gira al aterrizar. Puede caer por los bordes. |
| **Chaser** | Patrulla y utiliza la visión para localizar al protagonista. Persigue horizontalmente su última posición observada e intenta saltar muros con una respuesta más inmediata que Hopper. Un muro que no considera saltable lo detiene durante la persecución. Si pierde la pista, investiga mirando a ambos lados antes de volver a patrullar; detectar de nuevo al objetivo interrumpe la búsqueda. |

Las pequeñas variaciones de duración se eligen al empezar cada fase, no cada frame, para evitar movimientos sincronizados. Las pausas afectan al movimiento propio; no suspenden gravedad, inercia, colisiones ni contactos de combate. Los tiempos y velocidades siguen siendo ajustes de prototipo, no balance definitivo.

Todos conservan el ciclo común de captura, escape enfadado y derrota definido en [P7.A](#p7a--ciclo-básico-de-combate). La personalidad de movimiento no introduce nuevas leyes físicas ni cambia sus hitboxes durante las pausas.

### Percepción y búsqueda

La percepción proporciona información; cada comportamiento decide qué hacer con ella. Las consultas sirven para cualquier entidad, incluidos aliados y neutrales. Visión, sonido y olor son canales distintos que podrán combinarse; esta primera prueba incorpora únicamente visión, sin fijar todavía cómo se propagan sonidos u olores.

La visión usa un campo triangular orientado y comprueba la oclusión por terreno. La detección requiere varios puntos visibles del cuerpo, que no tienen que ser consecutivos: permite reconocer a un personaje parcialmente expuesto sin exigir una mitad continua. Las entidades no bloquean la vista en esta prueba. La opacidad del material es independiente de sus caras de colisión física. El muestreo y su umbral provisional se documentan en el [contrato técnico de visión](REMAKE_DIRECTION.md#visión-compartida-y-chaser).

El Chaser solo actualiza la posición conocida cuando ve al protagonista. Si queda oculto, conserva esa información durante un tiempo limitado, sin acceder a su nueva posición. Si alcanza la posición horizontal recordada mientras aún lo ve, espera. Si llega sin volver a verlo o se agota el recuerdo, al estar apoyado se detiene y mira alternativamente hacia ambos lados. Sigue observando durante esas miradas: puede retomar la persecución o, si no lo encuentra, volver a patrullar.

### Límites de esta iteración

Este bestiario no incorpora tiradores. Los saltadores todavía no buscan plataformas superiores ni cruzan huecos intencionadamente. Los portales pueden afectarles físicamente, pero no los utilizan para planificar una ruta. No hay navegación global ni simulación de acciones futuras.

Los comportamientos implementados y la autoría se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ia-de-enemigos-json--primeros-caminantes). El alcance de las pruebas y qué se ha validado viven en [PROTOTYPE.md](PROTOTYPE.md#primera-prueba-de-ia-json--caminantes).

## Próximos temas de diseño

**Pendiente:** balance definitivo de valores, duraciones, probabilidades y distribución de dientes; escala de daño y drops por dificultad/contexto; HUD y arte definitivos. El prototipo ya fija una regla de derrota, medias piezas y una representación temporal, sin convertir sus números en balance final.

**Pendiente:** continuar el diseño de enemigos y bosses, incluidas las reacciones por especie al escapar. Generación y navegación tienen dirección acordada en P6.C, pero sus reglas concretas y la duración efectiva de las runs requieren prototipos.
