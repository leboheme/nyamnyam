local source=assert(app.open(app.params.source))
assert(source.width%32==0 and source.height%32==0 and #source.frames==1 and #source.tags==0,
 'Creature thumbnails require a 32px-aligned canvas, one frame and no tags')
local image=Image(source.width,source.height,ColorMode.RGB)
image:drawSprite(source,1)
local output=Sprite(source.width,source.height,ColorMode.RGB)
output:newCel(output.layers[1],1,image)
output:saveAs(app.params.output)
