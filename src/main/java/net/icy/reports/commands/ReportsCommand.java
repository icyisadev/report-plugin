package net.icy.reports.commands;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.gui.ReportsGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReportsCommand implements CommandExecutor {

    private final ReportsPlugin plugin;

    public ReportsCommand(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            return handleReload(sender);
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("console-only"));
            return true;
        }

        Player player = (Player) sender;

        // Permission check. Because reports.admin defaults to "op" in plugin.yml, operators
        // are granted access automatically through Bukkit's own permission system, while
        // server owners can still explicitly grant/deny it per-player via a permissions plugin.
        if (!player.hasPermission("reports.admin")) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        player.openInventory(new ReportsGUI(plugin, 0).getInventory());
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.isOp() && !sender.hasPermission("reports.reload")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        plugin.getConfigManager().reload();
        plugin.getReportManager().init();
        plugin.restartNetworkSyncTask();
        sender.sendMessage(plugin.getConfigManager().getMessage("reload-success"));
        return true;
    }
}
