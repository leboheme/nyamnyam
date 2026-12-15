-- Aseprite owns decoding and rasterization; Python owns orchestration and atlas output.
local source = assert(app.params.source, 'Missing source')
local output = assert(app.params.output, 'Missing output')
local sprite = assert(app.open(source), 'Cannot open theme source')
assert(sprite.width == 32 and sprite.height == 32, 'Theme canvas must be 32x32')
assert(#sprite.frames == 1, 'Theme must contain exactly one frame')
assert(#sprite.tags == 0, 'Theme pieces must use layers, not tags')
local families = {base=true, border=true, collision=true}
local pieces, ids, found = {}, {}, {}
for _,group in ipairs(sprite.layers) do
  assert(group.isGroup and families[group.name], 'Expected base, border or collision group')
  assert(not found[group.name], 'Repeated theme group: '..group.name)
  found[group.name] = true
  for _,layer in ipairs(group.layers) do
    assert(not layer.isGroup, 'Nested groups are not supported')
    assert(layer.name:match('^[a-z][a-z0-9_]*$'), 'Invalid piece ID: '..layer.name)
    assert(not ids[layer.name], 'Repeated piece ID: '..layer.name)
    assert(not layer.isReference, 'Reference layers cannot be exported')
    assert(layer.opacity == 255, 'Piece opacity must be 255')
    assert(layer.blendMode == BlendMode.NORMAL, 'Piece layers must use Normal blending')
    ids[layer.name] = true
    local cel = layer:cel(1)
    assert(cel, 'Missing piece cel: '..layer.name)
    assert(cel.opacity == 255, 'Piece cel opacity must be 255')
    assert(cel.position.x >= 0 and cel.position.y >= 0
      and cel.position.x + cel.image.width <= 32
      and cel.position.y + cel.image.height <= 32, 'Piece exceeds canvas: '..layer.name)
    local image = Image(32,32,ColorMode.RGB)
    image:drawImage(cel.image,cel.position)
    pieces[#pieces+1] = {id=layer.name, family=group.name, image=image}
  end
end
for name in pairs(families) do assert(found[name], 'Missing group: '..name) end
assert(#pieces>0, 'No theme pieces')
-- Sort independently of artists rearranging the layer stack.
table.sort(pieces,function(a,b)
  if a.family == b.family then return a.id < b.id end
  return a.family < b.family
end)
local columns = math.min(16,#pieces)
local result = Sprite(columns*32,math.ceil(#pieces/columns)*32,ColorMode.RGB)
local sheet = Image(result.width,result.height,ColorMode.RGB)
local metadata = assert(io.open(output..'/pieces.tsv','w'))
for i,piece in ipairs(pieces) do
  local x,y=((i-1)%columns)*32,math.floor((i-1)/columns)*32
  sheet:drawImage(piece.image,Point(x,y))
  metadata:write(piece.id,'\t',piece.family,'\t',x,'\t',y,'\n')
end
metadata:close()
result:newCel(result.layers[1],1,sheet)
result:saveAs(output..'/tiles.png')
print('Rasterized '..#pieces..' theme layers (including hidden pieces)')
