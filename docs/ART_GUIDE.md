# Nyam Nyam — Guía de arte y escala visual

Fuente de verdad de la **escala visual y las convenciones de producción de arte**. El diseño jugable pertenece a [GAME_DESIGN.md](GAME_DESIGN.md), la arquitectura a [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md) y el alcance de implementación a [PROTOTYPE.md](PROTOTYPE.md). Esta guía no modifica colisiones, cámara ni tareas en curso.

## Base de producción provisional

**Personajes normales: canvas nativo de 36×36 px**, con cabeza dominante y cuerpo sugerido. Mantener el encuadre actual como referencia de las pruebas de arte. Esta base procede de las comparativas visuales aportadas por el autor; se revisará si las animaciones o nuevas pruebas de gameplay lo requieren.

El canvas incluye transparencia: no implica una silueta de 36 px de ancho ni una hitbox de ese tamaño. Diseñar primero para legibilidad, personalidad y espacio disponible en escena.

## Referencia técnica actual

La escala visual usa 32 px por metro. Cada tile de terreno mide 16×16 px y representa 0,5×0,5 m. El canvas de personajes conserva su tamaño nativo al cambiar la cuadrícula. El contrato de conversión pertenece a [las unidades de simulación](REMAKE_DIRECTION.md#unidades-de-la-simulación).

Para integrar un sprite, consultar la [cámara](REMAKE_DIRECTION.md#cámara), el [cuerpo de Nyam](REMAKE_DIRECTION.md#materiales-y-doble-salto) y la [geometría de salas](GAME_DESIGN.md#p6c--mapa-modular-y-salas-artesanales).

Comprobar alineación al suelo, centrado y márgenes transparentes al integrar el frame. Conservar la caja física vigente al cambiar el canvas del sprite. Los menús legacy sirven como referencia histórica.

## Qué mostraron las comparativas

El personaje anterior dedica casi toda su silueta a la cara: funciona como una cabeza con patas. Un bípedo con torso, brazos y rasgos propios necesita repartir ese mismo espacio.

Según las pruebas aportadas, se compararon versiones aisladas de 96×96, 48×48 y 32×32, y tamaños en escena actual, 36×36, 40×40 y 48×48:

- **96×96:** conserva detalle y personalidad; útil como referencia, retrato o promo, sin usarlo directamente a ese tamaño en gameplay normal.
- **48×48:** buena lectura, pero más presencia y menos aire en la sala. 40×40 también aumenta esa presencia respecto a 36×36.
- **32×32:** viable, con menos margen para una anatomía bípeda y rasgos adicionales.
- **36×36:** equilibrio elegido para producción. La muestra tenía una silueta aproximada de 28×34 px dentro del canvas, aun sin ajuste manual nativo. No es una caja obligatoria para todos los sprites.

Son observaciones visuales, no una medición final de todas las animaciones ni del rendimiento.

## Lenguaje de los glotones

Criaturas caricaturescas y cómicas. El contexto narrativo y el tono del mundo se definen en [GAME_DESIGN.md](GAME_DESIGN.md#p1--premisa-global). Pensarlas como **cabezones glotones bípedos con cuerpo sugerido**, no como humanoides pequeños llenos de detalle.

- Cabeza dominante: referencia aproximada del 65–75 % de la altura percibida, flexible según la silueta.
- Cuerpo y barriga simples, brazos y piernas cortos, pies mínimos.
- Cara, silueta y postura por delante de detalles internos: ojos grandes, boca clara y dientes simplificados.
- Baba, lengua, babero u otros detalles solo cuando aporten lectura. Uno o dos píxeles bien colocados pueden bastar.

### Base compartida y diferencias

Los glotones deben sentirse de una misma especie base. Compartir proporción cabeza/cuerpo, altura general, escala de ojos, extremidades, línea de suelo, outline, familia de expresiones y sombreado. La coherencia anatómica de Isaac es una referencia, no una plantilla que reproducir.

Cada personaje se apoya en **uno o dos rasgos distintivos**: color, orejas, alas, lengua, colmillos, antenas, cuernos, cola, manchas o accesorio. Las variaciones funcionales deben seguir siendo reconocibles sin romper la base común.

Un objeto característico puede diferenciar a un glotón: pañuelo, caramelo, cucharita, corona o bollo son ejemplos, no asignaciones cerradas. No imponer el mismo objeto a todos ni recargar el canvas con accesorios.

## Producción y animación

- El arte grande puede servir de concepto. Al adaptarlo a la escala de producción, simplificar y ajustar los píxeles directamente.
- Validar silueta y contraste sobre fondos de gameplay, en movimiento y con HUD; no solo sobre un fondo neutro o con zoom del editor.
- Mantener anclaje al suelo, posición de ojos y centro visual consistentes en las poses neutras y entre personajes. Los desplazamientos expresivos de una animación deben ser intencionales, sin vibración accidental entre frames.
- Base de animaciones propuesta: `idle`, `run`, `jump`, `fall`, `attack`, `hurt`. Es una lista artística; no exige nuevos nombres de estado o regiones de atlas. Verificar el contrato existente antes de exportar.
- Revisar especialmente rasgos de ataque y deformaciones: la lengua, alas o efectos pueden necesitar frames/elementos adicionales; no ampliar por ello todos los frames sin evaluar el caso.

| Familia de arte | Orientación de producción |
| --- | --- |
| Glotones normales | [Base de producción](#base-de-producción-provisional) |
| Enemigos pequeños o simples | 36×36 o menos según rol; no obliga a cambiar todos los enemigos actuales |
| Especiales / minibosses | Considerar 48×48 o 64×64 si el diseño lo requiere |
| Bosses nuevos | Tamaño por caso: 64×64, 96×96 o mayor; no redefine sus dimensiones lógicas actuales |
| Retratos, selección, UI y promo | Piezas independientes de mayor resolución, por ejemplo 64×64 o 96×96 |

El tamaño contenido ayuda a limitar superficie de frames, memoria de texturas y trabajo de dibujo. El coste real también depende de número de frames, atlas y efectos: **36×36 no es por sí solo una garantía de rendimiento HTML/móvil**.

## Validación pendiente

Probar el primer personaje nativo con animaciones dentro del encuadre actual, sobre fondos representativos y en móvil. Revisar lectura de cara y rasgo dominante, diferenciación entre personajes, alineación con suelo/colisión y espacio visual durante el combate. Reajustar esta guía si esas pruebas lo piden; no aumentar cámara o hitbox automáticamente para acomodar el arte.

## Piloto de Nyam en Aseprite

La [fuente editable de Nyam](../art_files/actors/nyam/prototype/nyam.aseprite) contiene 55 frames de 36×36 px, con orientación derecha, apoyo en y=35 y duración habitual de 100 ms por frame. El mordisco de PixelLab usa cuatro poses de 30 ms durante la ventana activa y dos de 40 ms durante la disipación. La [pose aprobada](../art_files/actors/nyam/prototype/reference-idle.png) sirve como referencia al redibujar el prototipo.

Editar las poses dentro de los tags `idle`, `run`, `jump`, `fall`, `dead`, `fire`, `eat`, `bite`, `hurt`, `crouch`, `crawl`, `side`, `top` y `bottom`. Para comparar el arte final con el prototipo, conservar el apoyo y las duraciones en la timeline. El efecto de dientes de aire se dibuja aparte.

Desde la raíz, exportar la hoja con `aseprite -b art_files/actors/nyam/prototype/nyam.aseprite --sheet assets/data/game/nyam-prototype.png --sheet-type horizontal`. Si cambia el número u orden de frames, actualizar las regiones indexadas de la página `nyam-prototype.png` en `assets/data/game/game.atlas`. El renderer sincroniza el tag `bite` con el progreso del gesto.

El beam tiene una [fuente Aseprite propia](../art_files/actors/nyam/prototype/beam.aseprite) con los tags `flight` e `impact`. Se exporta como hoja horizontal de frames de 32×32 px en `assets/data/game/nyam-beam.png`.

Las [fauces espectrales](../art_files/actors/nyam/prototype/bite.aseprite) comparten un anclaje en los labios de Nyam. El humo crece hacia delante dentro del canvas de 40×36 px. El cuarto frame cierra las fauces y la boca de Nyam a la vez. El tag `bite` usa cuatro poses de 30 ms y `puff` disipa los restos con dos poses de 40 ms.

## Criaturas del prototipo

Cada especie jugable y el Dummy tienen una [fuente Aseprite](../art_files/actors/creatures) con poses orientadas a la derecha. La [comparativa animada](../art_files/actors/creatures/actions.gif) reúne Walker, respondón, explosivo, Hopper, Boof y Dummy, de izquierda a derecha.

Cada tag identifica una acción visual. Todos incluyen `idle`, `walk`, `hurt` y `dead`. Los demás tags corresponden a la conducta de cada especie. El aviso se dibuja dentro del frame para conservar su posición respecto a la cabeza. Alinear los pies al borde inferior del canvas y mantener la escala de píxeles de mundo al exportar.

Desde la raíz, por ejemplo, `aseprite -b art_files/actors/creatures/hopper.aseprite --sheet assets/data/game/creature-hopper.png --sheet-type horizontal`. El atlas indexa los frames por especie y tag, empezando en cero para cada tag. Actualizar esas regiones si cambia la distribución de la hoja. La cadencia del prototipo es de 100 ms por frame.
