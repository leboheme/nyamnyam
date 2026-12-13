package com.aramirezochoa.nyamnyam.screen.game.room;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Covers existing terrain with seeded visual rectangles, leaving simulation geometry untouched. */
public final class RoomTileComposition {
    /** Top-left cell of a module in the room's authored row order. */
    public record Placement(RoomTileCatalog.Piece piece, int col, int row) { }

    private final RoomTileCatalog catalog;
    private final long seed;
    private RoomInstance cachedRoom;
    private RoomMaterial[][] snapshot;
    private final List<Placement> placements = new ArrayList<>();
    private final List<Placement> view = Collections.unmodifiableList(placements);

    public RoomTileComposition(RoomTileCatalog catalog, long seed) {
        this.catalog = catalog;
        this.seed = seed;
    }

    /** Rebuilds only when cell materials change; returning to the same geometry reproduces its modules. */
    public List<Placement> getPlacements(RoomInstance room) {
        if (changed(room)) rebuild(room);
        return view;
    }

    private boolean changed(RoomInstance room) {
        if (cachedRoom != room) return true;
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                if (snapshot[row][col] != room.getMaterialAt(col, row)) return true;
            }
        }
        return false;
    }

    private void rebuild(RoomInstance room) {
        int width = room.getWidth(), height = room.getHeight();
        snapshot = new RoomMaterial[height][width];
        boolean[][] covered = new boolean[height][width];
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) snapshot[row][col] = room.getMaterialAt(col, row);
        }
        placements.clear();
        Random random = new Random(seed);
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if (covered[row][col]) continue;
                RoomTileCatalog.Piece selected = null;
                int largest = 0;
                double totalWeight = 0;
                for (RoomTileCatalog.Piece piece : catalog.getPieces()) {
                    if (!fits(piece, col, row, covered)) continue;
                    int area = piece.width() * piece.height();
                    if (area < largest) continue;
                    if (area > largest) {
                        largest = area;
                        totalWeight = 0;
                        selected = null;
                    }
                    totalWeight += piece.weight();
                    if (selected == null || random.nextDouble() * totalWeight < piece.weight()) selected = piece;
                }
                if (selected == null) continue;
                placements.add(new Placement(selected, col, row));
                for (int y = row; y < row + selected.height(); y++) {
                    for (int x = col; x < col + selected.width(); x++) covered[y][x] = true;
                }
            }
        }
        cachedRoom = room;
    }

    private boolean fits(RoomTileCatalog.Piece piece, int col, int row, boolean[][] covered) {
        if (piece.width() > snapshot[0].length - col || piece.height() > snapshot.length - row) return false;
        for (int y = row; y < row + piece.height(); y++) {
            for (int x = col; x < col + piece.width(); x++) {
                if (covered[y][x] || snapshot[y][x] != piece.material()) return false;
            }
        }
        return true;
    }
}
