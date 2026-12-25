local sprite = app.open(app.params.source)
local previews = {flame = "fire.png", ashes = "fire_off.png"}
for _, tag in ipairs(sprite.tags) do
  local filename = previews[tag.name]
  if filename then
    local preview = Image(32, 32, ColorMode.RGB)
    preview:drawSprite(sprite, tag.fromFrame.frameNumber, Point(-2, -4))
    preview:saveAs(app.fs.joinPath(app.params.output, filename))
  end
end
