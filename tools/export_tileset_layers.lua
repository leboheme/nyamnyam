local sprite=assert(app.open(app.params.source))
assert(sprite.width%32==0 and sprite.height%32==0 and #sprite.frames==1 and #sprite.tags==0,
 'Tilesets require a canvas aligned to 32px, one frame and layers without tags')
local image=Image(sprite.width,sprite.height,ColorMode.RGB)
local found={}
for _,layer in ipairs(sprite.layers) do
 assert((layer.name=='tiles' or layer.name=='props') and not found[layer.name] and not layer.isGroup,
  'Expected unique tiles and props layers')
 found[layer.name]=true
 assert(layer.opacity==255 and layer.blendMode==BlendMode.NORMAL,'Expected Normal blending and full opacity')
 local cel=assert(layer:cel(1),'Missing layer cel')
 assert(cel.opacity==255 and cel.position.x>=0 and cel.position.y>=0
  and cel.position.x+cel.image.width<=sprite.width and cel.position.y+cel.image.height<=sprite.height,
  'Layer exceeds canvas')
 -- Include hidden art layers too, without depending on editor visibility.
 image:drawImage(cel.image,cel.position)
end
assert(found.tiles and found.props,'Expected tiles and props layers')
local output=Sprite(sprite.width,sprite.height,ColorMode.RGB)
output:newCel(output.layers[1],1,image)
output:saveAs(app.params.output)
