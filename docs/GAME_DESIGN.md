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

Todo sucede en un gigantesco parque temático subterráneo, abandonado hace mucho tiempo. Las criaturas supervivientes de sus diferentes áreas han formado barrios, sociedades y ecosistemas entre las antiguas instalaciones. El parque ya no funciona como tal: sus habitantes han hecho de él su mundo.

Nyam es un chiquitín adorable y glotón que habita este lugar. No pretende salvar el mundo, descubrir su origen ni resolver el misterio del parque: simplemente tiene que buscarse la vida. El hambre le empuja a salir; la glotonería es un rasgo de personalidad, no la explicación de todo el universo.

Se elige un único personaje por run. Nyam, Gluty y Tfly son variantes del protagonista: comparten su lugar en la premisa y el arranque narrativo, con apariencia, personalidad y habilidades propias. No implica que sean compañeros que coexisten ni transformaciones literales de Nyam; no es necesario explicar su relación dentro del mundo.

### Comienzo, tono y narrativa

La primera room de cada run representa el hogar del protagonista. Contiene al personaje, el cadáver de quien había sido su dueño, mentor o cuidador, y algunos drops junto al cuerpo. Su identidad, relación exacta y circunstancias de la muerte quedan abiertas. El tratamiento de esta escena y la intro se resolverán al final del desarrollo; esta premisa no amplía el alcance inmediato del prototipo.

El tono combina criaturas adorables y un mundo hostil, humor absurdo, negro y grotesco, decadencia y caricatura. La narrativa será visual: cinemáticas breves al inicio y al final, escenarios, personajes y detalles ambientales. No habrá conversaciones ni exposición narrativa mediante textos; se conservan los textos funcionales de objetos y gameplay. Mostrar hechos sin explicar necesariamente su significado, confiando en la interpretación del jugador.

Quién construyó el parque, por qué era subterráneo, qué provocó su abandono, qué existe fuera, el origen del protagonista y su destino final son incógnitas deliberadamente abiertas. No es necesario resolverlas para desarrollar el juego.

Esta premisa sustituye al parque gastronómico operativo y su tour turístico. El folleto, el guía recurrente y la progresión de empleados disfrazados a fauna real dejan de formar parte de la dirección vigente.

## P2 · Áreas y transiciones

La primera área es **The Lobby**, identificada como `the_lobby` en los datos y `THE_LOBBY` en código.

Las áreas representan diferentes barrios y ecosistemas subterráneos del antiguo parque, con libertad temática: calles arcade, cavernas, bosques, zonas tecnológicas, etc. Algunos son salvajes; otros tienen sociedades más civilizadas. Unos conservan las instalaciones originales y otros han sido transformados por sus habitantes. En todos puede haber enfrentamientos. Comparten pasado y geografía sin exigir una apariencia uniforme.

Las rooms corresponden a antiguos recintos e instalaciones. Los enemigos son habitantes salvajes o civilizados; los bosses, grandes criaturas o habitantes singulares. Comerciantes locales, espacios olvidados y recorridos alternativos encajan en este mundo. La expresión visual del antiguo parque se concretará en el diseño artístico.

La organización de cada área temática y sus rooms se define en P6. Las transiciones pueden usar puertas, persianas, ascensores u otros pasos, sin fijar una presentación única. Los portales podrían ser tecnología heredada del parque, pero esa justificación sigue siendo candidata.

**Posibilidad narrativa:** rutas entre áreas que determinen historias y desenlaces distintos, independientemente de la build. Cada recorrido podría revelar fragmentos del pasado, incluso interpretaciones aparentemente contradictorias. No se fija todavía árbol de rutas, revelaciones ni finales.

Mecánicas de navegación específicas por área son posibles; el wrap-around vertical de Bubble Bobble queda como opción temática, no regla universal.

## P3 · Bosses y manjares

Los bosses pueden custodiar manjares (por ejemplo, una dragona que protege un huevo).

El boss entrega una recompensa gastronómica que afecta a la build. No hay crafting.

Los chefs funcionan mejor como locales/encuentros especiales, no como requisito para todos los bosses.

