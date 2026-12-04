# Nyam Nyam — Arquitectura del revamp

El revamp organiza el juego en actores compuestos. Un actor representa algo que existe en la escena, como Nyam o una burbuja. Sus componentes reúnen el estado y la lógica de sus capacidades. El mundo del área gestiona el ciclo de vida de sus actores y la simulación compartida.

Las reglas jugables viven en [GAME_DESIGN.md](GAME_DESIGN.md). La autoría, el contenido y la integración de las mecánicas se describen en [REMAKE_DIRECTION.md](REMAKE_DIRECTION.md).

## Actores y componentes

- Un actor tiene identidad, transformada y ciclo de vida propios. Puede participar en la escena aunque sea invisible.
- Un componente puede guardar estado, tomar decisiones y reaccionar a contactos o impactos. El callback recibe al actor dueño. Las capacidades reutilizables se comparten por composición cuando aparece un segundo uso.
- Cuando un componente necesita consultar la sala durante la simulación, usa el contexto de ejecución activo. El área abre ese contexto y lo restaura al salir, incluso si hay una excepción. La sala consultada corresponde al área que se está simulando en ese momento.
- Cada clase declara su responsabilidad en un Javadoc breve junto a su definición. La guía recoge las fronteras entre piezas y los criterios para diseñarlas.

## Cuándo crear un sistema

Empieza por montar el actor con sus componentes y registrarlo en el mundo. Si la decisión pertenece al actor, el componente puede tomarla incluso cuando necesita consultar a otros actores. Una burbuja puede detectar solapes, decidir cuándo estalla y avisar a sus vecinas. Cada vecina procesa el impacto según su propio estado.

Un sistema tiene sentido cuando varios actores necesitan una resolución común y un orden compartido. La física es el ejemplo central. Integra el movimiento, decide qué superficie se cruzó primero y comunica el resultado del contacto. El componente del actor interpreta ese resultado según su comportamiento.

Nyam y las burbujas ilustran esa frontera. La física resuelve el contacto y el rebote. Nyam gestiona su capacidad de salto y la burbuja gestiona el estallido. Incorporar otro actor con esas capacidades consiste en componer su comportamiento. El área sigue coordinando las mismas fases de simulación.

## Decisión y percepción

Los enemigos toman sus decisiones en sus controladores y las expresan como intenciones que ejecuta la simulación común. Una máquina de estados permite organizar comportamientos con fases y transiciones. Por ejemplo, Walker alterna entre avanzar, observar y huir. Cada enemigo define sus propias decisiones y puede reutilizar la máquina de estados si su comportamiento la necesita.

Las [consultas de visión](REMAKE_DIRECTION.md#visión-de-actores) son una API que cualquier controlador o motor de actor puede usar para observar su área. La consulta devuelve una observación puntual. El actor elige cuándo consultar, qué resultados le importan, qué recuerda y cómo reacciona. Walker puede usarla para decidir si huye. Otro actor puede usar la misma consulta para seguir a un aliado.

Una consulta compartida sirve cuando varios comportamientos necesitan la misma información. Un componente conserva el estado y toma las decisiones de su actor. Un sistema coordina los casos que requieren una resolución común entre actores.

## Simulación y límites

El área coordina las fases de actualización. Los componentes deciden qué hacer, se aplican las intenciones, la física resuelve el movimiento y el combate procesa los impactos. La retirada de actores se difiere hasta el final de la simulación. Cuando Nyam cambia de área por un portal, el traslado se completa después de simular ambas.

El estado de partida y el estado de cada área se mantienen separados de las definiciones de contenido. Las reglas de juego independientes de plataforma viven en `core`. La pantalla coordina entrada, interfaz y transiciones. Los recursos de presentación se cargan y descargan con la pantalla que los utiliza.
