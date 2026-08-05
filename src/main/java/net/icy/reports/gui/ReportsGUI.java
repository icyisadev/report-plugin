package net.icy.reports.gui;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.manager.ConfigManager;
import net.icy.reports.model.Report;
import net.icy.reports.util.MaterialCompat;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReportsGUI implements InventoryHolder {

    public static final int SIZE = 54;
    public static final int PAGE_SIZE = 45; // slots 0-44

    // Only these slots get the plain decorative gray pane; 48/49/50 get the nav items below.
    private static final int[] DECORATIVE_SLOTS = {45, 46, 47, 51, 53};

    public static final int GO_BACK_SLOT = 48;
    public static final int INFO_SLOT = 49;
    public static final int NEXT_PAGE_SLOT = 50;

    private final Inventory inventory;
    // slot -> report id for the reports currently displayed on this page
    private final List<String> slotToReportId = new ArrayList<>();
    private final int page;
    private final int totalPages;

    public ReportsGUI(ReportsPlugin plugin, int page) {
        ConfigManager cfg = plugin.getConfigManager();
        List<Report> allReports = plugin.getReportManager().getReports();

        this.totalPages = Math.max(1, (int) Math.ceil(allReports.size() / (double) PAGE_SIZE));
        this.page = Math.max(0, Math.min(page, totalPages - 1));

        // gui-title is already colour-translated at config-load time; only the placeholder swap happens here.
        String title = cfg.getGuiTitleTemplate().replace("<number>", String.valueOf(allReports.size()));
        this.inventory = Bukkit.createInventory(this, SIZE, title);

        int fromIndex = this.page * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, allReports.size());
        List<Report> pageReports = fromIndex < toIndex ? allReports.subList(fromIndex, toIndex) : java.util.Collections.emptyList();

        populateReports(plugin, pageReports);
        populateDecoration();
        populateNavItems(plugin, allReports.size());
    }

    private void populateReports(ReportsPlugin plugin, List<Report> pageReports) {
        ConfigManager cfg = plugin.getConfigManager();

        int slot = 0;
        for (Report report : pageReports) {
            // Only a player who is online on THIS server can have their real skin fetched
            // reliably and instantly (no Mojang lookup needed - Bukkit already has their
            // profile in memory). Anyone offline, or online on a different server elsewhere
            // in the network, gets a skeleton skull instead as a neutral "not here" icon.
            UUID uuid = parseUuid(report.getReportedUuid());
            org.bukkit.entity.Player localPlayer = uuid != null ? Bukkit.getPlayer(uuid) : Bukkit.getPlayerExact(report.getReportedName());

            ItemStack head;
            if (localPlayer != null) {
                head = MaterialCompat.playerHead();
                ItemMeta rawMeta = head.getItemMeta();
                if (rawMeta instanceof SkullMeta) {
                    ((SkullMeta) rawMeta).setOwningPlayer(localPlayer);
                    head.setItemMeta(rawMeta);
                }
            } else {
                head = MaterialCompat.skeletonHead();
            }

            ItemMeta meta = head.getItemMeta();

            if (meta != null) {
                // head-name is already colour-translated at config-load time.
                meta.setDisplayName(cfg.getHeadNameTemplate().replace("<username>", report.getReportedName()));

                List<String> lore = new ArrayList<>();
                for (String line : cfg.getHeadLoreTemplate()) {
                    String replaced = line
                            .replace("<username>", report.getReportedName())
                            .replace("<reporter>", report.getReporterName())
                            .replace("<reason>", report.getReason())
                            .replace("<time>", report.getTime())
                            .replace("<date>", report.getDate())
                            .replace("<server>", report.getServer() != null ? report.getServer() : "");
                    // head-lore is already colour-translated at load time; placeholders are
                    // plain text so no further ColorUtil.color() call is needed here.
                    lore.add(replaced);
                }
                meta.setLore(lore);
                head.setItemMeta(meta);
            }

            inventory.setItem(slot, head);
            slotToReportId.add(report.getId());
            slot++;
        }
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void populateDecoration() {
        ItemStack pane = MaterialCompat.grayGlassPane();
        ItemMeta paneMeta = pane.getItemMeta();
        if (paneMeta != null) {
            paneMeta.setDisplayName(" ");
            pane.setItemMeta(paneMeta);
        }
        for (int decorativeSlot : DECORATIVE_SLOTS) {
            inventory.setItem(decorativeSlot, pane);
        }
    }

    private void populateNavItems(ReportsPlugin plugin, int totalReports) {
        ConfigManager cfg = plugin.getConfigManager();

        ItemStack goBack = cfg.getGoBackItem();
        ItemMeta goBackMeta = goBack.getItemMeta();
        if (goBackMeta != null) {
            goBackMeta.setDisplayName(cfg.getGoBackName());
            goBack.setItemMeta(goBackMeta);
        }
        inventory.setItem(GO_BACK_SLOT, goBack);

        ItemStack info = cfg.getInfoItem();
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.setDisplayName(cfg.getInfoName());
            List<String> infoLore = new ArrayList<>();
            for (String line : cfg.getInfoLoreTemplate()) {
                infoLore.add(line.replace("<number>", String.valueOf(totalReports)));
            }
            infoMeta.setLore(infoLore);
            info.setItemMeta(infoMeta);
        }
        inventory.setItem(INFO_SLOT, info);

        ItemStack nextPage = cfg.getNextPageItem();
        ItemMeta nextPageMeta = nextPage.getItemMeta();
        if (nextPageMeta != null) {
            nextPageMeta.setDisplayName(cfg.getNextPageName());
            nextPage.setItemMeta(nextPageMeta);
        }
        inventory.setItem(NEXT_PAGE_SLOT, nextPage);
    }

    /**
     * @return the report id displayed at the given slot, or null if the slot is empty/decorative/nav.
     */
    public String getReportIdAt(int slot) {
        if (slot < 0 || slot >= slotToReportId.size()) {
            return null;
        }
        return slotToReportId.get(slot);
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean hasPreviousPage() {
        return page > 0;
    }

    public boolean hasNextPage() {
        return page < totalPages - 1;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