Los nombres, criaturas y manjares absurdos se decidirán por área.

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
| Tienda | Comida rápida, vending o food truck acorde al área; opción común |
| Restaurante — chef | Platos especiales de la pool Chef; detalles de acceso y descuentos pendientes. |
| Restaurante — contenedores | Sobras peligrosas: posible coste de vida y objetos potentes; excluye entrar al chef |
| Vendedor clandestino | Gabardina, ítems de diversas pools; coste en salud o mucho dinero |
| Repartidor interdimensional | Pedido desde teléfono/cabina; entrega idealmente en la sala del teléfono |

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

## P6 · Runs, áreas y generación

### P6.A · Estructura y ritmo

Hipótesis NO comprometida: 3 áreas

Una run es el recorrido del protagonista por un área. Una room es un recinto continuo de simulación y combate. Solo se simula la room visitada y las puertas exteriores se habilitan cuando se resuelve su combate.

Al salir y volver a entrar, un encuentro pendiente se reinicia. Una room resuelta conserva su estado. Los drops pendientes, incluidos los que siguen en vuelo, se conservan. Se registra la evaluación de recompensa de cada enemigo aunque no produzca un drop, y reiniciar el encuentro no permite repetir el sorteo.

Se busca una geografía legible en el minimapa, con callejones sin salida y regresos comprensibles. El minimapa compacto se centra en la room actual y recorta el recorrido a su alrededor. Las rooms normales comparten una apariencia neutra, las altas conservan una silueta continua y la actual se resalta. Mantener el control de ampliación muestra el recorrido completo en el centro de la pantalla; al soltarlo vuelve la vista compacta. Por ahora ambas vistas revelan todo el recorrido; las reglas de descubrimiento quedan para otra iteración.

Objetivo aspiracional de run estándar: 15–20 min, aún no contrastado con contenido ni ritmo real.

Builds OP pueden ser rapidísimas; una build mediocre puede ser difícil, pero no debería forzar runs normales de ~40 min por falta de poder.

Recompensas y exploración no deben depender exclusivamente de matar bosses.

Antes de fijar la extensión del recorrido, medir el tiempo real de una room y de un primer recorrido conectado. Aún faltan áreas, enemigos rediseñados, bosses, tiendas y generación; el ritmo no se puede estimar de forma fiable solo con la estructura teórica.

### P6.B · Progresión

