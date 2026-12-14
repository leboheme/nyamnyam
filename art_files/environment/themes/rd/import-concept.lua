-- Run from the repository root with Aseprite --batch --script this-file.
-- Source art is cropped and reduced in Aseprite; no runtime assets are changed.
local root = 'art_files/environment/themes/rd/'
local source = app.open(root .. 'reference/tiles-concept.png')
local sheet = Image(source.width, source.height, ColorMode.RGB)
sheet:drawSprite(source, 1)
local function crop(x, y, w, h, tw, th)
  local image = Image(w, h, ColorMode.RGB)
  image:drawImage(sheet, Point(-x, -y))
  image:resize(tw, th)
  return image
end
local function empty() return Image(16, 16, ColorMode.RGB) end
local sprite = Sprite(16, 16, ColorMode.RGB)
sprite:deleteLayer(sprite.layers[1])
local layers = {}
for _,name in ipairs({'base','border','collision'}) do
  layers[name] = sprite:newGroup(); layers[name].name = name
end
local records = {}
local function add(id, layer, image)
  local piece = sprite:newLayer(); piece.name = id; piece.parent = layers[layer]
  sprite:newCel(piece, 1, image)
  piece.isVisible = id == 'base_plain' or id == 'border_0' or id == 'collision_0'
  records[#records + 1] = {id = id, layer = layer, image = image}
  return image
end
local pc = app.pixelColor
-- Exclude the concept's raised outer frames from the substrate crops.
local bases = {}
for i, x in ipairs({219, 381, 544, 705}) do
  local image = crop(x, 35, 83, 85, 16, 16)
  if i == 1 then
    -- Keep the common fill quiet enough that repetition does not read as cells.
    for y = 0, 15 do for xx = 0, 15 do
      local c = image:getPixel(xx,y)
      image:drawPixel(xx,y,pc.rgba(
        math.floor(104+(pc.rgbaR(c)-104)*0.4),
        math.floor(91+(pc.rgbaG(c)-91)*0.4),
        math.floor(119+(pc.rgbaB(c)-119)*0.4),255))
    end end
  end
  -- All four variants share a quiet perimeter, with a two-pixel blend inward.
  -- Only the interior keeps the source's wear, hatch, bolts and vent.
  for y = 0, 15 do for xx = 0, 15 do
    local distance = math.min(xx, y, 15-xx, 15-y)
    if distance < 2 then
      local c = image:getPixel(xx, y)
      local t = distance == 0 and 0 or 0.65
      image:drawPixel(xx, y, pc.rgba(
        math.floor(104 + (pc.rgbaR(c)-104)*t),
        math.floor(91 + (pc.rgbaG(c)-91)*t),
        math.floor(119 + (pc.rgbaB(c)-119)*t), 255))
    end
  end end
  bases[i] = add(({'base_plain', 'base_bolts', 'base_hatch', 'base_vent'})[i], 'base', image)
end
-- Sample the approved fine contour, removing the review-sheet checkerboard.
local contour = crop(365, 178, 72, 6, 16, 1)
local function border(mask)
  local image = empty()
  for p = 0, 15 do
    local c = contour:getPixel(p, 0)
    if (mask & 1) ~= 0 then image:drawPixel(p, 0, c) end
    if (mask & 2) ~= 0 then image:drawPixel(15, p, c) end
    if (mask & 4) ~= 0 then image:drawPixel(p, 15, c) end
    if (mask & 8) ~= 0 then image:drawPixel(0, p, c) end
  end
  return image
end
local borders = {}
for mask = 0, 15 do borders[mask] = add('border_' .. mask, 'border', border(mask)) end
-- Concave corner graphics are source crops, with only their corner retained.
for i, r in ipairs({{854,285,88,84}, {1006,285,88,84}, {1159,285,88,84}, {1308,285,88,84}}) do
  local image = crop(r[1], r[2], r[3], r[4], 16, 16)
  for y = 0, 15 do for x = 0, 15 do
    local corner = (i == 1 and x < 9 and y < 9)
      or (i == 2 and x > 6 and y < 9)
      or (i == 3 and x > 6 and y > 6)
      or (i == 4 and x < 9 and y > 6)
    local c = image:getPixel(x, y)
    if not corner or math.max(pc.rgbaR(c), pc.rgbaG(c), pc.rgbaB(c)) < 87 then
      image:drawPixel(x, y, 0)
    end
  end end
  add(({'border_inner_nw','border_inner_ne','border_inner_se','border_inner_sw'})[i], 'border', image)
end
-- Crop just the physical metal strips, without baked checkerboard or base.
local top = crop(232, 553, 74, 19, 16, 3)
local left = crop(728, 553, 17, 74, 3, 16)
local right = crop(296, 663, 17, 80, 3, 16)
local collisions = {}
for mask = 0, 7 do
  local image = empty()
  if (mask & 2) ~= 0 then image:drawImage(left, Point(0,0)) end
  if (mask & 4) ~= 0 then image:drawImage(right, Point(13,0)) end
  if (mask & 1) ~= 0 then image:drawImage(top, Point(0,0)) end
  collisions[mask] = add('collision_' .. mask, 'collision', image)
end
-- Independent cap ends: preserve the generated shaped terminal art.
for i, r in ipairs({{341,552,85,24},{455,552,83,24},{582,552,64,24}}) do
  local strip = crop(r[1],r[2],r[3],r[4],16,4)
  local image = empty(); image:drawImage(strip, Point(0,0))
  add(({'collision_top_end_left','collision_top_end_right','collision_top_isolated'})[i], 'collision', image)
end
sprite:saveAs(root .. 'rd.aseprite')
-- Export a labelled-by-position source sheet: rows base / border / corners / collision.
local overview = Sprite(256, 96, ColorMode.RGB)
local overviewImage = Image(256, 96, ColorMode.RGB)
for i, record in ipairs(records) do
  local x, y
  if i <= 4 then x=(i-1)*16; y=0
  elseif i <= 20 then x=(i-5)*16; y=24
  elseif i <= 24 then x=(i-21)*16; y=48
  else x=(i-25)*16; y=72 end
  overviewImage:drawImage(record.image, Point(x,y))
end
overview:newCel(overview.layers[1],1,overviewImage)
overview:saveAs(root .. 'pieces-16.png')
app.activeSprite=overview
app.command.SpriteSize{ui=false,width=1024,height=384,method='nearest'}
overview:saveAs(root .. 'pieces-4x.png')
-- Three-layer assembled review, separate from the source tileset.
local preview = Sprite(256,160,ColorMode.RGB)
local bg=Image(256,160,ColorMode.RGB)
bg:clear(pc.rgba(31,43,54,255))
preview.layers[1].name='review background'; preview:newCel(preview.layers[1],1,bg)
local previewLayers={}
for _,name in ipairs({'base','border','collision'}) do
  local layer=preview:newLayer();layer.name=name;previewLayers[name]=layer
end
local canvases={base=Image(256,160,ColorMode.RGB),border=Image(256,160,ColorMode.RGB),collision=Image(256,160,ColorMode.RGB)}
local cells={}
local function block(x,y,w,h,topFace,leftFace,rightFace)
  for yy=y,y+h-1 do for xx=x,x+w-1 do
    cells[yy*16+xx]={x=xx,y=yy,top=topFace and yy==y,left=leftFace and xx==x,right=rightFace and xx==x+w-1}
  end end
end
-- Platform, wall, L corner, decorative mass: identical base, different faces.
block(1,1,7,2,true,false,false)
block(10,1,1,5,false,true,true)
block(1,5,6,1,true,true,false)
block(1,6,2,2,false,true,false)
block(10,7,5,2,false,false,false)
local function has(x,y) return cells[y*16+x]~=nil and x>=0 and x<16 and y>=0 and y<10 end
local seed=72391
local function choose()
  seed=(seed*48271)%2147483647
  local p=seed%100
  return p<80 and 1 or p<89 and 2 or p<95 and 3 or 4
end
for y=0,9 do for x=0,15 do
  local cell=cells[y*16+x]
  if cell then
    local point=Point(x*16,y*16)
    canvases.base:drawImage(bases[choose()],point)
    local mask=(not has(x,y-1) and 1 or 0)+(not has(x+1,y) and 2 or 0)+(not has(x,y+1) and 4 or 0)+(not has(x-1,y) and 8 or 0)
    canvases.border:drawImage(borders[mask],point)
    local physical=(cell.top and 1 or 0)+(cell.left and 2 or 0)+(cell.right and 4 or 0)
    canvases.collision:drawImage(collisions[physical],point)
  end
end end
for _,name in ipairs({'base','border','collision'}) do preview:newCel(previewLayers[name],1,canvases[name]) end
preview:saveAs(root..'assembly.aseprite')
preview:saveAs(root..'assembly-16.png')
app.activeSprite=preview
app.command.SpriteSize{ui=false,width=1024,height=640,method='nearest'}
preview:saveAs(root..'assembly-4x.png')
print('Created '..#records..' 16x16 piece layers in rd.aseprite and a layered assembly preview.')
