package com.github.maprevealer.commands;

import com.github.maprevealer.util.ColorScheme;
import com.github.maprevealer.util.MapZoom;

import java.util.List;
import java.util.Locale;

/**
 * Order-independent render options shared by the hand and wall commands:
 * {@code [zoom] [style] [y:<level>|surface] [name:<wall>]}.
 *
 * @param depthSet true when the player chose a depth; {@code depth} is then null for surface/auto
 * @param legacyDepth true when a bare number was read as a depth (old command form)
 */
public record MapOptions(MapZoom zoom, ColorScheme style, boolean depthSet, Integer depth,
                         String name, boolean legacyDepth) {

    public static final MapOptions NONE = new MapOptions(null, null, false, null, null, false);

    public record Parsed(MapOptions options, String error) {
        boolean ok() { return error == null; }
    }

    /**
     * @param bareNumbersAreDepth old command forms read a bare number as a Y-level instead of a zoom
     * @param allowName           whether {@code name:<wall>} is accepted
     */
    public static Parsed parse(List<String> tokens, boolean bareNumbersAreDepth, boolean allowName) {
        MapZoom zoom = null;
        ColorScheme style = null;
        boolean depthSet = false;
        Integer depth = null;
        String name = null;
        boolean legacyDepth = false;

        for (String raw : tokens) {
            String token = raw.toLowerCase(Locale.ROOT);
            String depthValue = valueAfter(token, "y:", "y=", "depth:", "depth=");
            String nameValue = valueAfter(token, "name:", "name=");
            Integer number = parseInt(token);

            if (depthValue != null || token.equals("surface") || token.equals("auto")) {
                if (depthSet) return error("Choose only one depth.");
                depthSet = true;
                if (depthValue != null && !depthValue.equals("auto") && !depthValue.equals("surface")) {
                    depth = parseInt(depthValue);
                    if (depth == null) return error("Depth must be a Y-level, for example y:64, or surface.");
                }
            } else if (nameValue != null) {
                if (!allowName) return error("A name can only be given when creating a wall.");
                if (nameValue.isBlank()) return error("Use name:<wall> to name a wall.");
                name = nameValue;
            } else if (number != null && bareNumbersAreDepth) {
                if (depthSet) return error("Choose only one depth.");
                depthSet = true;
                depth = number;
                legacyDepth = true;
            } else if (MapZoom.parse(token) != null) {
                if (zoom != null) return error("Choose only one zoom.");
                zoom = MapZoom.parse(token);
            } else if (ColorScheme.fromString(token) != null) {
                if (style != null) return error("Choose only one style.");
                style = ColorScheme.fromString(token);
            } else if (number != null) {
                return error("Zoom numbers are 0-4. Use y:" + number + " to render from a Y-level.");
            } else {
                return error("Unknown option '" + raw + "'. Zooms: " + String.join(", ", MapZoom.ids())
                        + ". Styles: " + ColorScheme.getAvailableSchemes() + ". Depth: y:<level> or surface.");
            }
        }
        return new Parsed(new MapOptions(zoom, style, depthSet, depth, name, legacyDepth), null);
    }

    public boolean isEmpty() {
        return zoom == null && style == null && !depthSet && name == null;
    }

    private static Parsed error(String message) {
        return new Parsed(null, message);
    }

    private static String valueAfter(String token, String... prefixes) {
        for (String prefix : prefixes) if (token.startsWith(prefix)) return token.substring(prefix.length());
        return null;
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
