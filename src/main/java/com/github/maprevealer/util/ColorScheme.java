package com.github.maprevealer.util;

import java.util.function.IntPredicate;

/**
 * Map styles. Every non-normal style grades all 61 palette colors in RGB space
 * and snaps them to the nearest allowed palette color, so each style covers the
 * whole palette consistently. Shades are preserved, which keeps terrain relief.
 */
public enum ColorScheme {

    NORMAL("normal", "Default Minecraft map colors", null, base -> true, false),
    WITHERED("withered", "Faded, dusty, washed-out colors", StyleGrades::withered, base -> true, false),
    ENDER("ender", "Void purple with pale end-stone highlights", StyleGrades::ender, StyleGrades::voidTones, false),
    MYSTIC("mystic", "Moonlit blue and violet tones", StyleGrades::mystic, StyleGrades::arcane, false),
    NETHER("nether", "Crimson and ember tones with lava rivers", StyleGrades::nether, StyleGrades::fiery, false),
    SEPIA("sepia", "Antique parchment browns", StyleGrades::sepia, StyleGrades::warm, false),
    GRAYSCALE("grayscale", "True black and white tones", StyleGrades::grayscale, StyleGrades::neutral, false),
    INVERTED("inverted", "Photographic negative", StyleGrades::inverted, base -> true, true),
    OCEAN("ocean", "Teal and sea-blue nautical tones", StyleGrades::ocean, StyleGrades::marine, false),
    AUTUMN("autumn", "Orange and red foliage on golden fields", StyleGrades::autumn, base -> true, false);

    private final String id;
    private final String description;
    private final byte[] table;

    ColorScheme(String id, String description, Grade grade, IntPredicate palette, boolean invertShades) {
        this.id = id;
        this.description = description;
        this.table = grade == null ? null : buildTable(grade, palette, invertShades);
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public byte transformColor(byte baseColor) {
        int colorValue = baseColor & 0xFF;
        if (table == null || colorValue < 4 || colorValue >= table.length) return baseColor;
        return table[colorValue];
    }

    /** With invertShades, low and high brightness swap so inverted maps also invert their relief. */
    private static byte[] buildTable(Grade grade, IntPredicate palette, boolean invertShades) {
        byte[] table = new byte[MapColorPalette.BASE_COLORS * 4];
        for (int base = 1; base < MapColorPalette.BASE_COLORS; base++) {
            int target = MapColorPalette.nearestBase(grade.apply(base, MapColorPalette.baseRgb(base)), palette);
            for (int shade = 0; shade < 4; shade++) {
                int mapped = invertShades && shade != MapColorPalette.SHADE_NORMAL && shade != MapColorPalette.SHADE_LOWEST
                        ? MapColorPalette.SHADE_HIGH - shade : shade;
                table[base * 4 + shade] = (byte) (target * 4 + mapped);
            }
        }
        return table;
    }

    public static ColorScheme fromString(String input) {
        if (input == null) return null;

        String lower = input.toLowerCase().trim();
        for (ColorScheme scheme : values()) {
            if (scheme.id.equals(lower) || scheme.name().equalsIgnoreCase(lower)) {
                return scheme;
            }
        }
        if (lower.equals("default")) return NORMAL;
        if (lower.equals("greyscale")) return GRAYSCALE;
        return null;
    }

    public static String getAvailableSchemes() {
        StringBuilder sb = new StringBuilder();
        for (ColorScheme scheme : values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(scheme.id);
        }
        return sb.toString();
    }

    @FunctionalInterface
    interface Grade {
        int apply(int baseId, int rgb);
    }
}