Dentro de la run se exploran platos, caramelos, stats, activas y mutaciones. Un objeto puede corregir debilidades de la build. Los efectos de cada familia pertenecen a [P9.A](#p9a--comida-bebidas-y-economía).

Entre runs: candidatos a desbloqueo son personajes, objetos, destinos, eventos y rutas. No se ha decidido progresión permanente de stats.

Final principal y desenlaces alternativos se trabajarán al desarrollar historias/lore.

### P6.C · Mapa modular y salas artesanales

La base actual `1×1` mide **12×6 m de interior** (24×12 tiles de 0,5 m) y ocupa una casilla del minimapa. La variante vertical `1×2` mide **12×12 m** (24×24 tiles) y ocupa dos casillas contiguas. Ambas conservan la escala física de actores, sus velocidades y el tamaño de las tiles. Las rooms anteriores de 36×16 se compactan para reducir los tiempos de recorrido. La cámara encuadra la room base con su marco completo y sigue a Nyam en las salas que superan ese encuadre.

Cada recorrido empieza en una room de tipo `intro` y continúa con rooms de tipo `common`. El generador elige la intro entre las disponibles con la seed. El generador coloca rooms diseñadas a mano y elige sus poblaciones con una seed. Una room alta puede tener accesos laterales a distintas alturas. Se enlazan las puertas exteriores compatibles de las casillas vecinas. Dos rooms que comparten un lateral del minimapa deben tener al menos una conexión entre ellas; tocarse por una esquina no exige conexión. Si comparten varios módulos, basta un paso entre ambas rooms. Solo aparecen puertas para los enlaces que existen en esa distribución; los demás accesos potenciales se presentan como pared continua. Cada encuentro debe poder resolverse desde sus accesos habilitados con las capacidades básicas del protagonista. La geometría, los enemigos disponibles y los atajos pertenecen a cada pieza. El [contrato de autoría y generación](REMAKE_DIRECTION.md#catálogos-de-área-y-compilación) describe la implementación.

### Movimiento y terreno — prueba provisional

El salto desde el suelo conserva la agilidad horizontal y el control aéreo. La prueba actual ajusta su altura objetivo a **1 m desde los pies**, para favorecer el uso del doble salto en bordes y evitar alcanzar involuntariamente la plataforma superior. Las capacidades de locomoción base se mantienen conocidas por personaje para diseñar recorridos obligatorios accesibles; las ventajas innatas pueden abrir atajos. Las alturas observadas en una prueba no son una plantilla para todas las rooms.

Nyam puede agacharse con apoyo. La postura reduce su altura a la mitad con los pies fijos y limita su marcha al 50 % de la velocidad normal. Al soltar el control, saltar o perder el apoyo, se incorpora. No hay entrada automática en huecos bajos.

El terreno visual y sus bordes finos no implican bloqueo. Cada celda física combina caras independientes: TOP sostiene al caer, deja atravesar al subir y permite bajar manteniendo abajo y pulsando salto. LEFT bloquea entrar desde la izquierda y RIGHT desde la derecha. Cualquiera de las combinaciones con TOP permite bajar del apoyo actual; las caras laterales siguen activas. La misma pulsación puede aterrizar sobre la siguiente superficie inferior, sin atravesarla. No hay cara física inferior. Los límites del recinto siguen conteniendo a los actores.

Cada salto normal, incluido el rebote sobre una burbuja, habilita un doble salto. Una nueva pulsación aérea de salto lo consume al tocar una zona de apoyo. Cada tile con TOP ofrece toda su celda de 0,5×0,5 m (16×16 px). Si la misma tile tiene LEFT, añade una zona exterior de 0,25×0,5 m (8×16 px) pegada al lado izquierdo; RIGHT añade la equivalente a la derecha. Las zonas son acumulativas. Las caras laterales sin TOP y los bordes puramente visuales no generan apoyos.

El doble salto inicia un nuevo ascenso con altura objetivo de **1,2 m** y conserva el movimiento horizontal. Todos los apoyos comparten la carga. Una pulsación fuera de ellos conserva la carga, y mantener el botón permite seguir rebotando sobre burbujas. Para un canto vertical, el contacto se mide con el 35 % lateral de la caja de Nyam en la dirección del movimiento pedido, o hacia donde mira si no pulsa una dirección.

Nyam también puede rebotar en un canto al caer tras salir caminando de un apoyo. El rebote admite una pulsación hasta 0,06 s antes de tocar la franja o hasta 0,06 s después de dejarla. Se retiran las reglas particulares de SLAB y la entrada asistida por huecos bajos.

Ataques enemigos con preparación/ejecución/recuperación quedan para una iteración posterior.

El alcance ofensivo y las habilidades de movimiento de cada protagonista se definen en [CHARACTERS.md](CHARACTERS.md).

### P6.D · Portales dentro de una sala

Una room puede incluir una pareja de portales bidireccionales como atajo interno, disponible durante el combate. Por ahora solo Nyam puede usarla. Al [interactuar](REMAKE_DIRECTION.md#controles-y-consola) con más de la mitad de su caja de colisión solapada con la boca, Nyam entra en un tránsito breve y reaparece con el cuerpo centrado en la boca de destino. Durante la pausa se suspenden su movimiento y sus contactos. La salida requiere espacio libre y la cámara se coloca en el destino. Otra entrada requiere una pulsación nueva.

Las puertas frontales comparten el gesto y el umbral de solape, y comunican rooms. Las puertas laterales se cruzan caminando. La forma y orientación de las bocas se definen en el [contrato de autoría](REMAKE_DIRECTION.md#portales-internos--autoría-y-runtime).

**Física compartida del prototipo:** la velocidad efectiva de cada cuerpo combina movimiento propio e inercia. El control del jugador, la IA y el guiado modifican el movimiento propio; los impulsos externos afectan a la inercia. Esta no se amortigua por el mero paso del tiempo en el aire ni por pulsar en contra: ese control solo contrarresta el movimiento total. Un contacto con terreno bloquea la componente normal y el roce disipa la tangencial; las paredes implícitas del recinto y los marcos son superficies físicas. Los contactos entre entidades no aplican ese roce. Si un contacto detiene o invierte el movimiento en un eje, debe resolver también su inercia normal: al rebotar sobre una burbuja se cancela la caída previa antes de iniciar el salto, conservando la inercia horizontal. Las criaturas terrestres y Nyam respetan las caras de colisión de las tiles. Las burbujas, las moscas negras y verdes y la líder roja consideran ocupada toda tile con colisión normal, también durante el empuje. Las seguidoras rojas atraviesan el terreno interior al orbitar y volver a su puesto, conservando el perímetro de la sala; su organización se describe en [Criaturas](CREATURES.md#navegación-aérea). Las variantes naranjas SOFT conservan las mismas caras para Nyam, las criaturas terrestres y los disparos, pero dejan pasar a las moscas, las burbujas, las latas y sus explosiones. Los actores diseñados para atravesar terreno pueden conservar únicamente la colisión del perímetro de la sala.

La gravedad contrarresta primero la inercia vertical ascendente; una vez consumida, acelera la caída propia.

La caída propia mantiene una velocidad terminal común del área, independiente de la inercia externa. Los límites normales no deben borrar el componente de inercia. Las futuras fuerzas ambientales podrán usar el mismo componente, sin definir todavía corrientes ni sus reglas.

## P7 · Combate, recursos y supervivencia

### P7.A · Ciclo básico de combate

El Beam y la saliva atraviesan las plataformas y las caras sueltas en cualquier dirección. Los bloques sólidos y los límites de la sala detienen ambos disparos. El Beam se convierte en burbuja vacía al alcanzar su límite de distancia o topar con un obstáculo. El Beam aplica desgaste al acertar y captura a la criatura cuando el impacto agota su resistencia, incluidos los Walkers explosivos. Los bosses quedan excluidos de la captura por diseño. Si la captura falla, se resuelve la derrota de la criatura. El cautivo queda suspendido y sigue contando para el encuentro. Agotar la resistencia de una criatura libre la derrota o activa su reacción de derrota propia. Una criatura vulnerable puede recibir un impacto por ataque a la cadencia del protagonista. El destello y la vibración son visuales. Cada especie conserva sus reacciones propias al desgaste. Las burbujas físicas sirven para rebotar y encadenar estallidos y no infligen daño. Las criaturas con daño de contacto hieren a Nyam cuando su cuerpo se solapa con una zona vulnerable, incluso durante la recuperación de una carga. Las criaturas neutrales pueden tocarlo con seguridad. Los valores de resistencia y los efectos de ataques concretos están en el [documento de criaturas](CREATURES.md#criaturas-implementadas).

La autoría de emisores y el alcance de las variantes están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#emisores-de-burbujas).

Al reventar una burbuja ocupada, el cautivo es derrotado. Si la burbuja caduca, recupera el 50 % de su resistencia máxima y sale enfadado durante 10 s, identificado con un tinte rosa. El enfado modifica su instinto: aumenta en 0,15 la probabilidad direccional de sus decisiones. El [Luck de Nyam](CHARACTERS.md#stats-y-valores-iniciales) también modifica esa probabilidad. El enfado no cambia el daño ni añade ataques. Volver a capturarlo termina el enfado. Al ser derrotada, la criatura sale despedida girando. Al tocar suelo queda en pose de derrota y se desvanece. El vuelo deja que aparezcan las recompensas y se resuelva la sala en el momento de la derrota.

Reglas de las burbujas físicas:

- La burbuja estalla si el protagonista la alcanza por arriba o por abajo. Las criaturas libres pueden cruzarla. Saltar desde abajo también la revienta si las cajas ya se solapaban. Al caer encima manteniendo salto, el protagonista rebota y la burbuja sigue activa. Si cae sin mantener salto, la revienta. El Beam y los pickups pueden atravesarla.
- El protagonista empuja una burbuja lateralmente cuando avanza de frente contra ella. Si la alcanza de espaldas o la sigue empujando contra una pared, la revienta. También estalla si el empuje la desplaza un metro seguido por encima del umbral de velocidad. Soltar el empuje, cambiar de sentido o bajar del umbral reinicia ese recorrido.
- Las burbujas pueden solaparse y cada una conserva su temporizador. Un estallido alcanza a las burbujas solapadas que estén conectadas sin una pared por medio. Cada burbuja golpea a sus vecinas tras un intervalo breve, de modo que la cadena se ve como un efecto dominó.
- Una pared frena a la burbuja. Si se agota su tiempo de vida, desaparece sin iniciar una cadena.

Cada área queda resuelta cuando no quedan enemigos vivos. La comida, los pickups y las burbujas vacías pueden permanecer al abrirse las salidas enlazadas. Las salidas siguen abiertas al regresar y las salas vacías permiten salir desde el inicio. El [estado de reentrada](#p6a--estructura-y-ritmo) conserva el registro de recompensas.

### P7.B · Ataque libre y comida común

El ataque principal de Nyam dispara el Beam a la cadencia del [kit de Nyam](CHARACTERS.md#ataque-principal). Las burbujas vacías pueden servir de apoyo en plataformas; no se recogen para recargar ataques.

La recogida de comida se describe en [P9.A](#p9a--comida-bebidas-y-economía).

### P7.C · Supervivencia: cuatro dientes

Concepto: cuando el protagonista se queda sin dientes, no puede continuar la aventura. Los cuatro tipos previstos se describen abajo; el prototipo empieza con **tres contenedores normales llenos**, no cuatro. Límite provisional: ocho espacios en total.

Para normales y caries se acuerdan medias piezas: salud y pickups pueden representar medio diente o uno entero. El daño básico inicial es medio diente; sus cantidades y futura escala se ajustarán por configuración y contexto de partida.

| Diente | Efecto acordado |
| --- | --- |
| Normal | Vida recuperable. Al perderlo queda el contenedor/base vacío, que puede rellenarse. |
| Caries | Protección temporal, divisible en mitades. La parte consumida desaparece; no deja contenedor. |
| Colmillo | Protege de un golpe; si el daño fue melee, responde con un mordisco automático. Luego desaparece. Potencia pendiente. |
| Implante | Diente en formación: al cambiar de área o al conseguir otro implante pasa a diente normal. |

La grasa protectora y el aumento de tamaño corporal como mecánica quedan descartados.

Reglas acordadas para normales y caries:

- El daño consume primero las caries; después, la vida normal. Los contenedores normales se conservan incluso vacíos.
- El pickup normal rellena vida en contenedores existentes; no crea contenedores nuevos.
- La caries añade protección en espacios adicionales disponibles, sin sustituir contenedores normales vacíos. Dos medias caries comparten un cuadrado; al agotarse desaparece su espacio.
- El límite cuenta contenedores normales, estén llenos o vacíos, y los espacios ocupados por caries. No se supera la capacidad; un pickup que no aporta nada permanece en la sala. Si solo cabe parte de una pieza entera, se aplica esa parte y se consume el pickup.
- La run termina al no quedar ninguna mitad de vida normal ni caries, aunque queden contenedores vacíos. Se desactivan los controles y se deja una espera de presentación con la animación de muerte antes de mostrar Game over; no hay respawn ni consumo de vidas persistentes legacy.
- No hay invencibilidad ni bloqueo inicial al entrar en la sala. Tras recibir daño sí existe una ventana de invulnerabilidad, de duración provisional.

El origen de los drops se describe en [P9.A](#p9a--comida-bebidas-y-economía). Colmillo e implante son contenido acordado para incorporar después de validar la base, no ideas descartables. No se han definido medias piezas para esos otros tipos.

El HUD arriba a la izquierda y los pickups usan muelas con contorno oscuro: marfil para vida normal, verde amarillento con manchas para caries y silueta oscura para contenedor vacío. Las medias piezas tienen un borde de rotura propio. En el HUD, medio diente normal conserva el contenedor vacío debajo; la caries solo muestra la protección restante. La validación vive en [PROTOTYPE.md](PROTOTYPE.md).

### P7.D · Estadísticas y atributos

Los valores base y las reglas de aplicación de los stats pertenecen a [CHARACTERS.md](CHARACTERS.md#stats-y-valores-iniciales). La vida máxima y los espacios de salud se describen en [Supervivencia](#p7c--supervivencia-cuatro-dientes).

### P7.E · Trampas e infraestructura del parque

Las trampas forman parte de la infraestructura común del parque. Pueden aparecer en cualquier área y combinarse en recorridos de esquiva.

- Cristales en el suelo que obligan a saltar.
- Fuego que se apaga al tercer impacto de proyectil. Las cenizas se pueden pisar sin daño.
- Intercom electrificado que alterna pulsos verdes seguros y rojos peligrosos, con el piloto apagado entre pulsos. Se esquiva saltando o agachándose según su altura.

Una explosión que alcance el fuego lo apaga. Al regresar a la sala, el fuego apagado sigue apagado y el que continúa encendido vuelve a necesitar tres impactos.

Las trampas pueden dañar a protagonistas y criaturas. Nyam conserva su [invulnerabilidad general](#p7c--supervivencia-cuatro-dientes) y las criaturas tienen un intervalo entre golpes por fuente.

Ver [referencias visuales](ART_GUIDE.md#trampas-del-parque).

## P8 · Personajes y uso compartido de burbujas

Los protagonistas comparten las reglas de [combate y burbujas](#p7a--ciclo-básico-de-combate). Sus ataques, remates y herramientas de movilidad se describen en [CHARACTERS.md](CHARACTERS.md). La prueba actual se centra en Nyam.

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

La recompensa de un actor con rol de enemigo se evalúa al confirmar su muerte, cualquiera que sea la causa. Los perfiles de drops pueden variar por tipo de enemigo, con un perfil común de respaldo. El efecto de la familia recogida es independiente del enemigo de procedencia. Dificultad, Luck y otros criterios futuros no tienen reglas implementadas para los drops todavía; disponer de perfiles no autoriza a inventarlas.

Los refrescos recogidos aumentan el inventario de la run, visible debajo de los dientes, hasta un máximo de 99. Al alcanzar el límite, los pickups permanecen en la sala. Al usar uno, se coloca a los pies de Nyam hacia donde mira, cae por gravedad y puede empujarse. La lata se agita y expulsa espuma hasta explotar. Los valores provisionales son 3 refrescos iniciales, 1,5 s de mecha, medio diente de daño a Nyam y 12 puntos de desgaste a las criaturas, que mueren al agotar su resistencia. La explosión se centra en la tile que contiene el centro de la lata. Afecta a esa tile y a las cuatro vecinas ortogonales libres. Basta con que una zona vulnerable ocupe parte de una de esas tiles para recibir un único impacto. Solo las tiles `SOLID` bloquean la propagación de la explosión. Los paneles destruibles adyacentes se rompen y mantienen su celda cerrada durante ese estallido. Cada lata conserva su mecha independiente. La lata trata toda tile con colisión normal como una celda sólida. Si su centro queda en una celda bloqueada al vencer la mecha, el estallido es visual y no aplica impactos. Los accesos secretos, cofres y la distribución de refrescos en las pools quedan pendientes.

Los primeros destruibles resistentes son paneles de atrezo deteriorados de una tile (0,5 m), sólidos por los cuatro lados y transitables por encima. Se rompen con una explosión, no con disparos normales, y conservan la destrucción al volver a la sala. El panel tiene variantes claras y oscuras según el área y una animación breve de fragmentos. Las paredes secretas aparentemente normales se incorporarán después.

Se retiran los boosts de oruga/huevo como mascotas asociadas a Tfly/Gluty; sus sprites podrán reutilizarse.

### P9.B · Tipos de objeto, pools y calidad

Tipos: pasivas permanentes, pasivas temporales y activas recargables, preparadas manualmente.

Los objetos sueltos (`FREE`) caen y chocan entre sí. Los pickups con efecto condicionado permanecen si no pueden aplicarse. El protagonista atraviesa los objetos no recogibles desplazándolos gradualmente, sin usarlos como plataformas ni quedar bloqueado. Los enemigos ignoran los objetos sueltos.

Los objetos anclados (`ANCHORED`) conservan su posición relativa a un soporte, como un pedestal o un cofre. No se empujan por separado: si el soporte se mueve, se mueven con él. Un objeto anclado que no se pueda recoger bloquea al protagonista. Esta categoría tiene soporte de colisión, pero todavía no hay contenido de pedestales o cofres. Los refrescos colocados (`BOMB`) caen y se separan de otros objetos desplazables. Al empujarlos, Nyam les transmite 1,35 veces su velocidad horizontal hasta un máximo de 5,625 m/s. Un empujón más lento en la misma dirección conserva el impulso que ya lleva la lata. La lata conserva el impulso al salir por un borde y se frena al tocar suelo o se detiene contra una pared. Las criaturas terrestres y las latas se bloquean por los lados. Las criaturas pueden pasar por encima y las moscas y burbujas atraviesan la lata.

Calidad/tier numérico ascendente, inicialmente 0–2 (el kit básico usa sobre todo 0–1); escalable sin nombres de categoría rígidos.

Las pools determinan procedencia (tesoro, tienda, boss, chef, contrabando y coctelería); cada pool tiene su propia distribución de calidades. Un objeto puede pertenecer a varias pools.

Según calidad y reglas configurables puede volver a aparecer un objeto al agotarse una pool. Repetición y acumulación son reglas distintas.

Bonificaciones numéricas por defecto acumulativas linealmente respecto al valor base; objetos específicos podrían modificar el propio valor base. Sin porcentajes fijados.

La comida rápida es un posible grupo temático, no una pool o una calidad: pizzas, burgers, carnes, perritos, sushi de supermercado, kebab, dürum, etc.

Posibilidades futuras relacionadas: [IDEAS.md](IDEAS.md).

### P9.C · Stats y mutaciones futuras

Las mejoras pueden modificar las [stats de los protagonistas](CHARACTERS.md#stats-y-valores-iniciales). El antiguo banco de 21 efectos queda como referencia histórica. No hay catálogo de mejoras aprobado para esta iteración.

Una mutación cuantitativa modifica stats; una mecánica añade, elimina o reemplaza habilidades o reglas. Las antiguas mutaciones de debug Burbuja Gigante y Captura Prolongada se retiran de la build actual. Las futuras mutaciones de tamaño, rebote, empuje, velocidad o remate se diseñarán y probarán por separado, sin presuponer sus números ni efectos anteriores.

### P9.D · Activas futuras

El ataque a distancia es la habilidad activa de cada protagonista. Los futuros objetos activos podrán modificar o transformar esa habilidad. El kit inicial de Nyam y las reglas de cooldown están en [CHARACTERS.md](CHARACTERS.md#activo-beam). El catálogo de efectos queda por definir.

## P10 · Percepción y criaturas

El primer bestiario se construye a partir de comportamientos sencillos. La variedad de encuentros debe surgir de combinar enemigos y geometría; cada especie no necesita una mecánica exclusiva. Los nombres son provisionales y no fijan su identidad temática ni apariencia final. Los Tenants pueden tener comportamientos adaptativos y locomoción avanzada. Los bosses pueden disponer de patrones propios, fases y mecánicas específicas.

Las familias y los comportamientos específicos de cada criatura se documentan en [CREATURES.md](CREATURES.md).

El papel de una criatura en la sala es independiente de su conducta. `roomRole = ENEMY` hace que su presencia bloquee la apertura de puertas. Una criatura con `roomRole = PREY` puede permanecer en la sala cuando se abren. Ser presa comestible o actuar agresivamente no se deduce de `roomRole`.

La personalidad de movimiento no introduce nuevas leyes físicas ni cambia sus hitboxes durante las pausas.

### Percepción y búsqueda

La percepción proporciona información; cada comportamiento decide qué hacer con ella. Las consultas sirven para cualquier entidad, incluidos aliados y neutrales. Visión, sonido y olor son canales distintos que podrán combinarse; esta primera prueba incorpora únicamente visión, sin fijar todavía cómo se propagan sonidos u olores.

La visión usa un campo triangular orientado y comprueba la oclusión por terreno. La detección requiere varios puntos visibles del cuerpo, que no tienen que ser consecutivos: permite reconocer a un personaje parcialmente expuesto sin exigir una mitad continua. Las entidades no bloquean la vista en esta prueba. La opacidad del material es independiente de sus caras de colisión física. El muestreo y su umbral provisional se documentan en el [contrato técnico de visión](REMAKE_DIRECTION.md#visión-de-actores).

### Límites de esta iteración

El prototipo utiliza decisiones locales sin navegación global ni simulación de acciones futuras. La navegación aérea de las moscas se contempla como una capacidad futura en el diseño de familias.

Los comportamientos implementados y la autoría se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ia-de-enemigos--primeros-caminantes). El alcance de las pruebas y qué se ha validado viven en [PROTOTYPE.md](PROTOTYPE.md#alcance-del-revamp).

## Próximos temas de diseño

**Pendiente:** balance definitivo de valores, duraciones, probabilidades y distribución de dientes; escala de daño y drops por dificultad/contexto; HUD y arte definitivos. El prototipo ya fija una regla de derrota, medias piezas y una representación temporal, sin convertir sus números en balance final.

**Pendiente:** continuar el diseño de enemigos y bosses, incluidas las reacciones por especie al escapar. Generación y navegación tienen dirección acordada en P6.C, pero sus reglas concretas y la duración efectiva de las runs requieren prototipos.
