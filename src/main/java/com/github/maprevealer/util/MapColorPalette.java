package com.github.maprevealer.util;

import java.util.function.IntPredicate;

/**
 * The vanilla map palette (Minecraft 1.17+): 61 base colors, each stored with
 * four brightness shades. A map color byte is {@code baseId * 4 + shade}.
 */
public final class MapColorPalette {
    /** Number of base color ids, including the transparent id 0. */
    public static final int BASE_COLORS = 62;
    /** Shade indices as used by vanilla map rendering. */
    public static final int SHADE_LOW = 0;
    public static final int SHADE_NORMAL = 1;
    public static final int SHADE_HIGH = 2;
    public static final int SHADE_LOWEST = 3;
    public static final int WATER = 12;

    private static final int[] BASE_RGB = {
            0x000000, 0x7FB238, 0xF7E9A3, 0xC7C7C7, 0xFF0000, 0xA0A0FF, 0xA7A7A7, 0x007C00,
            0xFFFFFF, 0xA4A8B8, 0x976D4D, 0x707070, 0x4040FF, 0x8F7748, 0xFFFCF5, 0xD87F33,
            0xB24CD8, 0x6699D8, 0xE5E533, 0x7FCC19, 0xF27FA5, 0x4C4C4C, 0x999999, 0x4C7F99,
            0x7F3FB2, 0x334CB2, 0x664C33, 0x667F33, 0x993333, 0x191919, 0xFAEE4D, 0x5CDBD5,
            0x4A80FF, 0x00D93A, 0x815631, 0x700200, 0xD1B1A1, 0x9F5224, 0x95576C, 0x706C8A,
            0xBA8524, 0x677535, 0xA04D4E, 0x392923, 0x876B62, 0x575C5C, 0x7A4958, 0x4C3E5C,
            0x4C3223, 0x4C522A, 0x8E3C2E, 0x251610, 0xBD3031, 0x943F61, 0x5C191D, 0x167E86,
            0x3A8E8C, 0x562C3E, 0x14B485, 0x646464, 0xD8AF93, 0x7FA796
    };
    private static final int[] SHADE_MULTIPLIERS = {180, 220, 255, 135};
    private static final double[][] BASE_LAB = new double[BASE_COLORS][];

    static {
        for (int base = 1; base < BASE_COLORS; base++) BASE_LAB[base] = lab(BASE_RGB[base]);
    }

    private MapColorPalette() { }

    /** RGB of a base color at full brightness (the HIGH shade). */
    public static int baseRgb(int baseId) {
        return BASE_RGB[baseId];
    }

    /** RGB of a complete map color index, including its shade. */
    public static int rgb(int colorIndex) {
        int multiplier = SHADE_MULTIPLIERS[colorIndex & 3];
        int base = BASE_RGB[colorIndex >> 2];
        return ((((base >> 16) & 0xFF) * multiplier / 255) << 16)
                | ((((base >> 8) & 0xFF) * multiplier / 255) << 8)
                | ((base & 0xFF) * multiplier / 255);
    }

    /** Closest non-transparent base color by CIELAB distance among the allowed ids. */
    public static int nearestBase(int rgb, IntPredicate allowed) {
        double[] target = lab(rgb);
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int base = 1; base < BASE_COLORS; base++) {
            if (!allowed.test(base)) continue;
            double[] candidate = BASE_LAB[base];
            double dl = target[0] - candidate[0];
            double da = target[1] - candidate[1];
            double db = target[2] - candidate[2];
            double distance = dl * dl + da * da + db * db;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = base;
            }
        }
        if (best < 0) throw new IllegalArgumentException("No allowed palette color");
        return best;
    }

    static double[] lab(int rgb) {
        double r = linear((rgb >> 16) & 0xFF);
        double g = linear((rgb >> 8) & 0xFF);
        double b = linear(rgb & 0xFF);
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        double fx = labCurve(x);
        double fy = labCurve(y);
        double fz = labCurve(z);
        return new double[] {116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static double labCurve(double value) {
        return value > 216.0 / 24389.0 ? Math.cbrt(value) : (24389.0 / 27.0 * value + 16) / 116;
    }
}
