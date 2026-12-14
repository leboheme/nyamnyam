local folder='art_files/environment/tilesets/green_hill/refinement/'
local source=assert(app.open(folder..'patterns-source.png'))
local rawPatterns=Image(source.width,source.height,ColorMode.RGB);rawPatterns:drawSprite(source,1)
local image=Image(128,128,ColorMode.RGB)
local regions={
 {0,.0,.50,.385,0,0,64,48},{.50,0,1,.385,64,0,64,48},
 {0,.385,.50,.53,0,48,64,16},{.50,.385,.75,.53,64,48,32,16},
 {.75,.385,.875,.53,96,48,16,16},{.875,.385,1,.53,112,48,16,16},
 {0,.53,.50,1,0,64,64,64},{.50,.53,.75,1,64,64,32,64},
 {.75,.53,1,1,96,64,32,64}
}
for _,entry in ipairs(regions) do
 local l,t,r,b,x,y,w,h=table.unpack(entry)
 l,t,r,b=math.floor(l*source.width),math.floor(t*source.height),math.floor(r*source.width),math.floor(b*source.height)
 local part=Image(r-l,b-t,ColorMode.RGB);part:drawImage(rawPatterns,Point(-l,-t))
 local minx,miny,maxx,maxy=part.width,part.height,-1,-1
 for yy=0,part.height-1 do for xx=0,part.width-1 do
  local pixel=part:getPixel(xx,yy)
  if app.pixelColor.rgbaA(pixel)>=200 then
   minx=math.min(minx,xx);miny=math.min(miny,yy);maxx=math.max(maxx,xx);maxy=math.max(maxy,yy)
  else part:drawPixel(xx,yy,0) end
 end end
 assert(maxx>=minx,'Empty pattern')
 local trimmed=Image(maxx-minx+1,maxy-miny+1,ColorMode.RGB)
 trimmed:drawImage(part,Point(-minx,-miny));trimmed:resize(w,h)
 image:drawImage(trimmed,Point(x,y))
end
local current=assert(app.open('art_files/environment/tilesets/green_hill/archive/green_hill.aseprite'))
local result=Sprite(128,320,ColorMode.RGB)
result.layers[1].name='tiles'
local terrain=Image(128,224,ColorMode.RGB)
local function crop(sheet,x,y,w,h)
 local part=Image(w,h,ColorMode.RGB);part:drawImage(sheet,Point(-x,-y));return part
end
-- Preserve the cell positions already used in intro; all new patterns are appended below.
local legacy={
 {0,0,0},{16,0,1},{48,0,2},{16,16,3},
 {0,16,8},{80,16,9},{48,16,10},{112,48,11}
}
for _,entry in ipairs(legacy) do
 terrain:drawImage(crop(image,entry[1],entry[2],16,16),Point((entry[3]%8)*16,math.floor(entry[3]/8)*16))
end
terrain:drawImage(image,Point(0,96))
result:newCel(result.layers[1],1,terrain)
local props=result:newLayer();props.name='props'
local decorations=Image(128,320,ColorMode.RGB)
for _,layer in ipairs(current.layers) do if layer.name=='props' then
 local cel=assert(layer:cel(1));decorations:drawImage(cel.image,cel.position)
end end
local raw=assert(app.open('art_files/environment/tilesets/green_hill/reference/source.png'))
local rawImage=Image(raw.width,raw.height,ColorMode.RGB);rawImage:drawSprite(raw,1)
local function isolateProp(part)
 local seen,best={},{}
 local w,h=part.width,part.height
 for y=0,h-1 do for x=0,w-1 do
  local start=y*w+x
  if not seen[start] and app.pixelColor.rgbaA(part:getPixel(x,y))>=200 then
   local queue,component={{x,y}},{};seen[start]=true
   local i=1
   while i<=#queue do
    local p=queue[i];i=i+1;component[#component+1]=p
    for _,offset in ipairs({{-1,0},{1,0},{0,-1},{0,1},{-1,-1},{1,-1},{-1,1},{1,1}}) do
     local xx,yy=p[1]+offset[1],p[2]+offset[2]
     local key=yy*w+xx
     if xx>=0 and yy>=0 and xx<w and yy<h and not seen[key]
       and app.pixelColor.rgbaA(part:getPixel(xx,yy))>=200 then
      seen[key]=true;queue[#queue+1]={xx,yy}
     end
    end
   end
   if #component>#best then best=component end
  end
 end end
 local clean=Image(w,h,ColorMode.RGB)
 for _,p in ipairs(best) do clean:drawPixel(p[1],p[2],part:getPixel(p[1],p[2])) end
 return clean
end
local entries={
 -- Original source col,row; native width,height; atlas x,y.
 {0,3,48,64,0,224}, -- Palm: 2m tall, clearly larger than Nyam.
 {2,2,48,32,48,224}, -- Shrub.
 {0,2,16,32,96,224}, -- Sunflower.
 {2,3,16,32,112,224}, -- Red flower.
 {3,2,32,16,48,256}, -- Rock.
 {3,3,32,16,80,256}, -- Grass.
 {1,2,32,32,48,272}, -- Fern.
 {1,3,32,32,80,272}  -- Sign.
}
for _,entry in ipairs(entries) do
 local col,row,w,h,x,y=table.unpack(entry)
 local left,top=math.floor(col*raw.width/4),math.floor(row*raw.height/4)
 local right,bottom=math.floor((col+1)*raw.width/4),math.floor((row+1)*raw.height/4)
 local part=crop(rawImage,left,top,right-left,bottom-top)
 part:resize(w,h);part=isolateProp(part);decorations:drawImage(part,Point(x,y))
end
result:newCel(props,1,decorations)
result:saveAs(folder..'green_hill-patterns.aseprite')
local combined=Image(128,320,ColorMode.RGB);combined:drawSprite(result,1)
local png=Sprite(128,320,ColorMode.RGB);png:newCel(png.layers[1],1,combined)
png:saveAs(folder..'green_hill-patterns.png')
-- Compact review: premade patterns on the left, resized props on the right.
local review=Image(256,128,ColorMode.RGB)
review:drawImage(image)
review:drawImage(crop(decorations,0,224,128,128),Point(128,0))
local preview=Sprite(256,128,ColorMode.RGB);preview:newCel(preview.layers[1],1,review)
app.activeSprite=preview;app.command.SpriteSize{width=1024,height=512,method='nearest'}
preview:saveAs('/tmp/green-hill-patterns-review.png')
