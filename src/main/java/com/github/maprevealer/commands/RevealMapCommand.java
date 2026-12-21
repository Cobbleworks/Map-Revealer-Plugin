package com.github.maprevealer.commands;

import com.github.maprevealer.MapRevealerPlugin;
import com.github.maprevealer.util.ColorScheme;
import com.github.maprevealer.util.MapRevealer;
import com.github.maprevealer.util.MapZoom;
import com.github.maprevealer.wall.MapWallManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * {@code /mapreveal hand|wall [zoom] [style] [y:<level>]}: one option syntax for
 * held maps and item-frame walls, plus wall management and legacy forms.
 */
public class RevealMapCommand implements CommandExecutor, TabCompleter {
    private static final String REVEAL_PERMISSION = "maprevealer.reveal";
    private static final String WALL_PERMISSION = "maprevealer.wall.manage";
    private static final List<String> WALL_ACTIONS = List.of("refresh", "expand", "info", "set", "list", "remove", "help");
    private static final List<String> DEPTH_SUGGESTIONS = List.of("surface", "y:64", "y:32", "y:0", "y:-32");

    private final MapRevealerPlugin plugin;

    public RevealMapCommand(MapRevealerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        if (args.length == 0) return handleHand(player, List.of(), false);

        List<String> rest = Arrays.asList(args).subList(1, args.length);
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "hand" -> handleHand(player, rest, false);
            case "wall" -> handleWall(player, rest);
            case "walls" -> handleWall(player, List.of("list"));
            case "lock" -> handleLock(player);
            case "styles", "style", "themes", "schemes", "colors", "zooms" -> handleStyles(player);
            case "help" -> handleHelp(player);
            // Older forms: "/revealmap [depth] [scheme]" and "/revealmap reveal [depth] [theme]".
            case "reveal" -> handleHand(player, rest, true);
            default -> handleHand(player, Arrays.asList(args), true);
        };
    }

    // ------------------------------------------------------------------ hand

    private boolean handleHand(Player player, List<String> tokens, boolean legacy) {
        if (!player.hasPermission(REVEAL_PERMISSION)) {
            player.sendMessage("§cYou do not have permission to reveal maps.");
            return true;
        }
        MapOptions.Parsed parsed = MapOptions.parse(tokens, legacy, false);
        if (!parsed.ok()) {
            player.sendMessage("§c" + parsed.error());
            player.sendMessage("§7Usage: /mapreveal hand [zoom] [style] [y:<level>|surface]");
            return true;
        }
        MapOptions options = parsed.options();
        ItemStack held = player.getInventory().getItemInMainHand();

        MapView view;
        World world;
        if (held.getType() == Material.MAP) {
            world = player.getWorld();
            if (!validDepth(player, world, options)) return true;
            MapZoom zoom = options.zoom() == null ? plugin.defaultZoom() : options.zoom();
            view = createMap(world, zoom, zoom.alignCenter(player.getLocation().getBlockX()),
                    zoom.alignCenter(player.getLocation().getBlockZ()));
            giveMap(player, held, new ItemStack(Material.FILLED_MAP), view);
            player.sendMessage("§aCreated map #" + view.getId() + " around your position.");
        } else if (held.getType() == Material.FILLED_MAP) {
            if (!(held.getItemMeta() instanceof MapMeta meta) || !meta.hasMapView() || meta.getMapView() == null) {
                player.sendMessage("§cThis map does not have valid map data!");
                return true;
            }
            view = meta.getMapView();
            world = view.getWorld();
            if (world == null) {
                player.sendMessage("§cThis map is not associated with a loaded world!");
                return true;
            }
            String owner = plugin.walls().owningWall(view.getId());
            if (owner != null) {
                player.sendMessage("§cMap #" + view.getId() + " belongs to the wall '" + owner
                        + "'. Look at the wall and use /mapreveal wall [zoom] [style] instead.");
                return true;
            }
            if (!validDepth(player, world, options)) return true;
            MapZoom zoom = options.zoom();
            if (zoom != null && zoom.scale() != view.getScale().getValue()) {
                // Like a cartography table: zooming makes a new map and leaves other copies untouched.
                int previousId = view.getId();
                view = createMap(world, zoom, zoom.alignCenter(view.getCenterX()), zoom.alignCenter(view.getCenterZ()));
                giveMap(player, held, held.clone(), view);
                player.sendMessage("§aCreated map #" + view.getId() + " at zoom " + zoom.id()
                        + " from map #" + previousId + ".");
            }
        } else {
            player.sendMessage("§cHold a filled map, or an empty map to create one here.");
            return true;
        }

        render(player, view, world, options);
        if (options.legacyDepth()) {
            player.sendMessage("§7Tip: depths are now written as y:<level>, for example /mapreveal hand y:"
                    + options.depth() + (options.style() == null ? "" : " " + options.style().getId()) + ".");
        }
        return true;
    }

    private boolean validDepth(Player player, World world, MapOptions options) {
        if (options.depth() == null) return true;
        int depth = options.depth();
        if (depth < world.getMinHeight() || depth >= world.getMaxHeight()) {
            player.sendMessage("§cDepth must be between " + world.getMinHeight() + " and " + (world.getMaxHeight() - 1) + "!");
            return false;
        }
        return true;
    }

    private static MapView createMap(World world, MapZoom zoom, int centerX, int centerZ) {
        MapView view = Bukkit.createMap(world);
        view.setScale(MapView.Scale.valueOf((byte) zoom.scale()));
        view.setCenterX(centerX);
        view.setCenterZ(centerZ);
        view.setTrackingPosition(true);
        view.setUnlimitedTracking(false);
        return view;
    }

    /** Replaces one item of the held stack with a filled map showing {@code view}. */
    private static void giveMap(Player player, ItemStack held, ItemStack template, MapView view) {
        ItemStack map = template;
        map.setAmount(1);
        MapMeta meta = (MapMeta) map.getItemMeta();
        meta.setMapView(view);
        map.setItemMeta(meta);
        if (held.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(map);
            return;
        }
        held.setAmount(held.getAmount() - 1);
        player.getInventory().setItemInMainHand(held);
        player.getInventory().addItem(map).values()
                .forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        player.sendMessage("§7The new map was added to your inventory.");
    }

    private void render(Player player, MapView view, World world, MapOptions options) {
        Integer depth = plugin.renderer().effectiveDepth(world, options.depth());
        ColorScheme style = options.style() == null ? ColorScheme.NORMAL : options.style();
        MapZoom zoom = MapZoom.ofScale(view.getScale().getValue());
        player.sendMessage("§aRevealing map #" + view.getId() + ": zoom " + zoom.describe() + ", style "
                + style.getId() + ", " + (depth == null ? "surface" : "Y=" + depth) + "...");

        long startTime = System.currentTimeMillis();
        plugin.renderer().render(view, world, depth, style, result -> {
            if (!result.success()) {
                if (player.isOnline()) player.sendMessage("§cMap reveal failed: " + result.error());
                return;
            }
            boolean lock = style != ColorScheme.NORMAL || depth != null;
            if (lock && !MapRevealer.isMapLocked(view)) MapRevealer.lockMap(view);
            if (!player.isOnline()) return;
            player.sendMap(view);
            player.sendMessage("§aMap #" + view.getId() + " revealed §7(" + result.changedPixels() + " changed pixels, "
                    + (System.currentTimeMillis() - startTime) + "ms, center " + view.getCenterX() + ", " + view.getCenterZ() + ")");
            if (result.capturedChunks() < result.requestedChunks()) {
                player.sendMessage("§e" + (result.requestedChunks() - result.capturedChunks())
                        + " ungenerated terrain chunks were left blank.");
            }
            if (lock) player.sendMessage("§7The map is locked so exploration cannot overwrite its style or depth.");
        }, rows -> { if (player.isOnline()) player.sendMap(view); });
    }

    private boolean handleLock(Player player) {
        if (!player.hasPermission(REVEAL_PERMISSION)) {
            player.sendMessage("§cYou do not have permission to lock maps.");
            return true;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType() != Material.FILLED_MAP || !(held.getItemMeta() instanceof MapMeta meta)
                || !meta.hasMapView() || meta.getMapView() == null) {
            player.sendMessage("§cYou must be holding a filled map to use this command!");
            return true;
        }
        MapView mapView = meta.getMapView();
        if (MapRevealer.isMapLocked(mapView)) {
            player.sendMessage("§eMap #" + mapView.getId() + " is already locked!");
        } else if (MapRevealer.lockMap(mapView)) {
            player.sendMessage("§aMap #" + mapView.getId() + " locked. It will no longer update when you explore.");
        } else {
            player.sendMessage("§cFailed to lock the map. Please try again.");
        }
        return true;
    }

    private boolean handleStyles(Player player) {
        player.sendMessage("§6=== Map Styles ===");
        for (ColorScheme scheme : ColorScheme.values()) {
            player.sendMessage("§e" + scheme.getId() + " §7- " + scheme.getDescription());
        }
        player.sendMessage("§6=== Zoom Levels ===");
        MapZoom defaultZoom = plugin.defaultZoom();
        for (MapZoom zoom : MapZoom.values()) {
            player.sendMessage("§e" + zoom.id() + " §7(" + zoom.scale() + ") - 1:" + zoom.blocksPerPixel() + ", "
                    + zoom.blocksPerMap() + "x" + zoom.blocksPerMap() + " blocks per map"
                    + (zoom == defaultZoom ? " §a(default)" : ""));
        }
        player.sendMessage("§7Example: /mapreveal hand far autumn, or /mapreveal wall near sepia");
        return true;
    }

    private boolean handleHelp(Player player) {
        player.sendMessage("§6=== Map Revealer ===");
        player.sendMessage("§e/mapreveal hand [zoom] [style] [y:<level>] §7- Render the held map. "
                + "An empty map becomes a new map of your area.");
        if (player.hasPermission(WALL_PERMISSION)) {
            player.sendMessage("§e/mapreveal wall [zoom] [style] [y:<level>] §7- Look at an item-frame wall to "
                    + "create it, or to change an existing wall.");
            player.sendMessage("§e/mapreveal wall help §7- Refresh, expand, configure, and remove walls");
        }
        player.sendMessage("§e/mapreveal styles §7- List styles and zoom levels");
        player.sendMessage("§e/mapreveal lock §7- Lock the held map against exploration updates");
        player.sendMessage("§7Options can be given in any order. Zoom: " + String.join(", ", MapZoom.ids())
                + ". Depth: y:<level> or surface.");
        return true;
    }

    // ------------------------------------------------------------------ wall

    private boolean handleWall(Player player, List<String> tokens) {
        if (!player.hasPermission(WALL_PERMISSION)) {
            player.sendMessage("§cYou do not have permission to manage map walls.");
            return true;
        }
        MapWallManager walls = plugin.walls();
        String action = tokens.isEmpty() ? "" : tokens.get(0).toLowerCase(Locale.ROOT);
        List<String> rest = tokens.isEmpty() ? List.of() : tokens.subList(1, tokens.size());

        switch (action) {
            case "help" -> { return handleWallHelp(player); }
            case "list" -> {
                player.sendMessage("§6=== Managed Map Walls ===");
                walls.list().forEach(line -> player.sendMessage("§7" + line));
                return true;
            }
            case "create" -> { return handleCreate(player, rest); }
            case "refresh" -> {
                String name = !rest.isEmpty() ? rest.get(0) : targetOrHint(player, "refresh");
                if (name != null) reply(player, walls.forceRefresh(name, player));
                return true;
            }
            case "expand", "info", "remove" -> {
                String name = !rest.isEmpty() ? rest.get(0) : targetOrHint(player, action);
                if (name == null) return true;
                if (action.equals("expand")) reply(player, walls.expand(player, name));
                else if (action.equals("remove")) reply(player, walls.remove(name));
                else walls.info(name).forEach(line -> reply(player, line));
                return true;
            }
            case "set" -> { return handleSet(player, rest); }
            default -> { }
        }

        MapOptions.Parsed parsed = MapOptions.parse(tokens, false, true);
        if (!parsed.ok()) {
            reply(player, "§c" + parsed.error());
            player.sendMessage("§7Usage: /mapreveal wall [zoom] [style] [y:<level>|surface], or /mapreveal wall help");
            return true;
        }
        MapOptions options = parsed.options();
        String target = walls.targetWall(player);
        if (target != null) {
            if (options.name() != null) {
                reply(player, "This frame already belongs to the wall '" + target + "'.");
            } else if (options.isEmpty()) {
                walls.info(target).forEach(line -> reply(player, line));
                reply(player, "Change it with /mapreveal wall [zoom] [style] [y:<level>] while looking at it.");
            } else {
                reply(player, walls.update(target, options.zoom(), options.style(), options.depthSet(), options.depth(), player));
            }
            return true;
        }
        if (tokens.isEmpty() && !walls.looksAtFrame(player)) return handleWallHelp(player);
        return create(player, options);
    }

    /** Older form {@code wall create [name] [scale]}; options may follow the name. */
    private boolean handleCreate(Player player, List<String> tokens) {
        List<String> optionTokens = tokens;
        String name = null;
        if (!tokens.isEmpty() && !MapOptions.parse(tokens.subList(0, 1), false, true).ok()) {
            name = tokens.get(0);
            optionTokens = tokens.subList(1, tokens.size());
        }
        MapOptions.Parsed parsed = MapOptions.parse(optionTokens, false, true);
        if (!parsed.ok()) {
            reply(player, "§c" + parsed.error());
            return true;
        }
        MapOptions options = parsed.options();
        if (name != null && options.name() != null) {
            reply(player, "§cGive the wall name only once.");
            return true;
        }
        if (name != null) {
            options = new MapOptions(options.zoom(), options.style(), options.depthSet(), options.depth(), name, false);
        }
        return create(player, options);
    }

    private boolean create(Player player, MapOptions options) {
        String result = plugin.walls().create(player, options.name(), options.zoom(), options.style(),
                options.depthSet(), options.depth());
        reply(player, result);
        if (result.startsWith("Created")) {
            reply(player, "Look at the wall and use /mapreveal wall [zoom] [style] to change it later.");
        }
        return true;
    }

    /** {@code set [wall] <setting> <value>}; the wall defaults to the one being looked at. */
    private boolean handleSet(Player player, List<String> tokens) {
        String name;
        List<String> rest;
        if (!tokens.isEmpty() && isSetting(tokens.get(0))) {
            name = targetOrHint(player, "set");
            if (name == null) return true;
            rest = tokens;
        } else if (!tokens.isEmpty()) {
            name = tokens.get(0);
            rest = tokens.subList(1, tokens.size());
        } else {
            name = null;
            rest = List.of();
        }
        if (name == null || rest.size() < 2) {
            reply(player, "Usage: /mapreveal wall set [wall] <" + String.join("|", MapWallManager.SETTINGS) + "> <value>");
            return true;
        }
        reply(player, plugin.walls().configure(name, rest.get(0), String.join(" ", rest.subList(1, rest.size()))));
        return true;
    }

    private String targetOrHint(Player player, String action) {
        String target = plugin.walls().targetWall(player);
        if (target == null) {
            reply(player, "Look at a managed wall, or name it: /mapreveal wall " + action + " <wall>");
        }
        return target;
    }

    private boolean handleWallHelp(Player player) {
        player.sendMessage("§6=== Map Walls ===");
        player.sendMessage("§7Build a rectangle of item frames, look at the frame for your position, then:");
        player.sendMessage("§e/mapreveal wall [zoom] [style] [y:<level>] [name:<wall>] §7- Create the wall, "
                + "or change the wall you look at");
        player.sendMessage("§e/mapreveal wall info|refresh|expand|remove [wall] §7- Act on the wall you look at, or a named one");
        player.sendMessage("§e/mapreveal wall refresh all §7- Refresh every wall");
        player.sendMessage("§e/mapreveal wall set [wall] <setting> <value> §7- " + String.join(", ", MapWallManager.SETTINGS));
        player.sendMessage("§e/mapreveal wall list §7- Show all walls");
        player.sendMessage("§7Example: /mapreveal wall far sepia");
        return true;
    }

    private static void reply(Player player, String message) {
        player.sendMessage(message.startsWith("§") ? message : "§7" + message);
    }

    private static boolean isSetting(String token) {
        String value = token.toLowerCase(Locale.ROOT);
        return MapWallManager.SETTINGS.contains(value)
                || List.of("theme", "scheme", "scale", "y").contains(value);
    }

    // ------------------------------------------------------------ completion

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        String partial = args[args.length - 1];
        boolean walls = sender.hasPermission(WALL_PERMISSION);
        if (args.length == 1) {
            List<String> roots = new ArrayList<>(List.of("hand", "styles", "lock", "help"));
            if (walls) roots.addAll(1, List.of("wall", "walls"));
            return prefix(roots, partial);
        }
        List<String> previous = Arrays.asList(args).subList(1, args.length - 1);
        String root = args[0].toLowerCase(Locale.ROOT);
        if (root.equals("hand")) return prefix(optionSuggestions(previous, false), partial);
        if (!root.equals("wall") || !walls) return List.of();

        String action = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            List<String> values = new ArrayList<>(WALL_ACTIONS);
            values.addAll(optionSuggestions(List.of(), true));
            return prefix(values, partial);
        }
        List<String> names = plugin.walls().names();
        switch (action) {
            case "refresh" -> {
                if (args.length != 3) return List.of();
                List<String> values = new ArrayList<>(names);
                values.add("all");
                return prefix(values, partial);
            }
            case "expand", "info", "remove" -> { return args.length == 3 ? prefix(names, partial) : List.of(); }
            case "list", "help" -> { return List.of(); }
            case "set" -> { return completeSet(Arrays.asList(args).subList(2, args.length), names); }
            case "create" -> { return args.length == 3 ? List.of() : prefix(optionSuggestions(previous.subList(2, previous.size()), false), partial); }
            default -> { return prefix(optionSuggestions(previous, true), partial); }
        }
    }

    private static List<String> completeSet(List<String> tokens, List<String> names) {
        String partial = tokens.get(tokens.size() - 1);
        if (tokens.size() == 1) {
            List<String> values = new ArrayList<>(MapWallManager.SETTINGS);
            values.addAll(names);
            return prefix(values, partial);
        }
        int settingIndex = isSetting(tokens.get(0)) ? 0 : 1;
        if (tokens.size() - 1 == settingIndex) return prefix(MapWallManager.SETTINGS, partial);
        if (tokens.size() - 1 != settingIndex + 1) return List.of();
        List<String> values = switch (tokens.get(settingIndex).toLowerCase(Locale.ROOT)) {
            case "style", "theme", "scheme" -> Arrays.stream(ColorScheme.values()).map(ColorScheme::getId).toList();
            case "zoom", "scale" -> MapZoom.ids();
            case "depth", "y" -> List.of("auto", "64", "32", "0");
            case "locked", "markers", "auto-expand" -> List.of("on", "off");
            case "interval" -> List.of("15", "30", "60");
            case "label" -> List.of("off");
            default -> List.of();
        };
        return prefix(values, partial);
    }

    /** Zoom, style, and depth suggestions for options not chosen yet. */
    private static List<String> optionSuggestions(List<String> previous, boolean allowName) {
        boolean zoom = false, style = false, depth = false;
        for (String token : previous) {
            MapOptions.Parsed parsed = MapOptions.parse(List.of(token), false, true);
            if (!parsed.ok()) continue;
            zoom |= parsed.options().zoom() != null;
            style |= parsed.options().style() != null;
            depth |= parsed.options().depthSet();
        }
        List<String> values = new ArrayList<>();
        if (!zoom) values.addAll(MapZoom.ids());
        if (!style) Arrays.stream(ColorScheme.values()).map(ColorScheme::getId).forEach(values::add);
        if (!depth) values.addAll(DEPTH_SUGGESTIONS);
        if (allowName) values.add("name:");
        return values;
    }

    private static List<String> prefix(List<String> values, String partial) {
        String lower = partial.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
