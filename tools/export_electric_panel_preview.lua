local sprite = assert(app.open(app.params.source))
local image = Image(32, 32, ColorMode.RGB)
for _, layer in ipairs(sprite.layers) do
    if layer.name == "panel" or layer.name == "led_green" then
        local cel = assert(layer:cel(1))
        image:drawImage(cel.image, Point(cel.position.x - 2, cel.position.y - 2))
    end
end
local preview = Sprite(32, 32, ColorMode.RGB)
preview:newCel(preview.layers[1], 1, image)
preview:saveAs(app.params.output)
