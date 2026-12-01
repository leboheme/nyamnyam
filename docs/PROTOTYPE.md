# Nyam Nyam — Prototipo

Fuente de verdad del **alcance inmediato y la validación**. Las reglas jugables pertenecen a [GAME_DESIGN.md](GAME_DESIGN.md); el contrato del código implementado, a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md). Actualizado el 01/12/2026 para probar movilidad y terreno sobre las rooms compuestas.

## Objetivo actual — movilidad y terreno

Probar los [cambios provisionales de movimiento y terreno](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional), conservando el salto ajustado por el usuario. Las almas quedan en observación sin retocar sus reglas. No incorporar todavía ataques enemigos nuevos ni revisar alcance o personajes.

Controles actuales del prototipo JSON:

| Entrada | Teclado | Función |
| --- | --- | --- |
| Izquierda/derecha | A/D o ←/→ | Moverse |
| UP | W o ↑ | Coronar desde la pose agarrada |
| DOWN | S o ↓ | Soltarse con un descenso vertical rápido |
| Acción A | J | Disparar; mantener al tocar un agarre para engancharse |
| Acción B | K | Saltar y rebotar sobre burbujas |

El layout táctil implementado consta de cruceta de cuatro botones a la izquierda y acción A/B a la derecha; su activación inicial tiene una [incidencia pendiente](#incidencias-abiertas). Se retiran tanto el botón combinado salto+UP como el gesto de descenso. El salto y el agarre son independientes.

Preparación: ejecutar `make compile-room` y empezar desde el menú o con `seed <n>`. Se conservan las posiciones de los suelos editados por el usuario: en pockets la franja central usa sólido y el apoyo inferior plataforma; en gallery la franja divisoria usa sólido y el resto de apoyos plataforma. Los antiguos FLOOR de las demás piezas pasan a SOLID. El tileset de materiales de world_01 ofrece únicamente SOLID y PLATFORM.

Validación manual pendiente:

- Saltar bajo un sólido, contra su lateral y caer encima: comprobar bloqueo, apoyo y ausencia de incrustaciones.
- Atravesar plataformas finas desde abajo y por el lateral; aterrizar encima con Nyam y objetos físicos.
- Activar F10: región exterior de cada extremo en rojo e interior en violeta, ambas dentro de la propia tile; detector del protagonista en rosa. En alcove deben aparecer seis extremos. Confirmar que no aparecen en juntas interiores, extremos cubiertos o caras contra el límite del área.
- Comprobar con F10 el detector adelantado al mirar a izquierda/derecha y el reparto exterior/interior ajustable desde `PrototypeBalance.LEDGE_GRAB_FORWARD_OFFSET`, `LEDGE_GRAB_VERTICAL_OFFSET` y `LEDGE_OUTER_FRACTION`. La pose de agarre y las cajas físicas deben mantenerse sin cambios.
- Revisar Nyam con cuerpo lógico reducido (`PrototypeBalance.NYAM_LOGICAL_WIDTH`/`NYAM_LOGICAL_HEIGHT`), manteniendo el sprite: salto junto a paredes en huecos estrechos, clearance bajo techos, contactos con entidades, pose agarrada, salidas y detector adelantado/elevado. Comprobar que restart y reutilización del pool no acumulan cambios de tamaño.
- Revisar la nueva detección en la plataforma a cinco tiles, con el salto ajustado por el usuario: acción A mantenida, mirar hacia el borde y tocar solo la región exterior. Tocar también la interior, estar de espaldas o no pulsar acción debe impedir el enganche. Contra SOLID, el contacto justo con la cara debe bastar sin atravesarla previamente. No exige pasar por una pose exacta.
- Comprobar alineación suave y rápida al agarrar y prioridad del contacto ya válido frente a un nuevo disparo. El solapamiento solo puede afectar a la tile de anclaje; suelo inferior, techo y otras tiles deben seguir bloqueando.
- Comprobar la pose única: la parte superior de la dimensión lógica completa se alinea con la tile; la hitbox amarilla y el cuadrante rosa no son la referencia de colocación. Soltar acción A mantiene la pose.
- UP debe coronar y DOWN debe bajar rápido hasta soltar, sin escalas ni pulsaciones extra. Probar direcciones ya mantenidas durante la alineación y soltar la dirección después de iniciar la salida: el recorrido aceptado debe completarse. Pulsar UP y DOWN juntos no debe elegir una salida.
- Coronar sobre una superficie de un tile: quedar parcialmente apoyado y sobresaliendo del borde, sin salto lateral final. Al salir por arriba o abajo debe recuperar física normal sin quedar dentro del terreno ni reengancharse inmediatamente por mantener acción.
- Comprobar obstáculos que impidan alinearse, coronar o descolgarse; no debe cruzarlos ni devolver el control en una posición incrustada. Probar daño durante la interacción: no concede protección adicional.
- Comprobar disparo inmediato sin cornisa, también con movimiento y salto simultáneos. Un agarre ya válido debe tener prioridad; mantener acción y alcanzar después otra cornisa puede enganchar aunque el proyectil anterior siga activo. Se retira la preparación temporal; revisar respuesta y cadencia mantenida, además del origen adelantado y simétrico controlado por `PrototypeBalance.NYAM_SHOT_FORWARD_FRACTION`.
- Probar la cruceta y ambos botones táctiles por separado y simultáneamente: movimiento + salto + acción A. Soltar un dedo no debe cancelar otro. Comprobar layout al cambiar el ratio de ventana y en móvil.
- Revisar alturas útiles incluyendo el agarre, accesos, puertas, portales y regreso a otras áreas. Comprobar burbujas/plataformas y combate sin regresiones.

### Evidencia de esta iteración

El usuario ha probado de forma exploratoria materiales y sucesivas variantes de agarre; la interacción ya resultaba más satisfactoria antes de los últimos ajustes. La prueba de preparación del disparo fue descartada por latencia percibida. El cuerpo reducido, los offsets actuales y el retorno al disparo inmediato siguen en prueba; no equivalen a validación completa del recorrido, del caso de cinco tiles ni de móvil.

La implementación vigente y los parámetros de las cajas pertenecen al [contrato runtime](REMAKE_DIRECTION.md#materiales-y-agarre-de-bordes). La pose de agarre y sus salidas siguen usando arte provisional. Pasan `core:compileJava` y `git diff --check`; el agente no ha ejecutado la aplicación. La lista anterior es de validación pendiente, no evidencia de pruebas ya completadas.

### Incidencias abiertas

- **Controles táctiles:** en el vídeo aparecen cuatro botones aunque el flujo sea JSON. `GamePad` recibe el modo antes de crear `RunRuntime`; corregir esa selección de layout en una tarea posterior. No afecta al mapeo de teclado usado para estas pruebas.
- **Portal desde abajo:** el usuario puede bajar por un portal, pero no entrar desde la parte de abajo. Referencia: grabación local `Screen Recording 2026-12-01 at 11.19.43.mov` (carpeta temporal `NSIRD_screencaptureui_hvI6Ti`). Causa sin investigar; no se ha modificado la lógica de portales para resolverla.

## Experimento conservado — almas P1

Probar con Nyam el ciclo común de [P7.A](GAME_DESIGN.md#p7a--ciclo-básico-de-combate). No ampliar bestiario, generador, salud, economía, recursos, stats ni controles. El recorrido con seed sigue siendo el entorno de prueba. Implementación en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#almas-y-ciclo-de-vida).

Validación manual pendiente:

- Golpear y observar cuerpo, extracción con impulso, suspensión y enlace; comprobar que la IA se detiene pero la física y el daño corporal continúan.
- Volver a disparar al cuerpo y esperar el timeout por separado: recuperación sin derrota, drops ni extracción nueva por ese mismo impacto. Probar también ataque mantenido para valorar recuperaciones accidentales.
- Devorar por contacto sin pulsar ataque; comprobar retracción, vuelo, aterrizaje, desaparición y recompensas únicas. Un disparo al alma no debe rematarla.
- Probar varias almas simultáneas, terreno, límites y portales. Valorar si los destinos son alcanzables y el cuerpo permite acercarse; no se garantiza accesibilidad mediante navegación.
- Comprobar que las burbujas vacías/ambientales mantienen plataformas, presión, clusters, cadenas y attractors sin afectar a las almas.
- Verificar puertas independientes, cruce interno sin reinicio, reconstrucción al abandonar la room y ledger de recompensas; probar limpieza/restart durante extracción y latigazo.
- Desktop por el usuario y después HTML/móvil. No se ha ejecutado el juego para esta iteración.

Verificación de esta implementación: pasa `core:compileJava`, con los avisos previos de `MainAvatar`; la validación jugable sigue pendiente.

Parámetros iniciales en `PrototypeBalance.SOUL_*`. La representación es provisional mediante formas, sin assets nuevos. Pendientes: balance, retorno/devoración más expresivos, casos sin espacio accesible, dirección/intensidad del vuelo y sensación con ataque sostenido.

Las ampliaciones aparcadas en [IDEAS.md](IDEAS.md#personajes-y-combate) quedan fuera de P1. No recuperar resistencia, Power ni salivación.

## Entorno conservado — recorridos con seed

Los seis pasos acordados están implementados: pool independiente de áreas, compatibilidad de accesos, generación acotada, reproducibilidad, integración de debug y verificación de datos/build. El contrato y sus límites provisionales viven en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#generación-de-rooms-con-seed); las reglas de producto, en [P6](GAME_DESIGN.md#p6--runs-áreas-y-generación).

El recorrido generado usa únicamente el formato nuevo de una casilla por room, con una o dos áreas. Las geometrías y alternativas de población siguen siendo artesanales; ahora se sortean ambas áreas pequeñas sin parejas ni posiciones fijas, y el layout de cada área de manera independiente.

### Cómo probar al volver

En la consola de Desktop:

```text
seed 1
seed
seed 42
restart
```

- Recorrer distintas semillas y consultar `seed` para identificar mundo, seed, room, área, pieza y layout actuales. Repetir una seed debe reproducir el recorrido; reiniciar comienza una run nueva y restaura salud.
- Revisar minimapa, ramas, callejones y puertas laterales de ambas alturas. En N/S se conserva el acceso frontal: cruzar horizontalmente el centro del rectángulo. Comprobar llegada despejada y vuelta inmediata por la misma puerta.
- Limpiar un área y salir dejando la otra pendiente; regresar y comprobar combate resuelto, reconstrucción del pendiente y conservación de drops. No debe repetirse la recompensa de un enemigo reiniciado ni reaparecer comida recogida.
- Cuando la selección incluya una zona sin portal, comprobar el rodeo exterior. Cuando incluya una zona sin puertas, visitarla por su portal sin bloquear las salidas del área principal. No todas las seeds contienen todos los casos.
- Usar `killall` para revisar conexiones rápidamente, esperando a terminar el vuelo y desaparición antes de salir. Después probar también combate normal y una sesión HTML/móvil representativa.

### Evidencia y límites de validación

Para comprobar la independencia, revisar varias seeds y consultar `seed` en ambas mitades: una misma pieza debe poder aparecer arriba y abajo, con compañeras y layouts diferentes. Volver a una room debe mantener las elecciones iniciales y la persistencia previa. Las limitaciones del perfil de generación y los motivos de rechazo pertenecen a REMAKE_DIRECTION.md.

Tras la reorganización por tamaño se validaron las referencias de Tiled y las composiciones, se recompiló el catálogo y se cargaron `split`, cuatro seeds y las diez salas archivadas desde sus nuevas rutas. Pasan el build completo y la actualización del runtime web. No cambia la geometría ni se ha ejecutado el juego para esta reorganización. Las rutas vigentes pertenecen al [contrato de contenido](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación).

Entrada desde menú pendiente de validación manual: tanto empezar como continuar deben abrir `world_01` con una seed nueva, incluso con una campaña legacy terminada. Consultar `seed`, ejecutar `seed <n>` y `restart`; comprobar salud inicial, estado de rooms/drops limpio y reproducibilidad. `area` deja de ser un comando.

Limpieza de assets: se retiran los JSON antiguos de navegación, `prototype_v1`, el primer experimento de dos áreas y todas las composiciones fijas. El comando `split` y su carga se han eliminado. Las fuentes TMX siguen disponibles para consulta; se prueba mediante `seed` y se conserva `stage` para comparación individual. Las menciones al recorrido fijo en la evidencia histórica corresponden a comprobaciones anteriores a su retirada.

El contenido vigente se empaqueta en un único JSON de mundo; la estructura y el comando de compilación pertenecen al [contrato de contenido](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación). Se retiran los JSON individuales y el índice de archivos anterior. Se verificaron 1.004 seeds dos veces cargando desde el JAR: las 33 parejas alcanzables, ambos layouts y posiciones, instancias independientes, llegadas, conectividad y reproducibilidad. Las siete definiciones empaquetadas coinciden con el contenido anterior y se comprobó la protección frente a sobrescritura sin FORCE. Pasan el build completo y la preparación web; la ejecución jugable en navegador queda pendiente.

En la generación independiente se observaron las 33 parejas ordenadas alcanzables del catálogo: cada área pequeña apareció en ambas posiciones y cada pieza con sus dos layouts. Las instancias de las dos mitades son distintas incluso al reutilizar la misma pieza.

Se comprobaron 1.004 seeds dos veces cada una, incluyendo negativas y extremos de `long`: coincidencia de áreas, posiciones, layouts y enlaces; ausencia de solapamientos; formato nuevo; llegadas despejadas y todas las áreas alcanzables. También se comprobó el rechazo explícito del catálogo antiguo y de un perfil sin área grande capaz de ramificar, además de la protección de `compile-world` contra sobrescrituras sin `FORCE`. La comprobación carga datos Java sin iniciar la aplicación. No equivale a probar movimiento, combate o rendimiento de navegador.

Pasan `./gradlew build`, `:html:prepareWebRuntime`, la recompilación completa del catálogo nuevo y `git diff --check`. No se ha lanzado el juego. La ejecución manual del nuevo generador y su rendimiento móvil quedan pendientes.

El usuario ya validó exploratoriamente en el recorrido fijo: doble simulación, portales entre áreas, persistencia y recompensas únicas, puertas independientes, minimapa por áreas, cuatro geometrías con dos poblaciones, sala grande, room sin portal y zona opcional sin puertas. Quedan posiciones por refinar y dificultad por explorar. Estas comprobaciones previas son la referencia para detectar regresiones; no se atribuyen al generador nuevo antes de jugarlo.

No se incluyen aún variantes de theme, director de dificultad, bosses, economía ni objetos nuevos. La validación de conectividad tampoco demuestra que un salto o un encuentro concreto sean resolubles.

## Iteración anterior — recuperar el combate arcade de Nyam

Registro histórico: la captura en burbuja y la fuga enfadada de este apartado y de las evidencias anteriores de enemigos quedan sustituidas por el experimento de almas de arriba. Los criterios siguientes describen aquella iteración, no la prueba vigente.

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

Registro histórico del formato multimódulo anterior, fuera del comando `seed` actual. Conserva plantillas, generación, conectores y minimapa como referencia; no es el alcance del generador nuevo. Las reglas de diseño están en [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales); el contrato implementado, en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#autoría-modular--contrato-inicial-de-huellas-y-conectores).

La validación pendiente consiste en recorrer varias semillas con una rama y un callejón sin salida, cruzar N/S/E/O, regresar y comprobar puntos seguros de entrada. En esta prueba no hay enemigos ni bloqueo por combate. El mapa de depuración muestra huellas, conexiones y sala actual; no es el HUD final.

### Criterios de prueba de navegación

- Ningún módulo pertenece a dos salas; las huellas de varios módulos se tratan como una sala única. Una L puede coexistir con otra sala en su hueco.
- No se crean conexiones hacia huecos, entre módulos de la misma sala ni por simple vecindad sin conectores compatibles. Los conectores disponibles que no se activen quedan cerrados físicamente.
- Atravesar accesos laterales y verticales, regresar y recorrer una rama hasta su extremo conserva enlaces, orientación y posición de cada sala en el mapa. El movimiento básico de Nyam basta para llegar y pasar por los accesos.
- Los puntos de llegada no incrustan al personaje en material ni disparan un retorno inmediato. La cámara sigue la sala activa sin cambiar la escala visual de referencia.
- Una misma semilla reproduce el mismo mapa. Una semilla imposible con el catálogo actual produce un fallo o reintento acotado y visible, sin colgar el juego. Probar varias seeds y múltiples transiciones.

**Fuera de esta prueba:** enemigos, loot, cierre/apertura por combate, bosses, salas especiales, tiendas, secretos funcionales, economía, plataformas generadas tile a tile, arte final y nuevos personajes. La sesión larga y la comprobación HTML/móvil del combate siguen pendientes.

## Integración anterior del catálogo — histórico

La primera integración utilizó diez adaptaciones de los originales 1–5. Sus archivos permanecen como referencia; `world_01` selecciona ahora composiciones del formato nuevo. La organización, compilación y comandos pertenecen al [contrato de catálogos](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación). Validar las salas, sus accesos y el cierre/apertura por combate ya implementado. Los drops ya persisten entre visitas; el combate parcial aún se reconstruye al regresar. La navegación con combate y esta selección de contenido requieren prueba manual. Comprobar salidas rojas durante combate, cautivos y vuelo/desaparición de derrotados; verdes al resolver; regreso sin respawn y con drops conservados; y navegación por salas vacías sin bloqueo.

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

### Validación pendiente: origen del disparo y burbuja junto a bordes

Comprobar J + K para crear una burbuja debajo del protagonista y rebotar manteniendo salto, tanto en espacio abierto como junto a paredes. Comprobar disparo hacia ambos lados cerca de cornisas: cuerpo del BEAM más estrecho, pequeño ajuste vertical del origen y nacimiento de burbuja en espacio libre según el [contrato runtime](REMAKE_DIRECTION.md). Pendiente de prueba manual; las reglas de contacto y rebote no cambian.
