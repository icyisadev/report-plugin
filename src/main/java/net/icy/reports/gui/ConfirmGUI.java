package net.icy.reports.gui;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.manager.ConfigManager;
import net.icy.reports.util.MaterialCompat;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfirmGUI implements InventoryHolder {

    public static final int SIZE = 27;

    private final String reportId;
    private final Inventory inventory;
    private final int cancelSlot;
    private final int confirmSlot;
    private final int originPage;

    public ConfirmGUI(ReportsPlugin plugin, String reportId, int originPage) {
        this.reportId = reportId;
        this.originPage = originPage;
        ConfigManager cfg = plugin.getConfigManager();
        this.cancelSlot = cfg.getCancelSlot();
        this.confirmSlot = cfg.getConfirmSlot();

        this.inventory = Bukkit.createInventory(this, SIZE, cfg.getConfirmGuiTitle());

        ItemStack pane = MaterialCompat.grayGlassPane();
        ItemMeta paneMeta = pane.getItemMeta();
        if (paneMeta != null) {
            paneMeta.setDisplayName(" ");
            pane.setItemMeta(paneMeta);
        }
        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, pane);
        }

        ItemStack cancel = cfg.getCancelItem();
        ItemMeta cancelMeta = cancel.getItemMeta();
        if (cancelMeta != null) {
            cancelMeta.setDisplayName(cfg.getCancelName());
            cancelMeta.setLore(cfg.getCancelLore());
            cancel.setItemMeta(cancelMeta);
        }
        inventory.setItem(cancelSlot, cancel);

        ItemStack confirm = cfg.getConfirmItem();
        ItemMeta confirmMeta = confirm.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.setDisplayName(cfg.getConfirmName());
            confirmMeta.setLore(cfg.getConfirmLore());
            confirm.setItemMeta(confirmMeta);
        }
        inventory.setItem(confirmSlot, confirm);
    }

    public String getReportId() {
        return reportId;
    }

    public int getOriginPage() {
        return originPage;
    }

    public int getCancelSlot() {
        return cancelSlot;
    }

    public int getConfirmSlot() {
        return confirmSlot;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
