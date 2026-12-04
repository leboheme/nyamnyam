# Nyam Nyam — Validación del revamp

El diseño jugable vive en [GAME_DESIGN.md](GAME_DESIGN.md) y el contrato técnico en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Alcance del revamp

La validación cubre [movilidad](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional), [combate](GAME_DESIGN.md#p7a--ciclo-básico-de-combate) y [recorridos con seed](REMAKE_DIRECTION.md#generación-de-rooms-con-seed). Para preparar una sala, seguir el [contrato de compilación](REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación).

## Objetivo actual — movilidad y terreno

Usar los [controles del revamp](REMAKE_DIRECTION.md#controles-y-consola).

- Intentar coronar la plataforma a cinco tiles desde ambos lados con una segunda pulsación de K. Activar F10 para localizar los cantos de SOLID y comprobar que el lateral de PLATFORM no concede el salto.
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
- Limpiar un área y salir dejando la otra pendiente; regresar y comprobar combate resuelto, reconstrucción del pendiente y conservación de drops. No debe repetirse la recompensa de un enemigo reiniciado ni reaparecer comida recogida.
- Cuando la selección incluya una zona sin portal, comprobar el rodeo exterior. Cuando incluya una zona sin puertas, visitarla por su portal sin bloquear las salidas del área principal. No todas las seeds contienen todos los casos.
- Usar `killall` para revisar conexiones rápidamente. Comprueba que se resuelve el combate del área activa y aparecen las recompensas que salgan del sorteo. Después probar también combate normal y una sesión HTML/móvil representativa.

## Combate, burbujas y derrota

- Comprobar la animación de disparo y la conversión de Beam en burbuja vacía.
- Probar paso lateral, impacto vertical y rebote sobre burbujas. Comprobar que varias burbujas solapadas estallan en cadena y que una pared interrumpe la propagación.
- Parar a Walker con Beam o una burbuja y derrotarlo con el siguiente impacto válido. Revisar la animación previa a su estallido, el daño y la apertura de las puertas del área.
- Recoger drops tras un combate y revisar los dientes con `spawn list` y `spawn <id>`. Comprobar que un diente que Nyam no pueda recoger sigue desplazándose sin bloquearlo.
- Agotar la salud y comprobar la animación de derrota, la pausa y el retorno al menú.

## Evidencia y pendientes

Pasaron el build completo y la generación JavaScript de TeaVM. El usuario jugó tras retirar el runtime de la campaña legacy y no observó regresiones. Falta repetir la validación en navegador y móvil.

Sigue pendiente reproducir la dificultad para entrar por debajo en un portal interior. Probar ambos sentidos con una seed y pieza identificadas.
