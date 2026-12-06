# Nyam Nyam — Validación del revamp

El diseño jugable vive en [GAME_DESIGN.md](GAME_DESIGN.md) y el contrato técnico en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Alcance del revamp

La validación cubre [movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional), [combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y [recorridos con seed](REMAKE_DIRECTION.md#generación-reproducible). Para preparar una sala, seguir el [contrato de compilación](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación).

## Objetivo actual — movilidad y terreno

Usar los [controles del revamp](REMAKE_DIRECTION.md#controles-y-consola).

- Intentar coronar la plataforma a cinco tiles desde ambos lados con una segunda pulsación de salto. Activar F10 para localizar los cantos de SOLID y comprobar que el lateral de PLATFORM no concede el salto.
- Pintar REBOUND en un hueco. Mantener salto al caer sobre la tile y comprobar que se atraviesa. Soltar y volver a pulsar al cruzarla para gastar el doble salto, repetir la pulsación antes de aterrizar y comprobar que la carga se recupera después de rebotar sobre una burbuja.
- Probar disparo y movimiento durante el doble salto, plataformas finas desde abajo y sólidos en pasos estrechos.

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

Cada run de `world_01` empieza en `intro`, una sala despejada con un muñeco que patrulla de lado a lado. La salida se puede usar desde el inicio. F10 muestra la caja corporal, las zonas vulnerables y la vida sobre cada criatura en dientes enteros, redondeados hacia arriba. El muñeco muestra `INF`.

En la sala de prácticas, pulsar la tecla de mordisco del [contrato de controles](REMAKE_DIRECTION.md#controles-y-consola). Con F10, comprobar que la mitad delantera roja activa un solo impacto al solapar lo suficiente una zona rosa. Repetir de pie y en el aire y comprobar que el mordisco conserva el movimiento de Nyam. Comprobar que, al acertar, el muñeco parpadea, hace una pausa breve y retoma la patrulla.

En un paso bajo, usar F10 para comprobar que la caja física, la zona vulnerable y el mordisco siguen la postura. Soltar agacharse e intentar saltar bajo el techo. Nyam se incorpora al salir. Pulsar agacharse durante un salto y comprobar que la postura se activa al aterrizar si sigue pulsado. Desde sigilo, probar una carga breve y otra completa soltando salto, en ambos sentidos. Durante la carga, moverse hacia atrás y comprobar que la embestida conserva la orientación inicial. Comprobar el tembleque y la marcha más lenta durante la carga. Cancelar con arriba y con una pulsación nueva de abajo antes de soltar salto. Combinar la embestida con el mordisco en el aire.

## Combate, burbujas y derrota

- Comprobar la animación de disparo y la conversión de Beam en burbuja vacía. Con F10, comprobar que el área vulnerable de Nyam se atenúa durante la invulnerabilidad y vuelve a activarse después.
- En Intro, mantener salto para rebotar varias veces sobre una misma burbuja. Soltarlo en el aire y caer encima para reventarla. Probar también el estallido al saltar desde abajo y comprobar que las criaturas libres atraviesan las burbujas sin reventarlas. Empujar una burbuja de frente por el suelo libre, comprobar el estallido al empujarla contra una pared y probar a girarse mientras sigue en contacto lateral. Comprobar que varias burbujas solapadas estallan en cadena y que una pared interrumpe la propagación.
- Probar Turner en Shelves. Dejar que patrulle sin intervenir, acercarse dentro de su campo visual a la misma altura y comparar su reacción con Walker. Acorrálarlo contra una pared y junto a un borde y probar el tembleque, el mordisco durante el salto y la salida al otro lado. Esquivar el salto, interrumpir el aviso con Beam y comprobar que derrotarlo abre las salidas.
- Probar BigWalker en Terraces. Observar su patrulla, confirmar que Beam no provoca la estampida y morderlo por delante y por detrás para comprobar el aviso y el rumbo. Usar F10 para ver la caja frontal y comprobar el fin del ataque al llegar a una pared, al interrumpirlo con otro mordisco y al derrotarlo. Dejar que se recupere de `stunall` para comprobar que vuelve a patrullar.
- Con el primer disparo, comprobar el saltito y las miradas de Walker y la retirada de hasta dos tiles de Turner antes de mirar hacia el tirador. Repetir Beam y comprobar que las molestias conservan la vida. Usar `stunall` y comprobar que las criaturas se recuperan solas, o antes si reciben un mordisco. Comprobar el estallido de las burbujas al contacto vertical, el daño del estallido de Walker y la apertura de las puertas al derrotar a las criaturas. Comprobar que Walker cae con un mordisco de Nyam y Turner con dos. Si el primer mordisco alcanza a Turner en pleno salto de ataque, comprobar que parpadea, se cierra la caja roja y retoma su conducta tras el sobresalto.
- Recoger drops tras un combate y revisar los dientes con `spawn list` y `spawn <id>`. Comprobar que un diente que Nyam no pueda recoger sigue desplazándose sin bloquearlo.
- Agotar la salud y comprobar la animación de derrota, la pausa y el retorno al menú.

## Evidencia y pendientes

Pasaron el build completo y la generación JavaScript de TeaVM. El usuario jugó tras retirar el runtime de la campaña legacy y no observó regresiones. Falta repetir la validación en navegador y móvil.

Queda validar en juego la entrada y salida de los portales cuadrados con una seed y pieza identificadas.
