# Nyam Nyam — Ideas

Fuente de verdad de posibilidades futuras **sin compromiso de implementación**. No amplían el alcance de [PROTOTYPE.md](PROTOTYPE.md). Para adoptarlas, trasladar la decisión a [GAME_DESIGN.md](GAME_DESIGN.md) y retirar aquí la formulación exploratoria.

## Personajes y combate

- Cuando exista percepción por sonido, los desplazamientos en [postura de sigilo](GAME_DESIGN.md#movimiento-y-terreno--prueba-provisional) serán silenciosos para las criaturas.

- Personaje que muerde, engulle enemigos aturdidos y los escupe; también podría existir como mutación específica. Escupitajos potentes o perforantes quedan asociados a esa exploración.
- Saliva en el suelo como arma o cebo. Ver el [ataque básico vigente](GAME_DESIGN.md#p7b--ataque-libre-y-comida-común).
- Reacciones específicas al recuperar el alma: enemigos más furiosos y resistentes, débiles, asustados que huyen del jugador o sin cambios de comportamiento. Son alternativas futuras, no estados nuevos obligatorios.

- Comportamientos desalmados por especie: nerviosos, agresivos o protectores; almas que llaman a congéneres y criaturas que ayudan a recuperar otras almas.
- Depredadores que consumen almas ajenas y entran en éxtasis violento.
- Latigazo o cuerpos derrotados con efectos sobre otras entidades; variantes de remate mediante acción explícita.

## IA y terreno

- Posible optimización para las comprobaciones de salto vertical. Usar el centro horizontal del cuerpo y redondear su ancho hacia arriba en tiles. Con un ancho redondeado impar, considerar lanzar la consulta al pasar por el centro de una tile. Con uno par, al pasar por la junta entre dos tiles. El anclaje solo indicaría cuándo consultar. La validación seguiría usando la posición y el tamaño reales del cuerpo.

## Área y eventos

- Para una fase más avanzada del prototipo: ocultar las rooms no descubiertas en ambas vistas del minimapa y añadir un comando de debug para revelar el mapa completo. Las reglas concretas de descubrimiento y el nombre del comando quedan por definir. Por ahora se mantiene todo el recorrido visible para agilizar el montaje del prototipo; ver la [regla vigente](GAME_DESIGN.md#p6a--estructura-y-ritmo).
- Personajes que ofrecen guiar al protagonista y posibles impostores para eventos o rutas alternativas; no presuponen un tour turístico operativo.
- Repartidor vengativo: cobra si gana; si pierde, puede inducir una ruta trampa con guía impostor.
- Comida clandestina que conduce a un área de mafia de órganos.
- Conectores verticales tematizados como tubos neumáticos gastronómicos, montacargas, trampillas o cintas transportadoras. La navegación base por huecos no depende de ellos.
- Zonas de mantenimiento o backstage, antiguas salas de acceso restringido y rutas ocultas. Una secreta también puede reutilizar la ambientación normal del área.
- Áreas opcionales de tejados, calles o cloacas y salas visualmente abiertas dentro del parque; no exigen tres conjuntos de arte para la primera área.

## Transformaciones gastronómicas

- Reunir variedades diferentes de una familia podría producir una transformación. Ajustar primero al tamaño del catálogo y la duración real de las runs.
- «Italianini», por variedades de pizza.
- «Franchute», que desprende hedor dañino a enemigos próximos.

## Otras semillas anteriores

No son alternativas vigentes a las reglas del diseño maestro:

- Procesar comida para producir un recurso económico; ejemplo improvisado: caquitas con valor.
- Indigestión, pedo y explosión como posible expresión de una habilidad. Ver las [bebidas acordadas](GAME_DESIGN.md#p9a--comida-bebidas-y-economía).
- Dark como encuentro o sala especial, en lugar de trasladar automáticamente la presión temporal legacy.
