package com.github.maprevealer.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MapZoomTest {
    @Test
    void namesAliasesAndNumbersSelectVanillaScales() {
        assertEquals(MapZoom.CLOSE, MapZoom.parse("close"));
        assertEquals(MapZoom.CLOSE, MapZoom.parse("Close-Up"));
        assertEquals(MapZoom.NEAR, MapZoom.parse("1"));
        assertEquals(MapZoom.FAR, MapZoom.parse("far"));
        assertEquals(MapZoom.MAX, MapZoom.parse("4"));
        assertNull(MapZoom.parse("5"));
        assertNull(MapZoom.parse("sepia"));
        assertEquals(2048, MapZoom.MAX.blocksPerMap());
        assertEquals(16, MapZoom.MAX.blocksPerPixel());
    }

    @Test
    void centersFollowTheVanillaMapGrid() {
        // Vanilla centers the map containing the origin at 0, 64, 192, 448, and 960 for scales 0-4.
        int[] originCenters = {0, 64, 192, 448, 960};
        for (MapZoom zoom : MapZoom.values()) {
            assertEquals(originCenters[zoom.scale()], zoom.alignCenter(0));
            int size = zoom.blocksPerMap();
            assertEquals(originCenters[zoom.scale()] + size, zoom.alignCenter(originCenters[zoom.scale()] + size / 2));
            assertEquals(originCenters[zoom.scale()] - size, zoom.alignCenter(originCenters[zoom.scale()] - size / 2 - 1));
        }
        assertEquals(0, MapZoom.CLOSE.alignCenter(63));
        assertEquals(128, MapZoom.CLOSE.alignCenter(64));
        assertEquals(0, MapZoom.CLOSE.alignCenter(-64));
        assertEquals(-128, MapZoom.CLOSE.alignCenter(-65));
    }
}
