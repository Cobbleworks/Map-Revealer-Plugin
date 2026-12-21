package com.github.maprevealer.util;

/**
 * RGB color grades for map styles. Each grade receives a base color at full
 * brightness and returns the color it should resemble; {@link ColorScheme}
 * then snaps the result to the closest allowed palette color.
 */
final class StyleGrades {
    private static final double[] ENDER_STOPS = {0.0, 0.3, 0.55, 0.78, 1.0};
    private static final int[] ENDER_COLORS = {0x100818, 0x3C1A5A, 0x7F3FB2, 0xB27CD8, 0xE8E4B4};
    private static final double[] NETHER_STOPS = {0.0, 0.25, 0.45, 0.65, 0.82, 1.0};
    private static final int[] NETHER_COLORS = {0x140404, 0x5C191D, 0x9A2A22, 0xC8502A, 0xE0902E, 0xFAE07A};

    private StyleGrades() { }

    static int withered(int baseId, int color) {
        float[] hsv = hsv(color);
        return mix(fromHsv(hsv[0], hsv[1] * 0.3f, hsv[2] * 0.85f), 0x605846, 0.2);
    }

    static int ender(int baseId, int color) {
        return gradient(luminance(color), ENDER_STOPS, ENDER_COLORS);
    }

    static int mystic(int baseId, int color) {
        if (baseId == MapColorPalette.WATER) return fromHsv(235, 0.7f, 0.55f);
        float[] hsv = hsv(color);
        float hue = hsv[1] < 0.15f ? 290 - hsv[2] * 90 : 200 + hsv[0] / 360f * 100;
        return fromHsv(hue, clamp(0.3f + hsv[1] * 0.6f), 0.12f + hsv[2] * 0.88f);
    }

    static int nether(int baseId, int color) {
        if (baseId == MapColorPalette.WATER || baseId == 5) return 0xE06A1A; // water and ice become lava
        return gradient(luminance(color), NETHER_STOPS, NETHER_COLORS);
    }

    static int sepia(int baseId, int color) {
        int r = r(color), g = g(color), b = b(color);
        int toned = rgb(0.393 * r + 0.769 * g + 0.189 * b,
                0.349 * r + 0.686 * g + 0.168 * b,
                0.272 * r + 0.534 * g + 0.131 * b);
        return baseId == MapColorPalette.WATER ? mix(toned, 0x3A2A1C, 0.35) : toned;
    }

    static int grayscale(int baseId, int color) {
        double level = luminance(color) * 255;
        return rgb(level, level, level);
    }

    static int inverted(int baseId, int color) {
        return 0xFFFFFF ^ color;
    }

    static int ocean(int baseId, int color) {
        if (baseId == MapColorPalette.WATER) return 0x1E3C8C;
        float[] hsv = hsv(color);
        float hue = hsv[1] < 0.15f ? 195 : 160 + hsv[0] / 360f * 70;
        return fromHsv(hue, Math.max(hsv[1] * 0.8f, 0.18f), hsv[2]);
    }

    static int autumn(int baseId, int color) {
        float[] hsv = hsv(color);
        if (baseId == MapColorPalette.WATER) return 0x4C7F99; // muted steel-blue water against warm land
        if (hsv[0] >= 55 && hsv[0] <= 170 && hsv[1] > 0.15f) {
            // Yellow-green grass turns gold, deep green foliage turns orange-red.
            float hue = 45 - (hsv[0] - 55) / 115f * 37;
            return fromHsv(hue, clamp(hsv[1] * 1.1f + 0.1f), clamp(0.25f + hsv[2] * 0.85f));
        }
        return mix(color, 0xC86E28, 0.12);
    }

    // --- Candidate palettes: which base colors a style may resolve to. ---

    static boolean neutral(int baseId) {
        int color = MapColorPalette.baseRgb(baseId);
        int max = Math.max(r(color), Math.max(g(color), b(color)));
        int min = Math.min(r(color), Math.min(g(color), b(color)));
        return max - min <= 12;
    }

    static boolean warm(int baseId) {
        return hueBetween(baseId, 8, 58, 0.12f) || baseId == 29 || baseId == 14;
    }

    static boolean fiery(int baseId) {
        return hueBetween(baseId, 340, 60, 0.3f) || baseId == 29 || baseId == 51 || baseId == 35;
    }

    static boolean voidTones(int baseId) {
        return hueBetween(baseId, 240, 345, 0.12f) || baseId == 29 || baseId == 2;
    }

    static boolean arcane(int baseId) {
        return hueBetween(baseId, 170, 310, 0.12f) || baseId == 29 || baseId == 8;
    }

    static boolean marine(int baseId) {
        return hueBetween(baseId, 150, 240, 0.12f) || baseId == 29 || baseId == 8 || baseId == 14;
    }

    private static boolean hueBetween(int baseId, float from, float to, float minimumSaturation) {
        float[] hsv = hsv(MapColorPalette.baseRgb(baseId));
        if (hsv[1] < minimumSaturation) return false;
        return from <= to ? hsv[0] >= from && hsv[0] <= to : hsv[0] >= from || hsv[0] <= to;
    }

    // --- Color helpers ---

    static int r(int color) { return (color >> 16) & 0xFF; }
    static int g(int color) { return (color >> 8) & 0xFF; }
    static int b(int color) { return color & 0xFF; }

    static int rgb(double r, double g, double b) {
        return (channel(r) << 16) | (channel(g) << 8) | channel(b);
    }

    private static int channel(double value) {
        return (int) Math.round(Math.max(0, Math.min(255, value)));
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    static double luminance(int color) {
        return (0.2126 * r(color) + 0.7152 * g(color) + 0.0722 * b(color)) / 255.0;
    }

    static int mix(int from, int to, double amount) {
        return rgb(r(from) + (r(to) - r(from)) * amount,
                g(from) + (g(to) - g(from)) * amount,
                b(from) + (b(to) - b(from)) * amount);
    }

    /** Linear gradient through colors at ascending positions from 0 to 1. */
    static int gradient(double position, double[] stops, int[] colors) {
        if (position <= stops[0]) return colors[0];
        for (int index = 1; index < stops.length; index++) {
            if (position <= stops[index]) {
                return mix(colors[index - 1], colors[index],
                        (position - stops[index - 1]) / (stops[index] - stops[index - 1]));
            }
        }
        return colors[colors.length - 1];
    }

    static float[] hsv(int color) {
        float[] hsv = java.awt.Color.RGBtoHSB(r(color), g(color), b(color), null);
        return new float[] {hsv[0] * 360f, hsv[1], hsv[2]};
    }

    static int fromHsv(float hue, float saturation, float value) {
        float normalizedHue = ((hue % 360f) + 360f) % 360f / 360f;
        return java.awt.Color.HSBtoRGB(normalizedHue, clamp(saturation), clamp(value)) & 0xFFFFFF;
    }
}
