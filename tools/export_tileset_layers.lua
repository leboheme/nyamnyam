local sprite=assert(app.open(app.params.source))
assert(sprite.width%32==0 and sprite.height%32==0 and #sprite.frames==1,
 'Tilesets require a canvas aligned to 32px and one frame')
-- Aseprite composes visible layers/groups in document order, with their blending
-- and opacity. Hidden guides and references are excluded; the canvas is retained.
local image=Image(sprite.width,sprite.height,ColorMode.RGB)
image:drawSprite(sprite,1)
local output=Sprite(sprite.width,sprite.height,ColorMode.RGB)
output:newCel(output.layers[1],1,image)
output:saveAs(app.params.output)
