package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

/** Loads presentation-only modules; adding a design requires art and catalog data. */
public final class RoomTileCatalog {
    /** Dimensions are room cells, independent of collision and of the module's drawn details. */
    public record Piece(String region, RoomMaterial material, int width, int height, float weight) { }

    private final List<Piece> pieces;

    public RoomTileCatalog(FileHandle file) {
        JsonValue root = new JsonReader().parse(file);
        if (root.getInt("version") != 1) throw new IllegalArgumentException("Unsupported tile catalog: " + file);
        List<Piece> loaded = new ArrayList<>();
        EnumSet<RoomMaterial> fallbacks = EnumSet.noneOf(RoomMaterial.class);
        for (JsonValue item : root.require("pieces")) {
            Piece piece = new Piece(item.getString("region"), RoomMaterial.valueOf(item.getString("material")),
                    item.getInt("width"), item.getInt("height"), item.getFloat("weight"));
            if (piece.width() < 1 || piece.height() < 1 || !Float.isFinite(piece.weight()) || piece.weight() <= 0
                    || (piece.material() != RoomMaterial.SOLID && piece.material() != RoomMaterial.PLATFORM
                    && piece.material() != RoomMaterial.SLAB)
                    || (piece.material() != RoomMaterial.SOLID && piece.height() != 1)) {
                throw new IllegalArgumentException("Invalid terrain module: " + piece.region());
            }
            for (Piece existing : loaded) {
                if (existing.region().equals(piece.region())) {
                    throw new IllegalArgumentException("Repeated terrain module: " + piece.region());
                }
            }
            loaded.add(piece);
            if (piece.width() == 1 && piece.height() == 1) fallbacks.add(piece.material());
        }
        if (!fallbacks.containsAll(EnumSet.of(RoomMaterial.SOLID, RoomMaterial.PLATFORM, RoomMaterial.SLAB))) {
            throw new IllegalArgumentException("Tile catalog requires a 1x1 fallback for every terrain material");
        }
        pieces = Collections.unmodifiableList(loaded);
    }

    public List<Piece> getPieces() { return pieces; }
}
