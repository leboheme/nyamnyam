# Nyam Nyam — Prototipo

Fuente de verdad del **alcance inmediato y la validación**. Las reglas jugables pertenecen a [GAME_DESIGN.md](GAME_DESIGN.md); el contrato del código implementado, a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md). Actualizado el 30/11/2026 tras acordar la prueba de rooms compuestas.

## Objetivo actual — probar rooms compuestas

Las decisiones viven en [P6](GAME_DESIGN.md#p6--runs-áreas-y-generación). La composición todavía no está implementada; el primer incremento de extracción está terminado y pendiente de validación jugable. El historial de combate y navegación que sigue describe las iteraciones anteriores, no un contrato alternativo a P6.

Secuencia propuesta:

1. Separar la coordinación de pantalla del contexto de simulación de cada área, conservando el caso de una sola área.
2. Cargar una composición fija de dos piezas TMX independientes, actualizar ambas y dibujarlas con una sola cámara; validar contención y límites con el theme.
3. Conectar las mitades para Nyam y comprobar que el cruce conserva ambas simulaciones y su combate independiente.
4. Al salir de la room, reiniciar encuentros pendientes sin duplicar recompensas ni perder drops pendientes.
5. Ampliar después conectores y minimapa, y probar al menos dos poblaciones por geometría. No automatizar todavía la composición.

Segundo incremento implementado y validado exploratoriamente: desde una sala JSON, ejecutar `split` en la consola. Carga una composición fija; comprobar que Nyam permanece abajo, los enemigos de arriba se mueven y no detectan al protagonista, y nadie atraviesa el separador. F10 muestra ambas simulaciones. `stage 7` o `restart` sale del experimento y vuelve al flujo normal. El segundo incremento ya fue validado exploratoriamente por el usuario. El quinto incremento incorpora puertas y minimapa adaptado. El build completo pasó; no equivale a validar ejecución HTML/móvil.

Tercer incremento implementado; cruce validado exploratoriamente por el usuario tras corregir la aproximación al marco apoyado en el suelo: en `split`, caminar hacia la boca naranja del extremo inferior izquierdo permite pasar al extremo inferior derecho del área superior; retroceder hacia esa boca devuelve a la inferior. Comprobar cruces repetidos, disparos y salto tras cruzar, captura/escape, recogidas y conservación de los enemigos de ambas mitades. Solo Nyam puede cruzar; enemigos, proyectiles y burbujas deben seguir contenidos. Revisar el recorte visual durante la entrada en ambas mitades. El build completo pasa; no se ha lanzado la aplicación.

Cuarto incremento implementado, pendiente de prueba manual: repetir `split` simula abandonar y volver a la room completa. Derrotar solo un enemigo, dejar sus drops y repetir el comando: el encuentro pendiente debe reconstruirse, los drops deben seguir presentes y derrotar al mismo spawn no debe sortear recompensas otra vez. Comprobar también tras recoger el drop y después de varias reentradas. Limpiar una mitad por completo, esperar a que termine el vuelo/desaparición y repetir `split`: esa mitad debe seguir resuelta aunque la otra se reinicie. Cruzar el portal entre mitades no reinicia ninguna. La salud se conserva. `stage`/`restart` abandonan y descartan este experimento aislado; no son una prueba de persistencia entre rooms conectadas. `core:compileJava` pasa.

Quinto incremento implementado y validado exploratoriamente por el usuario: `split` carga dos casillas, cada una con dos áreas. Las puertas derechas de la primera enlazan con las izquierdas de la segunda, mitad inferior con inferior y superior con superior. Cada puerta enlazada pasa de roja a verde solo al resolver su área; las no enlazadas siguen grises y bloqueadas. `killall` actúa únicamente en la mitad de Nyam; esperar el aterrizaje y desaparición de los derrotados antes de comprobar la salida. Cruzar, resolver la zona de llegada y regresar debe conservar drops y áreas resueltas, reiniciando únicamente los encuentros pendientes de la room abandonada. Repetir `split` revisita la casilla actual usando los mismos estados.

El minimapa muestra dos casillas con un color por área, división discontinua y accesos a las dos alturas. Para no superponer puertas y portales, la conexión interna se sitúa ahora entre el centro del techo inferior y el suelo superior. Revisar el salto hacia la boca inferior y el regreso al caer por la superior. Comprobar regresión con `stage 7` y navegación `area <seed>`; el generador sigue seleccionando las plantillas anteriores de una sola área. La inspección de datos confirma enlaces y llegadas despejadas; el build completo pasa, sin ejecutar el juego.

Revisión de contenido actual: `split` carga un recorrido fijo con las cuatro áreas pequeñas nuevas y dos poblaciones por geometría. Su organización y selección están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#primer-catálogo-de-áreas-pequeñas-para-revisión). Revisar una casilla cada vez: llegar a todas las plataformas con el movimiento base, cruzar entre mitades, poder capturar/rematar a cada enemigo y acceder a las puertas de salida. Comparar después la misma geometría con su otra población, y valorar si queda espacio para combatir lateralmente. En Steps, comprobar que las burbujas ambientales ayudan al movimiento sin bloquear el paso ni trivializar el encuentro. No se presupone validación de accesibilidad completa por inspección.

El build completo pasa y la inspección de datos confirma dos layouts por pieza, spawns apoyados y llegadas despejadas en las cuatro casillas. El usuario valida exploratoriamente el recorrido y la sensación de juego; quedan ajustes de posiciones y una revisión más detallada de dificultad para después. La selección aleatoria y el ejemplo grande siguen fuera de este incremento.

Prueba actual de área grande: `split` incluye una galería vertical y una segunda instancia con la otra población. El recorrido y el contrato de sus seis accesos pertenecen a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#área-grande-y-conexiones-a-distintas-alturas). El recorrido alinea ahora los accesos laterales por altura, manteniendo la capacidad técnica de enlazarlos de forma irregular. Comprobar que las entradas llegan a la altura y área esperadas; que todas sus puertas dependen de un único combate; que plataformas, enemigos y accesos altos son alcanzables con el movimiento base; y que el minimapa distingue una casilla entera de las divididas. Para probar rápido los enlaces, `killall` y esperar a terminar vuelo/desaparición. En norte/sur se conserva la mecánica frontal actual: cruzar horizontalmente el centro del rectángulo. Build y llegadas inspeccionadas correctos. El usuario valida exploratoriamente la sala grande y la presentación del conjunto; los casos detallados de circulación y conexiones siguen como guía de regresión.

Prueba sin portal interno: el recorrido de `split` incluye la composición [descrita en REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#room-dividida-sin-conexión-interna). Limpiar abajo, salir a la derecha, subir mediante el portal de la vecina y volver por su puerta izquierda superior. Confirmar que la mitad superior inicial se alcanza únicamente mediante ese rodeo, que sigue su propio combate y que el área inferior resuelta y sus drops se conservan. `killall` permite revisar el recorrido sin combatir; cada salida exige esperar a terminar vuelo y desaparición. Build completo correcto; pendiente de validación del usuario. El siguiente caso comprueba el área sin puertas exteriores.

Corrección validada exploratoriamente por el usuario: ida/vuelta inmediata por las puertas, sin alejarse primero. La llegada debe dejar todo el cuerpo fuera del hueco y no provocar una transición automática de regreso. Se ha eliminado el bloqueo `entrySlot`; el detalle pertenece a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#llegada-fuera-de-las-puertas-y-reentrada-inmediata). Validar laterales de ambas alturas y accesos frontales norte/sur, además del recorrido sin portal interno. Build y comprobación de llegadas correctos.

Prueba actual de zona opcional: `split` comienza en [Steps/Alcove](REMAKE_DIRECTION.md#área-opcional-sin-puertas-exteriores). Resolver abajo debe abrir su salida derecha aunque arriba siga habiendo enemigos. Visitar arriba por el portal, recoger la manzana de prueba y regresar por la misma conexión; no debe existir salida exterior de esa mitad. Salir a la room vecina y volver: comprobar estados resueltos, reinicio del combate pendiente, conservación de drops y ausencia de otra manzana tras recogerla. La manzana no tiene efecto ni espera a resolver el combate. Build y comprobación de datos correctos; el usuario valida exploratoriamente el caso opcional.

Paso actual hacia generación: el recorrido fijo valida automáticamente la conectividad de todas sus áreas antes de crear el runtime. El alcance exacto y los límites están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#validación-topológica-por-áreas). La inspección de datos confirma el recorrido actual válido y la compilación pasa. El usuario confirma que no aprecia regresiones en `split`. Quedan pendientes selección con seed y validación física de los diseños; no se añade navegación de NPCs ni pathfinding.

Primer incremento: compilación de core correcta tras extraer `AreaRuntime`. Comprobar con el contenido actual movimiento y salto, disparo y conversión a burbuja, captura/remate, drops, portales, puertas, retorno a rooms, derrota y F10. No se ha lanzado la aplicación. El detalle implementado pertenece a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#primer-incremento-implementado--una-sola-área).

Validar que la mitad sin Nyam sigue viva sin requerir un protagonista local, que no hay contactos físicos entre recintos y que las puertas responden solo a su combate. Revisar la jugabilidad horizontal y comparar con un área grande. No se ha ejecutado ni validado esta prueba.

## Iteración anterior — recuperar el combate arcade de Nyam

Antes de ampliar el área modular, simplificar la sala JSON de combate: ataque válido, captura inmediata, manipulación de burbuja, remate y drops. El juego debe dar protagonismo al movimiento y las plataformas. Esta iteración no amplía enemigos, personajes, economía, activas ni contenido de salas. Las reglas están en [P7.A–B](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y [P8](GAME_DESIGN.md#p8--personajes-y-uso-compartido-de-burbujas).

Orden de trabajo propuesto para incrementos comprobables:

1. Separar con claridad el proyectil de ataque y la burbuja física. Recuperar el arte legacy para el proyectil, mantener su conversión a burbuja vacía al fallar o topar con terreno, y eliminar la captura de enemigos por contacto pasivo con cualquier burbuja existente.
2. Capturar a un enemigo común con un solo impacto válido. Retirar resistencia/Power, desgaste previo, feedback exclusivo de desgaste y restauración de resistencia al escapar. Preservar la instancia del cautivo, remate, expiración con fuga ENFADADO y evaluación única de drops.
3. Retirar pickups y mecanismos de la build experimental: Power, Cadence, Salivation, Burbuja Gigante y Captura Prolongada. Actualizar consola y ayudas; dejar libres pero reservados los IDs 5–9.
4. Retirar por completo la reserva, coste, regeneración y HUD de salivación del flujo JSON. Mantener el ataque sostenido y Cadence base. Hacer que frutas y verduras siempre se coman al contacto, sin efecto, conservando drops, vuelo, aterrizaje, física, arte e identificadores; no alterar dientes ni salud.
5. Eliminar todo score del flujo nuevo: generación, estado, HUD, mensajes y comandos relacionados. Comprobar que ni remates ni recogidas conceden puntos o vidas extra. Conservar compatibilidad TMX mientras siga disponible para comparación; su score es legacy, no una regla del remake.
6. Verificar la regresión del combate y la navegación en Desktop y una sesión HTML/móvil representativa; actualizar el estado implementado y validado de la documentación con lo efectivamente comprobado.

La navegación modular, footprints, máscaras, conectores y minimapa quedan fuera de este cambio. Los enemigos siguen bloqueando la resolución del combate mientras estén libres o cautivos; las salidas del área modular ya se habilitan al resolver el combate, según [P7.A](GAME_DESIGN.md#p7a--ciclo-básico-de-combate); falta su validación manual.

### Estado implementado de esta iteración

El usuario validó exploratoriamente la sala JSON con burbujas, interacción, drops, dientes y una build de debug. Las cinco primeras tarjetas están implementadas: el ataque usa `BEAM`, distinto de las burbujas físicas `AIR_*`; el contacto con burbujas existentes no captura; un impacto captura de inmediato; ya no hay resistencia, Power, pickups de build, mutaciones, salivación ni score JSON. Los IDs debug 5–9 están reservados. La cadencia base se conserva y frutas/verduras se recogen sin efecto. El build completo pasó tras la cuarta tarjeta y `core:compileJava` pasó tras la quinta; falta la comprobación manual de esta iteración. La navegación modular de depuración con área generada sigue implementada. El detalle técnico vivo se registra en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#runtime-json-implementado).

### Criterios de aceptación manual

- Un impacto válido de Nyam captura a un enemigo común; no quedan resistencia, Power ni feedback de desgaste.
- El proyectil usa el aspecto legacy y sigue siendo un concepto distinto de la burbuja física. Si falla por distancia o terreno, se convierte en burbuja vacía. Ninguna burbuja existente captura enemigos por simple contacto.
- Mantener ataque dispara según Cadence base, sin gastar recursos. No quedan reserva, regeneración ni HUD de salivación.
- Empuje lateral o desde abajo, presión, rebote al mantener salto, agrupaciones y cadenas bloqueadas por paredes siguen funcionando. Expirar no inicia cadenas.
- Expirar una captura libera al mismo enemigo ENFADADO, sin drops. Rematarlo resuelve una vez el cautivo y sortea los drops una sola vez.
- Frutas y verduras vuelan, aterrizan, se recogen y desaparecen siempre, sin curar, recargar, alterar stats ni dar puntos. Dientes, daño, invulnerabilidad y game over funcionan como antes.
- No hay score de ningún tipo en el flujo nuevo, incluidos remates y recogidas. Los IDs 5–9 no conceden las antiguas mejoras ni se reutilizan. Ayudas, spawn list y stats no anuncian efectos retirados.
- Salas y puertas modulares, máscaras de exclusión y minimapa siguen funcionando.
- Comprobar en Desktop y con una carga representativa en HTML/móvil. Registrar qué se probó realmente; la aplicación se verifica manualmente por el usuario.

### Valores y herramientas que se conservan para la prueba

Los tiempos de burbuja, física de contacto, vuelo de drops y salud siguen siendo provisionales en [PrototypeBalance.java](../core/src/com/aramirezochoa/nyamnyam/screen/game/run/PrototypeBalance.java). El perfil de drops permanece en [EnemyDropConfig.java](../core/src/com/aramirezochoa/nyamnyam/screen/game/run/EnemyDropConfig.java). No crear balance nuevo para sustituir Power o salivación.

En Desktop, stage 7 recarga la sala conservando la salud; restart la reinicia con la salud inicial; killall resuelve enemigos libres y cautivos; spawn 1–4 produce los dientes de debug. `stats` muestra solo Cadence base. Los IDs 5–9 quedan retirados y reservados. La consola no es una interfaz HTML/móvil. F11 permite comparar el flujo JSON con el TMX legacy mientras ambos existan.

## Experimento modular anterior — navegación sin combate

La prueba de navegación ya tiene plantillas, generación con semilla, conectores, transiciones y minimapa de depuración implementados; la validación manual completa sigue pendiente. Se pausa su ampliación hasta validar el combate arcade. Las reglas de diseño están en [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales); el contrato implementado, en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#autoría-modular--contrato-inicial-de-huellas-y-conectores).

La validación pendiente consiste en recorrer varias semillas con una rama y un callejón sin salida, cruzar N/S/E/O, regresar y comprobar puntos seguros de entrada. En esta prueba no hay enemigos ni bloqueo por combate. El mapa de depuración muestra huellas, conexiones y sala actual; no es el HUD final.

### Criterios de prueba de navegación

- Ningún módulo pertenece a dos salas; las huellas de varios módulos se tratan como una sala única. Una L puede coexistir con otra sala en su hueco.
- No se crean conexiones hacia huecos, entre módulos de la misma sala ni por simple vecindad sin conectores compatibles. Los conectores disponibles que no se activen quedan cerrados físicamente.
- Atravesar accesos laterales y verticales, regresar y recorrer una rama hasta su extremo conserva enlaces, orientación y posición de cada sala en el mapa. El movimiento básico de Nyam basta para llegar y pasar por los accesos.
- Los puntos de llegada no incrustan al personaje en material ni disparan un retorno inmediato. La cámara sigue la sala activa sin cambiar la escala visual de referencia.
- Una misma semilla reproduce el mismo mapa. Una semilla imposible con el catálogo actual produce un fallo o reintento acotado y visible, sin colgar el juego. Probar varias seeds y múltiples transiciones.

**Fuera de esta prueba:** enemigos, loot, cierre/apertura por combate, bosses, salas especiales, tiendas, secretos funcionales, economía, plataformas generadas tile a tile, arte final y nuevos personajes. La sesión larga y la comprobación HTML/móvil del combate siguen pendientes.

## Después de validar el combate

La primera integración usa el catálogo `world_01`, con diez adaptaciones de los originales 1–5 y áreas generadas que seleccionan parte del catálogo. La organización, compilación y comandos pertenecen al [contrato de catálogos](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación). Validar las salas, sus accesos y el cierre/apertura por combate ya implementado. Los drops ya persisten entre visitas; el combate parcial aún se reconstruye al regresar. La navegación con combate y esta selección de contenido requieren prueba manual. Comprobar salidas rojas durante combate, cautivos y vuelo/desaparición de derrotados; verdes al resolver; regreso sin respawn y con drops conservados; y navegación por salas vacías sin bloqueo.

La entrada parcial por puertas está implementada y validada exploratoriamente por el usuario: laterales abiertas permiten introducir medio cuerpo antes de la transición; los portales frontales esperan al cruce del centro del cuerpo. Verificar la altura del marco, puertas cerradas/no enlazadas y el retorno sin transición inmediata.

Punto 6 implementado y validado exploratoriamente por el usuario: los tiles de material cubiertos por otros conservan sus laterales expuestos. Verificar las paredes de las «E» desde ambos lados, caminando y saltando, además de los apoyos superiores y el paso desde abajo. Referencia del fallo: vídeo del 28/11/2026 a las 01:19:39. Las activas, otros personajes y el catálogo de mutaciones no forman parte de esta secuencia inmediata. La duración de la run se contrastará midiendo una sala y una primera área, según P6.

## Cámara, portales e inercia compartida

El suavizado de pequeñas recolocaciones por colisión y la física compartida de inercia han sido validados exploratoriamente por el usuario en Desktop. La salida progresiva protegida de portales se ha sustituido por traslado instantáneo al cruzar el centro; esta nueva variante ha sido validada exploratoriamente por el usuario en Desktop, con mejor sensación general de movimiento. El balance del roce sigue abierto. Esta validación no sustituye una sesión completa ni las pruebas HTML/móvil.

Las reglas están en [P6.D](GAME_DESIGN.md#p6d--portales-dentro-de-una-sala). La autoría y las parejas de ejemplo de `stage 7` están en el [contrato de portales](REMAKE_DIRECTION.md#portales-internos--autoría-y-runtime); los componentes y parámetros de física, en el [contrato de movimiento](REMAKE_DIRECTION.md#movimiento-propio-e-inercia-compartida).

Ampliar la validación manual con estos casos:

- Caminar, saltar y soltar el control antes de tocar portales; comprobar la caída propia y la recuperación suave de cámara ante correcciones, entradas de sala y resize.
- Entrar parcialmente y retroceder; completar parejas paralelas y giradas en ambos sentidos, con protagonista y enemigos. Verificar el traslado al cruzar el centro, la aparición completa en destino y que gravedad e IA continúan sin salida protegida. Comprobar velocidades de entrada pequeñas y rebotes en burbujas tras el cruce.
- Contrarrestar el impulso en el aire y soltar: la inercia debe seguir existiendo. Comparar roce con suelo, pared, techo y marcos; no confundirlo con contactos entre entidades.
- Repetir con burbuja vacía/cautiva, disparo y drops; revisar pausa del tiempo de burbuja durante la salida, transformación y liberación del cautivo, y conservación de inercia de residentes al volver a una sala.
- Revisar extremos de boca, acercamiento por detrás, cuerpos que no caben, destinos bloqueados y varios cruces sin duplicación del impulso. Confirmar contención fuera de las bocas y comportamiento de puertas entre rooms.
- Contrastar el flujo TMX legacy para confirmar su tacto anterior y repetir las pruebas en HTML/móvil.


### Emisores de burbujas — primera prueba Desktop validada

Implementados los emisores por segmento en la room 7; contrato y límites provisionales
en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#emisores-de-burbujas-en-rooms-json).
Primera prueba Desktop confirmada por el usuario, incluida la corrección de aterrizaje
y caída de Spikes tras portales. Pendiente validar su retirada por tiempo en un bucle
de portales, afinar los efectos Spikes/Tornado y comprobar spawn bloqueado por terreno,
expiración de burbujas y HTML/móvil.

## Primera prueba de IA JSON · caminantes

El catálogo vigente y la descripción de comportamiento de cada especie están únicamente en [GAME_DESIGN.md](GAME_DESIGN.md#ritmo-y-personalidad-de-los-primeros-enemigos). Esta sección registra escenarios de prueba y validación, no define reglas nuevas.

La room 7 compara `WALKER` (azul claro, derecha) y `TURNER` (azul oscuro, izquierda), ambos de 16×16. El primero cae de los bordes; el segundo intenta conservar su plataforma. Contrato y autoría en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ia-de-enemigos-json--primeros-caminantes).

Pendiente de validación manual: marcha y giro ante paredes, suelo implícito y exclusiones; diferencias ante bordes; captura, escape enfadado, tránsito de portales e impulsos externos. Comprobar representación al quedar capturados y durante el vuelo de derrota, y que BOOF conserva su IA anterior. Los demás enemigos no cambian.

### Hopper · primera prueba visual

La franja superior de la room 7 incluye tres Hopper verdes de 32×32 y, de izquierda a derecha, un muro de un tile, uno de seis tiles y otro bajo con techo. El usuario confirma que se ve bien tras ampliar Hopper a 32×32. Queda pendiente validar explícitamente que el primero intenta saltar y los otros giran; comprobar ambos sentidos, enfado, fallo de salto, captura/escape y tránsito por portales. La consulta es una heurística local, no garantiza llegar a un punto concreto. Contrato en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#hopper--salto-local-ante-muros). No hay navegación global ni simulación de acciones.

### Extracción de consultas compartidas · pendiente de regresión manual

Turner y Hopper usan ahora la [API geométrica común](REMAKE_DIRECTION.md#consultas-de-terreno-y-capacidades-compartidas), independiente de enemigos y sin asignaciones temporales. Repetir las pruebas anteriores de bordes, muros, techos, exclusiones y tránsito; verificar también colisiones TOP/laterales en JSON y TMX tras centralizar sus caras. La detección de pared cubre ahora toda la altura del cuerpo. No se ha ejecutado la aplicación ni medido rendimiento en móvil.

### Normal A · caminante grande

La room 7 incluye `BIG_WALKER`, azul intermedio de 32×32, en la plataforma izquierda por debajo de los caminantes pequeños. Validar su menor velocidad, caída de bordes, giro en paredes y captura/escape. Reutiliza el comportamiento básico; no introduce decisiones nuevas. Contrato en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ia-de-enemigos-json--primeros-caminantes).

### Chaser y visión · primera prueba exploratoria

La room 7 incluye un Chaser morado de 32×32. Validar adquisición frontal, objetivo fuera del triángulo, ocultación total/parcial con 2 de 5 muestras, pérdida y memoria de última posición, espera al alinearse y vuelta a patrulla al olvidar. Comprobar muros bajos/altos, captura/escape y portales, además de regresión de Hopper. Corregida la conexión de F10 al runtime JSON; validar que activa/desactiva hitboxes, campo potencial y posición recordada, también al desplazarse la cámara; su significado y contrato están en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#visión-compartida-y-chaser). Las reglas están en [P10](GAME_DESIGN.md#p10--percepción-y-primer-perseguidor).

El usuario confirma en una primera prueba exploratoria que el comportamiento observado cuadra con la patrulla, detección y persecución descritas. No equivale a validar por separado todos los casos anteriores. Quedan pendientes esas comprobaciones específicas y medir carga representativa en HTML/móvil.

Refinamiento pendiente de validar: al perder la pista, el Chaser busca detenido mirando dos veces a lados alternos antes de patrullar. Comprobar llegada a última posición, expiración sin poder llegar, redetección por cada lado, captura/escape y portales durante las miradas. Las duraciones están en `PrototypeBalance`; las reglas viven en P10 y el contrato en la sección de visión de REMAKE_DIRECTION.

### Ritmos de los caminantes · prueba pendiente

Comparar en room 7 ráfagas de Walker, idas/vueltas de Turner, marcha y giros pausados de BigWalker y preparación/recuperación de Hopper. Validar que Turner no vuelve a girar al acabar la pausa de un borde o pared; que nadie se congela en el aire durante una pausa; captura/escape, enfado, pooling y portales. Chaser debe conservar su respuesta inmediata y sus dos miradas de búsqueda. Reglas en [GAME_DESIGN.md](GAME_DESIGN.md#ritmo-y-personalidad-de-los-primeros-enemigos), parámetros y fases en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#ritmos-de-movimiento). Falta validación jugable del usuario.
