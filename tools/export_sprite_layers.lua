local sprite=assert(app.open(app.params.source))
assert(#sprite.frames==1 and #sprite.tags==0,
 'Static sprites require one frame and no animation tags')
local names={}
local seen={}
for _,layer in ipairs(sprite.layers) do
 assert(not layer.isGroup and layer.name:match('^[a-z][a-z0-9_]*$')
  and not seen[layer.name], 'Expected unique snake_case sprite layers')
 seen[layer.name]=true
 assert(layer.opacity==255 and layer.blendMode==BlendMode.NORMAL,
  'Sprite layers require full opacity and Normal blending')
 names[#names+1]=layer.name
end
assert(#names>0,'Expected at least one sprite layer')
local sheet=Image(sprite.width*#names,sprite.height,ColorMode.RGB)
for i,layer in ipairs(sprite.layers) do
 local cel=assert(layer:cel(1),'Missing sprite cel: '..layer.name)
 assert(cel.opacity==255,'Sprite cels require full opacity')
 assert(cel.position.x>=0 and cel.position.y>=0
  and cel.position.x+cel.image.width<=sprite.width
  and cel.position.y+cel.image.height<=sprite.height,'Sprite exceeds its canvas')
 sheet:drawImage(cel.image,Point((i-1)*sprite.width+cel.position.x,cel.position.y))
end
local output=Sprite(sheet.width,sheet.height,ColorMode.RGB)
output:newCel(output.layers[1],1,sheet)
output:saveAs(app.params.output)
local metadata=assert(io.open(app.params.metadata,'w'))
metadata:write(json.encode{width=sprite.width,height=sprite.height,layers=names})
metadata:close()
