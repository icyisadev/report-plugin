package net.icy.reports.listeners;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.gui.ConfirmGUI;
import net.icy.reports.gui.ReportsGUI;
import net.icy.reports.model.Report;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public class InventoryListener implements Listener {

    private final ReportsPlugin plugin;

    public InventoryListener(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();

        if (holder instanceof ReportsGUI) {
            // Cancel unconditionally first - this is what prevents item duping/removal,
            // regardless of which slot (including the player's own inventory) was clicked.
            event.setCancelled(true);
            handleReportsGuiClick(event, (ReportsGUI) holder);
            return;
        }

        if (holder instanceof ConfirmGUI) {
            event.setCancelled(true);
            handleConfirmGuiClick(event, (ConfirmGUI) holder);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof ReportsGUI || holder instanceof ConfirmGUI) {
            event.setCancelled(true);
        }
    }

    private void handleReportsGuiClick(InventoryClickEvent event, ReportsGUI gui) {
        // Only react to clicks inside the top inventory (the GUI itself), not the player's own inventory.
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        Player player = (Player) event.getWhoClicked();

        if (slot == ReportsGUI.GO_BACK_SLOT) {
            if (gui.hasPreviousPage()) {
                player.openInventory(new ReportsGUI(plugin, gui.getPage() - 1).getInventory());
            }
            return;
        }

        if (slot == ReportsGUI.NEXT_PAGE_SLOT) {
            if (gui.hasNextPage()) {
                player.openInventory(new ReportsGUI(plugin, gui.getPage() + 1).getInventory());
            }
            return;
        }

        if (slot == ReportsGUI.INFO_SLOT) {
            return; // purely informational, no action
        }

        String reportId = gui.getReportIdAt(slot);
        if (reportId == null) {
            return; // empty or decorative slot
        }

        Report report = plugin.getReportManager().getReport(reportId);
        if (report == null) {
            return;
        }

        ClickType click = event.getClick();

        if (click == ClickType.LEFT) {
            teleportToReported(player, report);
            player.closeInventory();
        } else if (click == ClickType.RIGHT) {
            player.openInventory(new ConfirmGUI(plugin, reportId, gui.getPage()).getInventory());
        }
    }

    private void teleportToReported(Player staff, Report report) {
        Player target = report.getReportedUuid() != null && !report.getReportedUuid().isEmpty()
                ? Bukkit.getPlayer(java.util.UUID.fromString(report.getReportedUuid()))
                : Bukkit.getPlayerExact(report.getReportedName());

        if (target == null) {
            staff.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return;
        }

        Location location = target.getLocation();
        staff.teleport(location);
        staff.sendMessage(plugin.getConfigManager().getMessage("teleporting")
                .replace("<player>", report.getReportedName()));
    }

    private void handleConfirmGuiClick(InventoryClickEvent event, ConfirmGUI gui) {
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        Player player = (Player) event.getWhoClicked();

        if (slot == gui.getConfirmSlot()) {
            plugin.getReportManager().deleteReport(gui.getReportId());
            player.sendMessage(plugin.getConfigManager().getMessage("report-deleted"));
            player.openInventory(new ReportsGUI(plugin, gui.getOriginPage()).getInventory());
        } else if (slot == gui.getCancelSlot()) {
            player.sendMessage(plugin.getConfigManager().getMessage("report-deletion-cancelled"));
            player.openInventory(new ReportsGUI(plugin, gui.getOriginPage()).getInventory());
        }
        // any other slot in the confirm GUI does nothing (already cancelled above)
    }
}
