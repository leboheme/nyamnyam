local sprite = app.open(app.params.source)
local light = nil
for _, tag in ipairs(sprite.tags) do
  if tag.name == 'light' then light = tag end
end
if not light then error('Missing light block tag') end
app.activeFrame = light.fromFrame
local image = Image(48, 48, ColorMode.RGB)
image:drawSprite(sprite, light.fromFrame.frameNumber, Point(0, 0))
local preview = Image(32, 32, ColorMode.RGB)
preview:drawImage(image, Point(-8, -8))
preview:saveAs(app.params.output)
