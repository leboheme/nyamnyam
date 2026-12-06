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

Cada run de `world_01` empieza en `intro`, una sala despejada con un muñeco que patrulla de lado a lado. La salida se puede usar desde el inicio. F10 muestra la caja corporal, las zonas vulnerables y la resistencia sobre cada criatura en dientes enteros, redondeados hacia arriba. El muñeco muestra `INF`.

En Intro, usar el [contrato de controles](REMAKE_DIRECTION.md#controles-y-consola) para comprobar que se puede correr hacia un lado y disparar al contrario, también en el aire. Probar el disparo táctil en la dirección de la mirada y que la interacción de teclado no dispara ni salta.

En un paso bajo, usar F10 para comprobar que la caja física y la zona vulnerable siguen la postura. Soltar agacharse e intentar saltar bajo el techo. Nyam se incorpora al salir. Pulsar agacharse durante un salto y comprobar que la postura se activa al aterrizar si sigue pulsado.

## Campo de locomoción

- Activar F11 y caminar por un suelo continuo. Comprobar que el cero sigue a Nyam y las flechas de ambos lados apuntan hacia él. Asomarse al borde sin caer y comprobar que el cero sigue en el último apoyo. Saltar y comprobar que el destino se conserva hasta aterrizar.
- Cambiar de altura o cruzar un hueco. Comprobar que los tramos desconectados muestran un guion y que los espacios donde no cabe el dummy carecen de etiquetas. F10 y F11 se pueden alternar por separado.

## Combate, burbujas y derrota

- Comprobar la animación de disparo y la conversión de Beam en burbuja vacía. Con F10, comprobar que el área vulnerable de Nyam se atenúa durante la invulnerabilidad y vuelve a activarse después.
- En Intro, mantener salto para rebotar varias veces sobre una misma burbuja. Soltarlo en el aire y caer encima para reventarla. Probar también el estallido al saltar desde abajo y comprobar que las criaturas libres atraviesan las burbujas sin reventarlas. Empujar una burbuja de frente por el suelo libre, comprobar el estallido al empujarla contra una pared y probar a girarse mientras sigue en contacto lateral. Comprobar que varias burbujas solapadas estallan en cadena y que una pared interrumpe la propagación.
- Probar Turner en Shelves. Dejar que patrulle sin intervenir, acercarse dentro de su campo visual a la misma altura y comparar su reacción con Walker. Acorrálarlo contra una pared y junto a un borde y probar el tembleque, el mordisco durante el salto y la salida al otro lado. Esquivar el salto, interrumpir el aviso con Beam y comprobar que derrotarlo abre las salidas.
- Si una embestida o un mordisco alcanza a otra criatura, comprobar que se sobresalta y luego retoma su comportamiento. Si el estallido de Walker alcanza a otro enemigo, comprobar que lo derrota.
- Probar BigWalker en Terraces. Observar su patrulla, confirmar que Beam no provoca la estampida y usar `stunall` para comprobar que vuelve a patrullar al recuperarse.
- En F10, leer la resistencia restante sobre la criatura. Disparar repetidamente al muñeco y a las criaturas para comprobar que la resistencia baja según el Desgaste de Nyam y que el impacto que la agota los encierra. En Intro, dejar caducar dos capturas seguidas y comprobar que el muñeco sale con 6 de resistencia cada vez. Reventar la burbuja para comprobar que el muñeco sale con 12. Probar `stats wear 4` y comprobar que el muñeco sin capturas previas pasa de cuatro impactos a tres. En una sala de combate, rematar una captura directamente o en cadena y comprobar que las puertas se abren al resolver el último enemigo. Usar `stunall` para comprobar el aturdimiento por separado. Con una criatura libre y otra capturada, usar `killall` y comprobar que la libre cae, que las burbujas revientan y que las puertas se abren al resolverse el último enemigo.
- En Intro, dejar caducar la captura del muñeco y comprobar que el tinte, la marcha más rápida y la caja roja de contacto se mantienen durante el enfado. Tocar el muñeco antes y después de que se calme. Probar también a recapturarlo antes de que termine el efecto.
- Rematar cerca de una pared o encima de una plataforma. Comprobar el giro, la pose al aterrizar y el desvanecimiento. Pasar por el cuerpo y comprobar que las puertas se abren al derrotar al último enemigo durante el vuelo.
- Recoger drops tras un combate y revisar los dientes con `spawn list` y `spawn <id>`. Comprobar que un diente que Nyam no pueda recoger sigue desplazándose sin bloquearlo.
- Agotar la salud y comprobar la animación de derrota, la pausa y el retorno al menú.

## Evidencia y pendientes

Pasaron el build completo y la generación JavaScript de TeaVM. El usuario jugó tras retirar el runtime de la campaña legacy y no observó regresiones. Falta repetir la validación en navegador y móvil.

Queda validar en juego la entrada y salida de los portales cuadrados con una seed y pieza identificadas.
