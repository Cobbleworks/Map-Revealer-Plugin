package com.github.maprevealer.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorSchemeTest {
    private static final int COLORS = MapColorPalette.BASE_COLORS * 4;

    @Test
    void normalStyleLeavesEveryColorUnchanged() {
        for (int color = 0; color < 256; color++) {
            assertEquals((byte) color, ColorScheme.NORMAL.transformColor((byte) color));
        }
    }

    @Test
    void everyStyleMapsEveryPaletteColorToAVisiblePaletteColor() {
        for (ColorScheme scheme : ColorScheme.values()) {
            for (int color = 0; color < 4; color++) {
                assertEquals((byte) color, scheme.transformColor((byte) color), "transparent must stay transparent");
            }
            for (int color = 4; color < COLORS; color++) {
                int mapped = Byte.toUnsignedInt(scheme.transformColor((byte) color));
                assertTrue(mapped >= 4 && mapped < COLORS, scheme + " maps " + color + " outside the palette");
            }
        }
    }

    @Test
    void stylesKeepTerrainShadingExceptInvertedWhichFlipsIt() {
        for (ColorScheme scheme : ColorScheme.values()) {
            for (int base = 1; base < MapColorPalette.BASE_COLORS; base++) {
                int low = Byte.toUnsignedInt(scheme.transformColor((byte) (base * 4 + MapColorPalette.SHADE_LOW)));
                int normal = Byte.toUnsignedInt(scheme.transformColor((byte) (base * 4 + MapColorPalette.SHADE_NORMAL)));
                int high = Byte.toUnsignedInt(scheme.transformColor((byte) (base * 4 + MapColorPalette.SHADE_HIGH)));
                assertEquals(low >> 2, high >> 2, "shades of one color must stay one color");
                assertEquals(MapColorPalette.SHADE_NORMAL, normal & 3);
                int expectedHigh = scheme == ColorScheme.INVERTED ? MapColorPalette.SHADE_LOW : MapColorPalette.SHADE_HIGH;
                assertEquals(expectedHigh, high & 3, scheme + " shade of base " + base);
            }
        }
    }

    @Test
    void grayscaleOnlyUsesNeutralColors() {
        for (int base = 1; base < MapColorPalette.BASE_COLORS; base++) {
            int rgb = MapColorPalette.rgb(Byte.toUnsignedInt(ColorScheme.GRAYSCALE.transformColor((byte) (base * 4 + 2))));
            int red = (rgb >> 16) & 0xFF, green = (rgb >> 8) & 0xFF, blue = rgb & 0xFF;
            assertTrue(Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) <= 12);
        }
        int white = Byte.toUnsignedInt(ColorScheme.GRAYSCALE.transformColor((byte) (8 * 4 + 2)));
        int black = Byte.toUnsignedInt(ColorScheme.GRAYSCALE.transformColor((byte) (29 * 4 + 2)));
        assertTrue(luminance(white) > luminance(black) + 150);
    }

    @Test
    void netherTurnsWaterIntoLavaAndStylesRecolorGrass() {
        int water = MapColorPalette.WATER * 4 + 2;
        int lava = MapColorPalette.rgb(Byte.toUnsignedInt(ColorScheme.NETHER.transformColor((byte) water)));
        assertTrue(((lava >> 16) & 0xFF) > 180 && (lava & 0xFF) < 80, "nether water should look like lava");
        int grass = 1 * 4 + 2;
        for (ColorScheme scheme : ColorScheme.values()) {
            if (scheme == ColorScheme.NORMAL) continue;
            assertNotEquals((byte) grass, scheme.transformColor((byte) grass), scheme + " should restyle grass");
        }
    }

    @Test
    void paletteShadesMatchVanillaMultipliers() {
        assertEquals(0x7FB238, MapColorPalette.rgb(1 * 4 + MapColorPalette.SHADE_HIGH));
        assertEquals(0x597D27, MapColorPalette.rgb(1 * 4 + MapColorPalette.SHADE_LOW));
        assertEquals(0x6D9930, MapColorPalette.rgb(1 * 4 + MapColorPalette.SHADE_NORMAL));
        assertEquals(0x435E1D, MapColorPalette.rgb(1 * 4 + MapColorPalette.SHADE_LOWEST));
    }

    private static int luminance(int color) {
        int rgb = MapColorPalette.rgb(color);
        return (((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF)) / 3;
    }
}
