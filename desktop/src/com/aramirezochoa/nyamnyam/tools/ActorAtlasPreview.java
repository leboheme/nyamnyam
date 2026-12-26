package com.aramirezochoa.nyamnyam.tools;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import javax.imageio.ImageIO;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Builds a LibGDX atlas from versioned sheets without opening a graphics context. */
public final class ActorAtlasPreview {
    private static final Path SHEETS = Path.of("design/export/actors");

    private ActorAtlasPreview() {
    }

    public static void main(String[] args) throws IOException {
        Path output = Path.of(args[0]);
        List<Path> sheets = new ArrayList<>();
        if (args.length == 1) {
            try (var files = Files.list(SHEETS)) {
                files.filter(path -> path.toString().endsWith(".json")).sorted().forEach(sheets::add);
            }
        } else {
            for (int i = 1; i < args.length; i++) {
                sheets.add(SHEETS.resolve(args[i] + ".json"));
            }
        }

        Map<String, String> origins = new HashMap<>();
        List<Path> images = new ArrayList<>();
        StringBuilder atlas = new StringBuilder();
        for (Path sheet : sheets) {
            JsonValue data = new JsonReader().parse(new FileHandle(sheet.toFile()));
            JsonValue meta = data.require("meta");
            Path image = sheet.resolveSibling(meta.getString("image"));
            BufferedImage pixels = ImageIO.read(image.toFile());
            if (pixels == null || pixels.getWidth() != meta.require("size").getInt("w")
                    || pixels.getHeight() != meta.require("size").getInt("h")) {
                throw new IllegalArgumentException("Invalid image for " + sheet);
            }
            images.add(image);
            if (!atlas.isEmpty()) atlas.append('\n');
            atlas.append(image.getFileName()).append("\nsize: ").append(pixels.getWidth())
                    .append(',').append(pixels.getHeight())
                    .append("\nformat: RGBA8888\nfilter: Nearest,Nearest\nrepeat: none\n");

            JsonValue frames = data.require("frames");
            JsonValue layers = meta.require("layers");
            JsonValue tags = meta.require("frameTags");
            if (layers.size == 0 || frames.size == 0 || frames.size % layers.size != 0) {
                throw new IllegalArgumentException("Expected an equal number of frames per layer in " + sheet);
            }
            int length = frames.size / layers.size;
            for (int i = 0; i < layers.size; i++) {
                String layer = layers.get(i).getString("name");
                String origin = sheet + " [" + layer + "]";
                if (tags.size == 0) {
                    appendSequence(atlas, origins, origin, layer, pixels, frames, i * length, length);
                }
                for (JsonValue tag : tags) {
                    int from = tag.getInt("from");
                    int to = tag.getInt("to");
                    if (from < 0 || to < from || to >= length) {
                        throw new IllegalArgumentException("Invalid tag range in " + origin);
                    }
                    String name = tag.getString("name");
                    appendSequence(atlas, origins, origin + " / " + name, layer + "_" + name,
                            pixels, frames, i * length + from, to - from + 1);
                }
            }
        }

        Files.createDirectories(output);
        for (Path image : images) {
            Files.copy(image, output.resolve(image.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        }
        Path target = output.resolve("actors.atlas");
        Files.writeString(target, atlas);
        FileHandle file = new FileHandle(target.toFile());
        TextureAtlasData parsed = new TextureAtlasData(file, file.parent(), false);
        System.out.println(target + " (" + origins.size() + " keys, " + parsed.getRegions().size + " regions)");
    }

    private static void appendSequence(StringBuilder atlas, Map<String, String> origins, String origin,
                                       String name, BufferedImage image, JsonValue frames, int start, int count) {
        String key = name.toUpperCase(Locale.ROOT).replace(' ', '_');
        StringBuilder regions = new StringBuilder();
        boolean visible = false;
        for (int index = 0; index < count; index++) {
            JsonValue rect = frames.get(start + index).require("frame");
            Rectangle bounds = new Rectangle(rect.getInt("x"), rect.getInt("y"), rect.getInt("w"), rect.getInt("h"));
            Rectangle content = visibleBounds(image, bounds);
            visible |= !content.isEmpty();
            // BubbleRenderer fits the captive to the visible drawing, not the full creature canvas.
            if (key.endsWith("_TRAPPED") && !content.isEmpty()) bounds = content;
            int x = bounds.x;
            int y = bounds.y;
            int width = bounds.width;
            int height = bounds.height;
            regions.append(key).append("\n  rotate: false\n  xy: ").append(x).append(", ").append(y)
                    .append("\n  size: ").append(width).append(", ").append(height)
                    .append("\n  orig: ").append(width).append(", ").append(height)
                    .append("\n  offset: 0, 0\n  index: ").append(index).append('\n');
        }
        if (!visible) return;
        String previous = origins.putIfAbsent(key, origin);
        if (previous != null) {
            throw new IllegalArgumentException("Duplicate key " + key + ": " + previous + " and " + origin);
        }
        atlas.append(regions);
    }

    private static Rectangle visibleBounds(BufferedImage image, Rectangle frame) {
        int left = frame.x + frame.width;
        int top = frame.y + frame.height;
        int right = frame.x;
        int bottom = frame.y;
        for (int y = frame.y; y < frame.y + frame.height; y++) {
            for (int x = frame.x; x < frame.x + frame.width; x++) {
                if ((image.getRGB(x, y) >>> 24) == 0) continue;
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x + 1);
                bottom = Math.max(bottom, y + 1);
            }
        }
        return new Rectangle(left, top, right - left, bottom - top);
    }
}
