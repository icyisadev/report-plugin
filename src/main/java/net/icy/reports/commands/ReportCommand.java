package net.icy.reports.commands;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.model.Report;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReportCommand implements CommandExecutor {

    private final ReportsPlugin plugin;

    public ReportCommand(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("console-only"));
            return true;
        }

        Player player = (Player) sender;

        if (args.length < 2) {
            player.sendMessage(plugin.getConfigManager().getMessage("usage-report"));
            return true;
        }

        String targetName = args[0];
        StringBuilder reasonBuilder = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            if (i > 1) {
                reasonBuilder.append(' ');
            }
            reasonBuilder.append(args[i]);
        }
        String reason = reasonBuilder.toString();

        if (targetName.equalsIgnoreCase(player.getName())) {
            player.sendMessage(plugin.getConfigManager().getMessage("cannot-report-self"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return true;
        }

        if (plugin.getReportManager().isOnCooldown(player.getUniqueId())) {
            long remaining = plugin.getReportManager().getRemainingCooldownSeconds(player.getUniqueId());
            player.sendMessage(plugin.getConfigManager().getMessage("cooldown")
                    .replace("<time>", formatSeconds(remaining)));
            return true;
        }

        Report report = plugin.getReportManager().createReport(
                player.getUniqueId(), player.getName(),
                target.getUniqueId(), target.getName(),
                reason
        );

        player.sendMessage(plugin.getConfigManager().getMessage("report-success")
                .replace("<player>", target.getName())
                .replace("<reason>", reason));

        String broadcast = plugin.getConfigManager().getMessage("report-broadcast")
                .replace("<reporter>", player.getName())
                .replace("<player>", target.getName())
                .replace("<reason>", reason);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("reports.admin")) {
                online.sendMessage(broadcast);
            }
        }

        plugin.getDiscordManager().announceReport(report);

        return true;
    }

    private String formatSeconds(long seconds) {
        long minutes = seconds / 60;
        long secs = seconds % 60;
        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        }
        return secs + "s";
    }
}
