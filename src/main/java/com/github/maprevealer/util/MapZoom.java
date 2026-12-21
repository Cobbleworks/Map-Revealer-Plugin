package com.github.maprevealer.util;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Named zoom levels shared by held maps and map walls. They correspond exactly
 * to the five vanilla map scales, from a close-up to the farthest view.
 */
public enum MapZoom {
    CLOSE(0, "close", "closeup", "close-up"),
    NEAR(1, "near"),
    MEDIUM(2, "medium", "mid"),
    FAR(3, "far"),
    MAX(4, "max", "farthest", "distant");

    private final int scale;
    private final String id;
    private final List<String> aliases;

    MapZoom(int scale, String id, String... aliases) {
        this.scale = scale;
        this.id = id;
        this.aliases = List.of(aliases);
    }

    public int scale() { return scale; }
    public String id() { return id; }
    public int blocksPerPixel() { return 1 << scale; }
    public int blocksPerMap() { return 128 << scale; }

    /** For example {@code near (1:2, 256x256 blocks)}. */
    public String describe() {
        return id + " (1:" + blocksPerPixel() + ", " + blocksPerMap() + "x" + blocksPerMap() + " blocks)";
    }

    /**
     * The center vanilla gives a new map containing this coordinate, so maps
     * of the same zoom tile the world in a fixed grid exactly like regular maps.
     */
    public int alignCenter(int coordinate) {
        int size = blocksPerMap();
        return Math.floorDiv(coordinate + 64, size) * size + size / 2 - 64;
    }

    public static MapZoom ofScale(int scale) {
        for (MapZoom zoom : values()) if (zoom.scale == scale) return zoom;
        throw new IllegalArgumentException("Map scale must be between 0 and 4.");
    }

    /** Accepts a zoom name, an alias, or a scale number from 0 to 4; null if unknown. */
    public static MapZoom parse(String input) {
        if (input == null) return null;
        String value = input.toLowerCase(Locale.ROOT).trim();
        for (MapZoom zoom : values()) {
            if (zoom.id.equals(value) || zoom.aliases.contains(value) || String.valueOf(zoom.scale).equals(value)) {
                return zoom;
            }
        }
        return null;
    }

    public static List<String> ids() {
        return Arrays.stream(values()).map(MapZoom::id).toList();
    }
}
