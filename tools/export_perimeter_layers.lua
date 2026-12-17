local source=assert(app.open(app.params.source))
assert(#source.frames==1 and #source.tags==0,'Perimeter requires one frame and no tags')
local entries={}
local ids={}
local kinds={horizontal=true,vertical=true,corner=true,lights=true,glow=true}
local seen={}
local function normal(layer,path)
 assert((layer.opacity==nil or layer.opacity==255) and (layer.isGroup or layer.blendMode==BlendMode.NORMAL),
  'Expected Normal blending and full opacity: '..path)
end
for _,kind in ipairs(source.layers) do
 assert(kind.isGroup and kinds[kind.name] and not seen[kind.name],
  'Expected unique horizontal, vertical, corner, lights or glow group: '..kind.name)
 seen[kind.name]=true
 normal(kind,kind.name)
 local sizes={}
 for _,size in ipairs(kind.layers) do
  local path=kind.name..'/'..size.name
  local columns,rows=size.name:match('^(%d+)x(%d+)$')
  columns=tonumber(columns) rows=tonumber(rows)
  assert(size.isGroup and columns and rows and columns>0 and rows>0 and not sizes[size.name],
   'Expected unique MxN size group: '..path)
  sizes[size.name]=true
  normal(size,path)
  local width,height=columns*32,rows*32
  assert(width<=source.width and height<=source.height,'Crop exceeds canvas: '..path)
  for _,layer in ipairs(size.layers) do
   local label=path..'/'..layer.name
   assert(not layer.isGroup and layer.name:match('^[a-z][a-z0-9_]*$') and not ids[layer.name],
    'Expected uniquely named piece layer: '..label)
   ids[layer.name]=true
   normal(layer,label)
   local cel=assert(layer:cel(1),'Missing cel: '..label)
   assert(cel.opacity==255,'Expected full cel opacity: '..label)
   local occupied=false
   for pixel in cel.image:pixels() do
    if app.pixelColor.rgbaA(pixel())>0 then
     occupied=true
     local x,y=cel.position.x+pixel.x,cel.position.y+pixel.y
     assert(x>=0 and y>=0 and x<width and y<height,'Visible pixel outside top-left crop: '..label)
    end
   end
   assert(occupied,'Empty piece: '..label)
   local image=Image(width,height,ColorMode.RGB)
   image:drawImage(cel.image,cel.position)
   local output=Sprite(width,height,ColorMode.RGB)
   output:newCel(output.layers[1],1,image)
   output:saveAs(app.params.output..'/'..layer.name..'.png')
   output:saveAs(app.params.output..'/'..layer.name..'.aseprite')
   output:close()
   entries[#entries+1]={id=layer.name,kind=kind.name,width=width,height=height}
  end
 end
end
for name,_ in pairs(kinds) do assert(seen[name],'Missing perimeter group: '..name) end
local file=assert(io.open(app.params.output..'/pieces.json','w'))
file:write(json.encode(entries)) file:close()
