# Nyam Nyam — Validación del revamp

El diseño jugable vive en [GAME_DESIGN.md](GAME_DESIGN.md) y el contrato técnico en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Alcance del revamp

La validación cubre [movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional), [combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y [recorridos con seed](REMAKE_DIRECTION.md#generación-reproducible). Para preparar una sala, seguir el [contrato de compilación](REMAKE_DIRECTION.md#catálogos-de-área-y-compilación).

## Objetivo actual — movilidad y terreno

La prioridad actual es comparar cómo se sienten los cambios de geometría y gameplay con el repertorio disponible. El [estado de Boof](CREATURES.md#boof--estado-del-prototipo) recoge sus pasos pendientes.

Usar los [controles del revamp](REMAKE_DIRECTION.md#controles-y-consola).

- Activar F10: TOP debe marcar 16×16 dentro de la tile. TOP+LEFT/RIGHT añade 8×16 por fuera del lado correspondiente; TOP+LEFT+RIGHT muestra tres zonas. LEFT/RIGHT sin TOP no muestra zonas. Comprobar el doble salto dentro de cada zona, a ambos lados y también al tocar la zona TOP de una tile con laterales.
- Atravesar cualquier TOP hacia arriba y aterrizar sobre él al caer. Repetir con TOP+LEFT y TOP+RIGHT.
- Mantener abajo y pulsar salto para bajar solo del apoyo actual; soltar y volver a pulsar para bajar del siguiente. Las caras laterales siguen bloqueando.
- Probar LEFT desde ambos lados y RIGHT desde ambos lados: solo bloquea la entrada por la cara marcada. Repetir a velocidad alta.
- Agacharse manualmente y soltar el control para incorporarse. Ya no hay entrada asistida en huecos ni bloqueo de cabeza por tiles.
- Pintar relleno sin colisión y una cara física sin terreno. El relleno no debe bloquear movimiento ni visión; la cara física debe conservar su colisión.

Para comparar variantes, repetir la misma sala con `room <nombre>` y `restart`, y anotar qué cambió en cada prueba. Fijarse en dónde hay espacio para saltar y disparar, cómo se vuelve al combate tras esquivar y qué rutas toman las criaturas. F10 permite inspeccionar las cajas y F11 los apoyos, las subidas detectadas y el grafo aéreo. La sección de [combate](#combate-burbujas-y-derrota) recoge las comprobaciones específicas de `room boofs`.

## Dimensiones de sala

Con la cuadrícula anterior, la sala de 36×17 se sintió demasiado amplia en móvil y se prefirió la versión de 30×13. La [prueba actual](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales) usa celdas más gruesas y conserva el tamaño y movimiento de los actores en píxeles. Tras probar 19×9 de interior, se ensaya 15×6 para evaluar encuentros compactos con espacio opcional para dos alturas.

- Probar varias salas del catálogo con `room walkers`, `room hoppers` y recorridos con seed. Comparar si 15×6 deja margen para esquivar cargas, aterrizar tras rebotar y retomar el combate sin recorrer demasiado espacio vacío. Revisar la lectura de las puertas laterales al acercarse a los bordes y comprobar si una segunda altura aporta algo a cada encuentro.

## Recorridos con seed y persistencia

### Cómo probar al volver

En la consola de Desktop:

```text
seed 1
seed
seed 42
restart
```

- Recorrer distintas semillas y anotar la salida de `seed`. Comparar dos partidas con la misma seed y comprobar el estado inicial tras `restart`.
- Revisar minimapa, ramas, callejones y puertas laterales de ambas alturas. Incluir los accesos N/S. Comprobar llegada despejada y vuelta inmediata por la misma puerta.
- Limpiar una room, salir y volver. Comprobar que conserva el combate resuelto y los drops pendientes, y que la comida recogida no reaparece.
- En la room alta, probar el recorrido por plataformas y el atajo de portal en ambos sentidos. Comprobar que la cámara conserva la escala, que mantener la tecla de interacción no repite la entrada y que otros actores siguen su movimiento habitual.
- Usar `killall` para revisar conexiones rápidamente. Comprueba que se resuelve el combate de la room actual y aparecen las recompensas que salgan del sorteo. Después probar también combate normal y una sesión HTML/móvil representativa.

## Sala de prácticas

Cada run de `the_lobby` empieza en `intro`, una sala despejada con un muñeco que patrulla de lado a lado. La salida se puede usar desde el inicio. F10 muestra la caja corporal, las zonas vulnerables y la resistencia sobre cada criatura en dientes enteros, redondeados hacia arriba. El muñeco muestra `INF`.

En Intro, usar el [contrato de controles](REMAKE_DIRECTION.md#controles-y-consola) para comprobar que se puede correr hacia un lado y disparar al contrario, también en el aire. Probar el disparo táctil en la dirección de la mirada y que la interacción de teclado no dispara ni salta.

En Intro, comprobar que el agachado manual conserva pies y hitbox y que el rebote de canto sigue respondiendo. No deben aparecer franjas ámbar ni una secuencia automática de entrada en pasos bajos.

## Combate, burbujas y derrota

- En Intro, disparar hacia el interior con la espalda pegada a cada marco lateral. El Beam debe salir en ambos sentidos. Girarse y disparar contra el marco para comprobar que la burbuja se forma dentro de la sala. Con F10, comprobar las cajas del disparo y la burbuja. Capturar un Hopper y mantener salto para rebotar varias veces sobre él.

- Comprobar la animación de disparo y la conversión de Beam en burbuja vacía. Con F10, comprobar que el área vulnerable de Nyam se atenúa durante la invulnerabilidad y vuelve a activarse después.
- En Intro, mantener salto para rebotar varias veces sobre una misma burbuja. Soltarlo en el aire y caer encima para reventarla. Probar también el estallido al saltar desde abajo y comprobar que las criaturas libres atraviesan las burbujas sin reventarlas. Empujar una burbuja de frente por el suelo libre, comprobar el estallido al empujarla contra una pared y probar a girarse mientras sigue en contacto lateral. Comprobar que varias burbujas solapadas estallan en cadena y que una pared interrumpe la propagación.
- Abrir `room boofs` y comprobar que Boof alterna marcha y pausa, gira ante paredes y bordes, permanece en su plataforma y hace daño por contacto. Acercarse de frente y comprobar que acelera; salir de su campo visual y comprobar que vuelve a la patrulla inmediatamente. Repetir con varios Boofs y con obstáculos entre Nyam y ellos. Capturarlo y rematarlo para comprobar que cuenta para resolver la sala.
- Con F11 en el perfil de 1 m, comprobar que el mapa de apoyos y las subidas detectadas siguen disponibles, aunque Boof base no las utilice para saltar.
- Si el estallido de Walker alcanza a otro enemigo, comprobar que lo derrota.
- En F10, leer la resistencia restante sobre la criatura. Disparar repetidamente al muñeco y a las criaturas para comprobar que la resistencia baja según el Desgaste de Nyam y que el impacto que la agota los encierra. En Intro, dejar caducar dos capturas seguidas y comprobar que el muñeco sale con 6 de resistencia cada vez. Reventar la burbuja para comprobar que el muñeco sale con 12. Probar `stats wear 4` y comprobar que el muñeco sin capturas previas pasa de cuatro impactos a tres. En una sala de combate, rematar una captura directamente o en cadena y comprobar que las puertas se abren al resolver el último enemigo. Con una criatura libre y otra capturada, usar `killall` y comprobar que la libre cae, que las burbujas revientan y que las puertas se abren al resolverse el último enemigo.
- En Intro, dejar caducar la captura del muñeco y tocarlo mientras muestra el tinte de enfado. Nyam debe conservar la salud. En la sala de Hoppers, comprobar que patrullan sin saltar y giran ante paredes y bordes. Acercarse de frente y por detrás en su plataforma y observar que se gira hacia Nyam antes del movimiento de orejas durante el aviso, el salto en dirección fija y la recuperación al aterrizar. Con F10 comprobar los dos campos de detección de Hopper. Esquivar el salto y entrar en el cuerpo durante la recuperación para comprobar el daño de contacto.
- Rematar cerca de una pared o encima de una plataforma. Comprobar el giro, la pose al aterrizar y el desvanecimiento. Pasar por el cuerpo y comprobar que las puertas se abren al derrotar al último enemigo durante el vuelo.
- Recoger drops tras un combate y revisar los dientes con `spawn list` y `spawn <id>`. Comprobar que un diente que Nyam no pueda recoger sigue desplazándose sin bloquearlo.
- Agotar la salud y comprobar la animación de derrota, la pausa y el retorno al menú.

## Evidencia y pendientes

Pasaron el build completo y la generación JavaScript de TeaVM. El usuario jugó tras retirar el runtime de la campaña legacy y no observó regresiones. Falta repetir la validación en navegador y móvil.

Queda validar en juego la entrada y salida de los portales cuadrados con una seed y pieza identificadas.

## Migración de escala a metros

El área compilado conserva interiores de 15×6 m y 15×12 m con celdas de 0,5 m. Verificación estática de las siete rooms, sus llegadas de puertas y la importación de los dos catálogos independientes. Intro conserva tres cantos de entrada asistida y el terreno cargado usa sólidos completos. Comprobar en juego la entrada por ambos lados de los pasos bajos, el doble salto, Speed inicial de 3,8 m/s y el encuadre. La comprobación de sensación de juego queda pendiente de prueba manual.

## Prueba de room base ampliada

La room base pasa a 18×8 m y la variante alta a 18×16 m, manteniendo tiles de 0,5 m. La cámara base encuadra 20×12,22 m, frente a los 17×10,39 m anteriores. A igual ventana, los actores se dibujan aproximadamente al 85 % del tamaño anterior.

La composición existente se desplaza 1,5 m hacia la derecha. Se añaden 1,5 m a cada lateral y 2 m por arriba de la room base. Los apoyos que alcanzaban el límite lateral se prolongan hasta el nuevo límite. La variante alta añade 4 m por arriba. Las alturas de plataformas, los huecos interiores, los stats y las poblaciones se conservan. Se comprueban la carga de las siete rooms, sus llegadas de puertas y los tres cantos de entrada asistida de Intro. El build completo pasa.

Pendiente de prueba manual la legibilidad de Nyam y Walker, el encuadre completo de las rooms base y el espacio disponible para saltar y combatir, especialmente en `room walkers` y `room boofs`.

## Criaturas redondas y tamaños relativos

Las cinco especies actuales usan las fuentes y proporciones de la [guía de arte](ART_GUIDE.md#criaturas-redondas-en-aseprite). Probar `room walkers`, `room hoppers` y `room boofs`. Con F10, comprobar que las cajas siguen las proporciones acordadas y que los walkers pequeños reciben el beam al disparar desde el suelo. Revisar aviso, carga, recuperación, salto, captura y remate, incluyendo la pose final del cuerpo al aterrizar. En los Walkers, comprobar la marcha lenta de las cuatro patas y sus anclajes, el cambio brusco de ritmo y el polvo al huir o cargar, la lectura de las tres carcasas y la bolsa de Walker X agitada con gotas y humo durante el aviso y la carga. Validar en juego la lectura de las especies pequeñas y la expresión y escala de Boof junto a Nyam.

Para la familia de moscas, ejecutar `room black_flies`, `room green_flies` y `room red_flies`. Cada sala vacía contiene cinco criaturas de la variante correspondiente. Verificar que la negra queda suspendida sin otras moscas cerca y es inofensiva, que la verde persigue atravesando plataformas y rodeando bloques sólidos, que F11 muestra todas las tiles salvo las `SOLID` dentro de la sala, que una destrucción de bloques abre una nueva ruta, y comprobar el enjambre rojo según el procedimiento siguiente. Para negras y verdes, comprobar que cada mosca evita a sus hermanas al volar, que el grupo continúa atravesando pasos estrechos sin bloquearse, que llega con pequeñas variaciones individuales y que sigue recuperando posiciones válidas de vuelo al liberar cautivos. Comprobar la captura y la resolución de sala con las tres especies. Probar también una verde que aparezca dentro de una tile `SOLID` y comprobar que se incorpora al grafo, incluso tras liberar una burbuja. Si Nyam sale del grafo, comprobar que la verde alcanza su última posición válida y retoma la persecución cuando vuelve a existir ruta.

Evidencia histórica anterior al cambio a `SOLID_ONLY`. En la comprobación aislada de navegación, una mosca con caja de 12×12 px rodeó una pared de tiles TOP, alcanzó la última posición accesible aunque el objetivo pasara a una tile bloqueada, y obtuvo una salida física desde una tile TOP. Al sustituirla por SOLID, la consulta de recuperación devolvió el nodo libre más cercano. La comprobación aislada de vuelo con cinco moscas verdes superpuestas produjo puntos de tile diferentes, permitió rodear una barrera de tiles TOP en ambos sentidos y mostró al grupo distribuido cerca del objetivo. Cinco moscas negras inicialmente superpuestas se apartaron usando sus propias velocidades. La roja pasó de vuelo a aviso al entrar en alcance, alcanzó 2,34 m/s en la carga y volvió al vuelo durante el cooldown. Con los perfiles de terreno, comprobar el avance de la líder roja hacia el lateral y la parte inferior de una plataforma con solo colisión superior y empujar una burbuja contra esas superficies. En la comprobación aislada, `FACES` atravesó una tile TOP lateralmente y desde abajo, `FULL_CELL` detuvo esos desplazamientos y `ROOM_BOUNDS` permitió cruzarla. La roja terminó su carga al alcanzar la tile. La burbuja quedó detenida hasta retirar la colisión, la verde se recuperó desde una posición inicialmente ocupada y los tres emisores de `the_lobby` conservaron espacio para emitir.

Validación pendiente del enjambre rojo: en `room red_flies`, comprobar que solo una roja lidera y rodea obstáculos, mientras las demás vuelan desde el spawn hacia una órbita común atravesando el terreno interior. Ninguna roja debe avisar ni cargar, tampoco al acercarse a Nyam. Comprobar el avance de la líder al doble de la velocidad anterior y el giro y la incorporación de las seguidoras al triple, con los valores de [Criaturas](CREATURES.md#criaturas-implementadas). Verificar que mantienen la formación al perseguir y que, al liberar una seguidora, vuelve directamente a su puesto móvil atravesando el terreno interior. Capturar o derrotar a la líder y comprobar el relevo por la disponible más antigua, incluida una sucesora que se encuentre dentro de terreno. Capturar todas, liberar una y después otras: la primera liberada lidera y las restantes se incorporan a su órbita, sin actor central adicional. Comprobar cierre de sala y ausencia de cambios en negras y verdes. Las comprobaciones aisladas anteriores corresponden al vuelo rojo anterior, no validan esta formación.


Para Foll, colocar el objeto `FOLL` del tileset `green_hill_creatures` en el layout de una sala y compilarla. Comprobar el aviso y el disparo periódico en ambos sentidos, el bloqueo por paredes y bloques sólidos, el daño y la esquiva, y que una captura durante el aviso interrumpe el disparo. Comprobar que la rueda gira, el núcleo carga antes del disparo, el proyectil de saliva sale del pecho, es visible sobre el fondo, salpica al impactar y las expresiones de pantalla se leen a escala de juego.

Para Banqui, colocar el objeto `BANQUI` del tileset `green_hill_creatures` en el layout de una sala y compilarla. Comprobar los saltos cíclicos, el giro al encontrar paredes, la pausa al aterrizar y la caída a plataformas inferiores. Probar también el daño por contacto, la captura y la recuperación al escapar. Comprobar visualmente la compresión y extensión de la cola, su apoyo al aterrizar y la escala de la criatura junto a Nyam.

Validación estática completada con 108 regiones normales de las cinco especies redondas, las páginas del atlas presentes y los 15 spawns de los layouts actuales despejados para las nuevas cajas. Las fuentes Aseprite tienen los pies alineados y margen superior y lateral en todas las poses. La exportación repetida conserva idénticos el atlas y los PNG. El build completo pasa. La validación en juego queda pendiente.

## Burbujas rediseñadas y cautivos

En Intro, capturar el Dummy y comprobar su pose de dianas compactas dentro del cristal. En `room walkers`, `room hoppers` y `room boofs`, capturar cada especie y comprobar las dos poses de forcejeo, el centrado y la lectura de la cara bajo los brillos. Probar capturas en pasos estrechos para comprobar que el dibujo cabe en una burbuja reducida.

Dejar envejecer burbujas vacías y ocupadas para revisar reposo, aviso, destellos y expiración. Empujarlas desde ambos lados para comprobar la deformación. Reventar una captura directamente y en cadena, y revisar las gotas del estallido. Dejar caducar otra captura y comprobar la liberación, la media resistencia y el enfado. La prueba visual dentro del juego queda pendiente.

En la revisión de las burbujas celestes, comprobar el desplazamiento del reflejo lavanda, la legibilidad del cautivo, las fases de desgaste, la presión y los destellos breves al estallar o caducar. El nuevo atlas contiene 40 frames y mantiene el centro transparente.

Validación estática anterior completada con 24 frames de burbuja y 12 poses de captura presentes, únicas y dentro de sus PNG. Se compararon los 117 frames normales anteriores píxel a píxel. Los tres exportadores producen idénticos PNG y contenido del atlas al repetirse. El build completo pasa.

## Paneles neutros del escenario

La primera integración sustituye el fondo legacy y las figuras del terreno por el kit nativo de paneles. Verificación estática mediante la composición de intro y build Gradle completo. Pendiente validación manual en ejecución de lectura de Nyam y criaturas, distinción SOLID/BG, extremos de PLATFORM/SLAB, cantos asistidos, huecos laterales y continuidad al desplazar la cámara en gallery. No se modifican mapas ni contratos físicos.

### Catálogo estructural de tamaños variables

La pasada incorpora 20 módulos nativos en Aseprite, un catálogo de autoría y un exportador que valida IDs, dimensiones, peso y piezas de relleno antes de reemplazar assets. La composición estática de intro se obtiene de las colocaciones del compositor de Java y se revisa con Nyam a escala nativa.

Una inspección temporal fuera del repositorio verificó 700 composiciones, las siete rooms de the_lobby con 100 seeds cada una: cobertura completa, ausencia de solapes, material compatible, repetibilidad y recuperación de la composición tras cambiar y restaurar una celda. Build Gradle completo correcto. Pendiente prueba manual del aspecto en movimiento, contraste, repisas, cantos asistidos y reentrada. El fondo y el perímetro se conservan para iteraciones separadas.

### Pantallas de fondo de 1×1 m

Integrada una máscara de cristal de 32×32 px sobre un panorama continuo nativo de 576×256 px. Comparación estática apagado/encendido en intro y revisión de UV contra la implementación de SpriteBatch. El panorama y la máscara son fuentes Aseprite independientes. Build completo y `git diff --check` correctos. Pendiente comprobar jugando el contraste con criaturas, burbujas y pickups, las juntas al desplazarse la cámara y la prolongación del cielo en gallery. La versión apagada se conserva como asset; esta prueba muestra todas las pantallas encendidas.

### Primera familia estructural adaptada de ImageGen

Seis fuentes sustituidas mediante recorte y reducción en Aseprite, conservando IDs, tamaños, pesos, compositor y física. La tapa compartida también procede de la imagen generada. Revisión visual nativa de las piezas y comparación estática de intro con la misma disposición antes/después. Exportación del atlas y build completo correctos. Pendiente validación manual de volumen, legibilidad de repisas y encajes junto a los módulos de la primera pasada. No se lanzó la aplicación.

### Contraste de fondo y paneles

Ajustadas las fuentes Aseprite de paisaje y máscara, sin cambios de código o geometría. Comparación estática con el original, un acabado suave y otro luminoso; el luminoso queda activo. Exportación de assets y build completo correctos. Pendiente comprobar jugando la lectura de Nyam, criaturas, proyectiles y burbujas contra las zonas claras y oscuras del paisaje.

### Tramos del marco y capa de iluminación

Integrada una familia Aseprite de tramos horizontales y verticales de 1, 2 y 3 tiles, esquina y lámparas separadas. La adaptación procede de arte generado y reducido en Aseprite. El reparto de estructura usa seed, mientras las luces mantienen separación y fase regulares desde el catálogo.

Inspección temporal fuera del repositorio de 700 composiciones, las siete rooms de the_lobby con 100 seeds: cobertura exacta del perímetro anterior sin solapes, huecos de puertas conservados, repetibilidad y posiciones de lámpara independientes de las tiradas de tramos. Revisada la composición nativa de intro. Build completo y `git diff --check` correctos. Pendiente comprobar jugando esquinas, remates junto a puertas, escala de las luces y continuidad en gallery. No se lanzó la aplicación.

### Sombras y lámparas superiores

El perímetro conserva cobertura y puertas al limitar las lámparas al lado superior; reinspeccionadas las 700 composiciones. Añadidas sombras de silueta exclusivamente hacia abajo y una máscara de halo ámbar cargada desde el atlas de GAME. Se revisó una composición estática aproximada en Aseprite y la restauración de color y mezcla del batch en código. Build completo y compilación final de core correctos, además de `git diff --check`. Pendiente validación manual de intensidad, repisas, lectura de actores y ausencia de tinte en entidades posteriores. No se lanzó la aplicación.

### Puertas del parque

La primera adaptación de la referencia lateral usa cuatro sprites nativos para puerta lateral y frontal, cada una abierta y cerrada. Revisar en una run los huecos W/E con persiana durante el combate y abiertos tras resolverlo. Si el acceso potencial no quedó conectado por la distribución, debe desaparecer: el marco lateral se dibuja continuo y no aparece puerta frontal. Revisar la lectura de la frontal al pulsar W: su boca visible es más ancha que el rectángulo de interacción actual. En `gallery`, inspeccionar las puertas laterales altas y la frontal N. F10 permite comparar los sprites con los conectores físicos enlazados; comprobar que los remates no ocultan a Nyam ni parecen una barrera cuando el paso está abierto. La prueba visual dentro del juego queda pendiente.

## Terreno por caras y dos capas de autoría

`intro.tmx` se compila desde `terrain`/`collision`; los seis mapas restantes conservan
la importación del formato anterior. Verificar bordes internos indicados manualmente,
continuidad de cubiertas, variantes de base estables al volver a una sala y lectura
de colisión con F10/F11. La revisión de feeling y presentación se realiza jugando;
no se ha lanzado la aplicación como parte de esta migración.

Verificación de esta migración: `make compile-room` compila las siete salas y
el build Gradle completo pasa. Una inspección de la API con JShell, sin abrir
el juego ni añadir tests al repositorio, carga las siete salas y sus mapas de
navegación y comprueba con `PhysicsSystem` ascenso, aterrizaje, descenso del apoyo
actual y cruces independientes de LEFT/RIGHT. Pendiente comprobar manualmente
el salto de canto, el agachado, las burbujas, las criaturas y el nuevo arte.

### Puertas superpuestas, 4 tiles de altura

Fuentes unificadas en `doors.aseprite`; exportación de las cuatro capas verificada.
Los siete mapas del área compilan con frontales 4×4, manteniendo su centro y base.
Verificación manual pendiente: paso lateral por el hueco, interacción frontal,
solapamiento con caras TOP/laterales, llegada y reentrada, cierre durante combate
y ajuste visual de los 16 px exteriores / 8 interiores.

El usuario valida visualmente el resultado y el acceso tras corregir el umbral:
ambas puertas admiten el cuerpo entre 0 y 3,5 tiles desde la base, sin salto obligatorio.
Compilación completa y `git diff --check` correctos; la corrección final del umbral
pasa también `:core:compileJava`.

### Prueba de intro con tileset manual

`make compile-room` compila solo `the_lobby/1x1/intro` como `previewRoom`.
Se verifican por inspección la conservación de las celdas pintadas y de todas las
máscaras físicas, así como la copia de las imágenes referenciadas. JShell carga
la room versión 3, encuentra el spawn inicial y genera una sola sala con seed 42.
La compilación normal de las siete rooms se comprueba en memoria sin reemplazar
el paquete de prueba. Build completo correcto. No se ha ejecutado la aplicación.
Validación manual pendiente: correspondencia visual con Tiled, plataformas y
saltos, props, captura/burbujas y perímetro dentro de intro.

### Migración completa al tileset manual de Earm

Las seis rooms restantes de `the_lobby` pasan a `tiles`, `props` y `collision`.
La igualdad de cada cara física antes/después se comprueba cargando ambos
catálogos con `RoomLoader`, además de los spawns iniciales y todas las llegadas.
Enemigos, conectores, portales, emisores y atractores conservan su autoría.
`intro.tmx` no se modifica en este paso. Se añaden props en espacios libres de
las seis rooms, sin cambiar terreno físico ni poblar nuevas criaturas.

`make compile-room` vuelve a compilar siete rooms sin filtro. Se generan y validan
30 seeds completas con el catálogo migrado. Build completo y `git diff --check`
correctos. No se ha abierto el juego; queda pendiente la revisión manual de arte,
decoración, transiciones y combates en el recorrido completo.

### Rooms compactas de 24×12

Tras la prueba aislada de intro, se adapta el catálogo completo a la base descrita en [P6.C](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales). Se recolocan terreno, caras físicas, decoraciones y objetos sobre la cuadrícula, conservando el tamaño de sprites, props, puertas y actores. La room alta pasa a 24×24.

Verificación: compilación de las siete rooms, build completo, carga real con `RoomLoader`, aparición inicial y llegada por cada conector, y generación de 30 pisos (seeds 0–29). Pendiente: recorrido manual de todas las rooms, accesibilidad de plataformas y ritmo de los encuentros con sus poblaciones actuales. No se ha ejecutado la aplicación.

### Densidad global de arte a 64 px/m

Se duplican las fuentes activas, los assets exportados y las coordenadas de objetos de las siete rooms; las tiles pasan de 16 a 32 px manteniendo 0,5 m. Los cambios de canvas de Nyam y el beam se dibujan con sus medidas nativas por eje, sin un canvas fijo en metros. Se conservan las fuentes duplicadas manualmente por el autor.

Verificación: exportación completa, compilación del área, build completo, igualdad de cuadrículas físicas y layouts, equivalencia en metros de puertas/portales/emisores, carga de las siete rooms y generación de 30 pisos. Pendiente: revisión visual jugando; no se ha abierto la aplicación.

### Catálogos por tema y grupos de props

Se migran las siete rooms y las dos plantillas a `bg_props`/`fg_props`, con
catálogo compartido en `tilesets/green_hill/{props,creatures}.*`. La comparación
con el paquete anterior conserva física, contenido, puertas y celdas visuales;
el orden de composición pasa a ser el orden real de Tiled en cada grupo.

Verificación: exportación de ambos tilesets, compilación del área, grupos vacíos,
tres capas de primer plano en orden y textura compartida entre capas, carga real
con `RoomLoader` de versiones 3 y 4, llegadas por todos los conectores y 30 seeds.
Build completo y `git diff --check` correctos. Pendiente: comprobar visualmente
superposiciones de primer plano jugando; no se ha abierto la aplicación.

### Fuente única del perímetro

Se reúnen diez fuentes en `perimeter.aseprite`, con grupos por función y tamaño
MxN y recorte desde la esquina superior izquierda. Se verifica igualdad exacta de
píxeles de las diez piezas antes de retirar las fuentes separadas, y un caso de
píxel fuera del recorte produce error con la ruta de grupo/capa. El exportador
genera atlas y catálogo; los pesos de variantes pasan a ser uniformes (1).
Las regiones, medidas, halo y separación de luces se conservan.

### Fuentes por tema y entorno del área

Las fuentes externas se reorganizan en actors/themes/rooms/references/legacy.
Se verifican 125 referencias XML existentes y la igualdad de todos los PNG antes
y después del movimiento. Las siete rooms conservan el paquete runtime; las
plantillas compilan desde `rooms/templates/`. El entorno Park se exporta bajo
`data/game/environments/park/`, conservando exactamente los siete archivos runtime.

Verificación: exportación completa, compilación del área, build completo, carga
de rooms y versiones anteriores, llegadas por conectores y 30 seeds. La creación
de piso, la apertura de intro desde consola y el fallback para áreas nuevos
seleccionan PARK; sus rutas runtime existen. Pendiente: revisión visual jugando.

### Terminología de áreas

El catálogo pasa de world a area: clases AreaConfig/AreaLoader/AreaDefinition,
`rooms/the_lobby`, paquetes `data/areas/` con formato `nyam-area` versión 2 y comando
`make compile-area AREA=the_lobby`. Se conserva el contenido exacto del catálogo,
cambiando únicamente formato y prefijo de las imágenes empaquetadas.
Verificación: compilación de las siete rooms, build completo, llegadas por todos
los conectores, 30 seeds, apertura por consola y selección/fallback PARK. Las
coordenadas de simulación y ActorWorld conservan su nomenclatura técnica.

### Separación de arte externo y diseño versionado

`design/art` enlaza iCloud; `design/game` conserva rooms, PNG/TSX de Tiled y
herramientas históricas. La exportación de arte escribe en game/assets; la
compilación de áreas usa solo game. Se valida la exportación completa y la
compilación sin el symlink de arte, junto al build completo.

### Tilesets descubiertos por archivo

La exportación descubre todos los Aseprite del primer nivel de cada tema y genera
nombres `<tema>_<archivo>`. Se verifica la exportación de park_tiles, park_props,
green_hill_props y green_hill_creatures; las referencias de las rooms se migran
conservando los cambios previos del autor en intro. La metadata de criaturas
permanece idéntica. Una comprobación temporal valida capas de nombres libres,
grupo anidado, opacidad parcial y exclusión de una guía oculta. Exportación
completa, compilación de rooms, build y diff --check correctos.

### Adyacencias conectadas del recorrido

`RoomGenerator` filtra las posiciones que dejarían una room junto a otra sin
puertas compatibles. Una inspección temporal fuera del repositorio genera las
seeds 0–999 con el catálogo actual: las 1.000 completan la generación y sus 5.192
parejas adyacentes tienen enlace. Aparecen las siete piezas del catálogo.
Compilación de `:core:compileJava` con Java 17 y `git diff --check` correctos.
Pendiente revisión visual del recorrido y sus conexiones jugando; no se ha
abierto la aplicación.

### Minimapa compacto y ampliado

El mapa del HUD sustituye los colores por room, números, seed y marcadores de
debug por siluetas neutras, resaltado de la room actual y pasos entre rooms
enlazadas. La vista compacta recorta alrededor de la actual y mantener TAB
muestra el recorrido completo centrado. Se conserva la visibilidad de todas las
rooms. Compilación de `:core:compileJava` con Java 17 y `git diff --check` correctos.

Pendiente comprobar jugando el tamaño y contraste de ambas vistas, el recorte
parcial al cambiar de room, la silueta de gallery, el ajuste del mapa completo al
redimensionar y la vuelta inmediata al soltar TAB. Comprobar también que TAB no
cambia pantalla completa durante la partida ni amplía con la consola abierta.
No se ha abierto la aplicación.

El usuario ha probado el minimapa y confirma que funciona sin observar anomalías.
Esta prueba no detalla los casos anteriores individualmente.

### Sprites de dientes en HUD y drops

El HUD y los cuatro tipos de pickup usan las cinco regiones `TEETH_*` exportadas
desde Aseprite. Se retiran los cuadrados dibujados y las texturas provisionales
creadas por room. El HUD conserva el contenedor debajo de la mitad normal; las
caries y los drops muestran su pieza sin base. Compilación de `:core:compileJava`
con Java 17 y `git diff --check` correctos.

Pendiente comprobar jugando tamaño y contraste del HUD, alineación de la mitad
sobre su contenedor, pérdida y recuperación de vida y los drops con `spawn 1`,
`spawn 2`, `spawn 3` y `spawn 4`: giro en vuelo, reposo, recogida y conservación al
salir y volver a la room. No se ha abierto la aplicación.

El usuario ha probado la integración y confirma que por ahora funciona bien.
La prueba no detalla los casos anteriores individualmente.

## Paneles destruibles resistentes

Autoría y ciclo de vida en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#bloques-destruibles). Para validar, pintar un bloque aislado, dos apilados y una barrera con `BROKEN` de `room-tiles.tsx` en `collision`, compilar el área y abrir la room. Comprobar que Nyam y las criaturas chocan desde los cuatro lados, que se puede saltar sobre el bloque pero no atravesarlo agachándose, y que los disparos no lo rompen. F11 debe reflejar los apoyos y huecos antes y después de `destroyblocks`. Probar también el estallido de un Walker cerca del bloque, la animación de rotura y la ausencia del bloque al volver a la sala; `restart` debe regenerarlo.

Verificación: `make compile-assets`, compilación completa de `the_lobby`, build de Gradle y `git diff --check`. Se comprobó la compilación en memoria de un objeto Tiled en Intro, su carga, el bloqueo físico por los cuatro lados, la visión, la liberación al retirar al actor, la recuperación de la colisión base y la invalidación de los apoyos. Intro contiene dos columnas de tres bloques. El autor confirmó que funcionan en juego tras colocarlos como objetos y compilar la room. Queda por comprobar individualmente cada caso de la lista anterior.

La paleta técnica se unificó en `room-tools.tsx` y se migraron las siete rooms de The Lobby y las dos plantillas. La comparación de sus definiciones compiladas antes y después resultó idéntica (incluidas las capas visuales, máscaras, atractores y contenido). La exportación CLI de Tiled verificó las nueve piezas con las referencias correctas de colisión y atractores.

La paleta pasó posteriormente a `room-objects.tsx`, con SOLID, puertas y emisores orientados. Se fusionaron las capas `connectors` y `objects` en las siete rooms y las dos plantillas. La migración conserva exactamente las posiciones y slots de los conectores, los segmentos de emisión, los objetos y las capas visuales; se retiraron las caras de colisión conflictivas de las huellas reservadas (17 celdas). La exportación CLI de Tiled abrió las nueve piezas y el build completo pasó. Se cargaron las siete rooms y se comprobaron posiciones de llegada válidas en sus 22 puertas, la carga de SOLID, las cuatro orientaciones de emisión y el rechazo de celdas SOLID en las tres filas inferiores de puertas y accesos laterales, así como en las huellas de emisores. Se comprobó que la fila superior de las puertas y sus accesos admite SOLID. Pendiente revisar jugando las plataformas afectadas después del nuevo pintado de las rooms.

## Fuego y cenizas

[Intro](../design/game/rooms/the_lobby/intro/1x1/intro.tmx) tiene dos fuegos encendidos en las celdas (6, 8) y (6, 4), medidas desde abajo. Cada actor muestra sus propias cenizas al apagarse. Ver [autoría y valores de prueba](REMAKE_DIRECTION.md#fuego).

- Abrir `room intro` y activar F10. Comprobar que la caja de ataque y la zona vulnerable ocupan la misma tile durante toda la animación. Cruzar la llama y comprobar el daño y la invulnerabilidad de Nyam.
- Disparar dos veces a una llama y comprobar que sigue encendida. El tercer impacto debe apagarla. Apagar la otra con una lata de refresco. En ambos casos deben quedar las cenizas y poder cruzar la celda sin daño.
- Probar un fuego colocado directamente en estado apagado. Debe mostrar las cenizas desde el inicio, permitir el paso de proyectiles y carecer de caja de ataque activa en F10.
- En una run con varias salas, apagar una llama y dar dos impactos a la otra. Salir y regresar a Intro. Comprobar el [estado al regresar](GAME_DESIGN.md#p7e--trampas-e-infraestructura-del-parque) y que `restart` recupera ambas llamas.

El autor confirmó la lectura de la llama en juego. Se verificó en memoria la compilación de ambos estados, el intervalo de daño por llama y el apagado por proyectiles y explosión. Queda pendiente comprobar en juego las cenizas, el daño y la reentrada.

## Refrescos

Validación sin abrir la aplicación: compilación de assets, build de Gradle y
comprobaciones en memoria del inventario, `soda`, `spawn 10`, vuelo y recogida del
pickup una sola vez, mechas independientes, desgaste de criaturas, alcance con
un panel SOLID y una plataforma TOP, protección durante la misma explosión y
comportamiento previo de Walker X. Los valores y la integración se describen en
[GAME_DESIGN.md](GAME_DESIGN.md#p9a--comida-bebidas-y-economía) y
[REMAKE_DIRECTION.md](REMAKE_DIRECTION.md#refrescos).

En memoria se comprobó el impacto único sobre dos tiles, la exclusión de diagonales, la apertura de una ruta al retirar un panel y la ausencia de impactos con origen en TOP. En partida, comprobar que el estallido se centra en la tile de la lata y que la cruz se corta ante una plataforma.

En memoria, Walker B y Walker X alcanzaron la lata en carga y pasaron a recuperación sin desplazarla. Una lata en movimiento se detuvo contra un cuerpo terrestre y atravesó uno sin gravedad. En partida, probar el bloqueo en ambos sentidos, saltar por encima de la lata y comprobar que las burbujas la atraviesan.

Pendiente verificar jugando el contador bajo los dientes y el pickup de `spawn 10`,
colocar con E en suelo y aire, empujar una lata desde una plataforma, observar
la agitación y espuma, recibir daño con Nyam y romper los paneles de Intro.
Probar dos latas colocadas en momentos distintos y volver a una sala con un
pickup sin recoger.

El usuario confirma que la primera integración se ve bien. Se ha adelantado la
colocación según la orientación de Nyam y se ha limitado el inventario a 99.
Compilación de core correcta y comprobación en memoria de que `soda 100` queda en
99, el pickup permanece con el inventario lleno y permite volver a 99 después
de gastar una unidad. Pendiente comprobar la colocación hacia ambos lados y
junto a una pared.
