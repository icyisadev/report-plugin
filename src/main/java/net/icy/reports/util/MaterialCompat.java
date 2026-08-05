package net.icy.reports.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Resolves the modern (1.13+) material constants used by this plugin, falling back to the
 * pre-1.13 legacy id + durability/data-value pair when the modern constant doesn't exist on
 * the running server version. This lets the plugin load on older servers without crashing,
 * even though features like hex chat colours still require 1.16+ on the client.
 */
public final class MaterialCompat {

    private MaterialCompat() {
    }

    private static Material resolve(String modern, String legacy) {
        try {
            return Material.valueOf(modern);
        } catch (IllegalArgumentException ex) {
            return Material.valueOf(legacy);
        }
    }

    public static ItemStack skeletonHead() {
        try {
            return new ItemStack(Material.valueOf("SKELETON_SKULL"));
        } catch (IllegalArgumentException ex) {
            ItemStack item = new ItemStack(Material.valueOf("SKULL_ITEM"));
            item.setDurability((short) 0); // SkullType.SKELETON data value
            return item;
        }
    }

    public static ItemStack playerHead() {
        try {
            return new ItemStack(Material.valueOf("PLAYER_HEAD"));
        } catch (IllegalArgumentException ex) {
            ItemStack item = new ItemStack(Material.valueOf("SKULL_ITEM"));
            item.setDurability((short) 3); // SkullType.PLAYER data value
            return item;
        }
    }

    public static ItemStack grayGlassPane() {
        Material m = resolve("GRAY_STAINED_GLASS_PANE", "STAINED_GLASS_PANE");
        ItemStack item = new ItemStack(m);
        if (m.name().equals("STAINED_GLASS_PANE")) {
            item.setDurability((short) 7); // gray dye colour data value
        }
        return item;
    }

    public static ItemStack whiteWool() {
        Material m = resolve("WHITE_WOOL", "WOOL");
        ItemStack item = new ItemStack(m);
        if (m.name().equals("WOOL")) {
            item.setDurability((short) 0); // white dye colour data value
        }
        return item;
    }

    public static ItemStack beacon() {
        return new ItemStack(Material.valueOf("BEACON"));
    }

    /**
     * Resolves an item from a user-configured material name (staffgui.yml), falling back to
     * the plugin's built-in cross-version default (with legacy id/durability handling) if the
     * configured name is blank, unrecognised, or unsupported on this server version.
     *
     * Resolution only happens once per config load (see ConfigManager), not per GUI open,
     * so this cost is paid at most once per reload rather than on every inventory build.
     */
    public static ItemStack resolveConfigured(String configuredName, ItemStack defaultItem) {
        if (configuredName == null || configuredName.trim().isEmpty()) {
            return defaultItem;
        }
        Material match = Material.matchMaterial(configuredName.trim());
        if (match == null) {
            return defaultItem;
        }
        return new ItemStack(match);
    }
}
