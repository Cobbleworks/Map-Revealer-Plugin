package com.github.maprevealer.commands;

import com.github.maprevealer.util.ColorScheme;
import com.github.maprevealer.util.MapZoom;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapOptionsTest {
    @Test
    void zoomStyleAndDepthMayComeInAnyOrder() {
        MapOptions first = MapOptions.parse(List.of("far", "autumn", "y:64"), false, false).options();
        MapOptions second = MapOptions.parse(List.of("Y=64", "AUTUMN", "3"), false, false).options();
        assertEquals(first, second);
        assertEquals(MapZoom.FAR, first.zoom());
        assertEquals(ColorScheme.AUTUMN, first.style());
        assertTrue(first.depthSet());
        assertEquals(64, first.depth());
    }

    @Test
    void surfaceSelectsTheDimensionDefaultAndNothingMeansNoChange() {
        MapOptions surface = MapOptions.parse(List.of("surface"), false, false).options();
        assertTrue(surface.depthSet());
        assertNull(surface.depth());
        assertTrue(MapOptions.parse(List.of(), false, false).options().isEmpty());
    }

    @Test
    void bareNumbersAreZoomsExceptInTheOldCommandForm() {
        assertEquals(MapZoom.MEDIUM, MapOptions.parse(List.of("2"), false, false).options().zoom());
        MapOptions legacy = MapOptions.parse(List.of("-10", "grayscale"), true, false).options();
        assertEquals(-10, legacy.depth());
        assertTrue(legacy.legacyDepth());
        assertNull(legacy.zoom());
        String error = MapOptions.parse(List.of("64"), false, false).error();
        assertTrue(error.contains("y:64"), error);
    }

    @Test
    void conflictingOrUnknownOptionsAreRejected() {
        assertFalse(MapOptions.parse(List.of("near", "far"), false, false).ok());
        assertFalse(MapOptions.parse(List.of("sepia", "ocean"), false, false).ok());
        assertFalse(MapOptions.parse(List.of("y:1", "surface"), false, false).ok());
        assertFalse(MapOptions.parse(List.of("y:high"), false, false).ok());
        assertFalse(MapOptions.parse(List.of("sepai"), false, false).ok());
        assertFalse(MapOptions.parse(List.of("name:atlas"), false, false).ok());
        assertEquals("atlas", MapOptions.parse(List.of("name:Atlas", "near"), false, true).options().name());
    }
}
