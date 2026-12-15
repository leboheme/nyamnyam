local sprite=assert(app.open(app.params.source))
assert(sprite.width==128 and sprite.height==128 and #sprite.frames==1 and #sprite.tags==0,
 'Doors require a 128x128 canvas, one frame and layers without tags')
local names={'side_open','side_closed','front_open','front_closed'}
local layers={}
for _,layer in ipairs(sprite.layers) do
 assert(not layer.isGroup and not layers[layer.name], 'Invalid door layer')
 layers[layer.name]=layer
end
assert(#sprite.layers==4,'Expected four door layers')
local sheet=Image(512,128,ColorMode.RGB)
for i,name in ipairs(names) do
 local layer=assert(layers[name],'Missing door layer: '..name)
 local cel=assert(layer:cel(1))
 assert(layer.opacity==255 and cel.opacity==255 and layer.blendMode==BlendMode.NORMAL,
  'Door layers require full opacity and Normal blending')
 local width=i<=2 and 48 or 128
 assert(cel.position.x>=0 and cel.position.y>=0 and cel.position.x+cel.image.width<=width
  and cel.position.y+cel.image.height<=128,'Door exceeds its dimensions')
 sheet:drawImage(cel.image,Point((i-1)*128+cel.position.x,cel.position.y))
end
local output=Sprite(512,128,ColorMode.RGB)
output:newCel(output.layers[1],1,sheet)
output:saveAs(app.params.output)
