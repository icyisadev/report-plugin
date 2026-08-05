package net.icy.reports;

import net.icy.reports.commands.ReportCommand;
import net.icy.reports.commands.ReportsCommand;
import net.icy.reports.discord.DiscordManager;
import net.icy.reports.listeners.InventoryListener;
import net.icy.reports.manager.ConfigManager;
import net.icy.reports.manager.ReportManager;
import net.icy.reports.util.ColorUtil;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class ReportsPlugin extends JavaPlugin {

    private static final String[] BANNER = {
            "__________                             __          ",
            "\\______   \\ ____ ______   ____________/  |_  ______",
            " |       _// __ \\\\____ \\ /  _ \\_  __ \\   __\\/  ___/",
            " |    |   \\  ___/|  |_> >  <_> )  | \\/|  |  \\___ \\ ",
            " |____|_  /\\___  >   __/ \\____/|__|   |__| /____  >",
            "        \\/     \\/|__|                           \\/ "
    };

    private ConfigManager configManager;
    private ReportManager reportManager;
    private DiscordManager discordManager;
    private org.bukkit.scheduler.BukkitTask syncTask;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.reportManager = new ReportManager(this);
        this.reportManager.init();
        startNetworkSyncTask();

        this.discordManager = new DiscordManager(this);
        this.discordManager.start();

        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);

        PluginCommand reportCmd = getCommand("report");
        if (reportCmd != null) {
            reportCmd.setExecutor(new ReportCommand(this));
        }

        PluginCommand reportsCmd = getCommand("reports");
        if (reportsCmd != null) {
            reportsCmd.setExecutor(new ReportsCommand(this));
        }

        printBanner();
        getServer().getConsoleSender().sendMessage("Plugin enabled");
        getServer().getConsoleSender().sendMessage(ColorUtil.color("&bPlugin coded by Icy | Version: 1.0"));
    }

    @Override
    public void onDisable() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
        if (discordManager != null) {
            discordManager.stop();
        }
        if (reportManager != null) {
            reportManager.shutdown();
        }
        getServer().getConsoleSender().sendMessage("Plugin disabled");
    }

    /**
     * When storage is one of the shared/network backends (mysql, postgresql, mongodb, redis),
     * periodically re-reads the whole report list from that backend so reports and deletions
     * made on OTHER servers in the network show up here too. No-op for local yaml storage,
     * since there's nothing external to sync from.
     */
    private void startNetworkSyncTask() {
        if (!reportManager.isNetworked()) {
            return;
        }
        long intervalTicks = Math.max(1, configManager.getSyncIntervalSeconds()) * 20L;
        // Runs async since it only touches the storage backend/JDBC driver, never Bukkit API.
        syncTask = getServer().getScheduler().runTaskTimerAsynchronously(
                this, reportManager::refreshFromStorage, intervalTicks, intervalTicks);
    }

    /**
     * Cancels and restarts the network sync task - called after /reports reload since the
     * storage method (and therefore whether syncing is even needed) may have changed.
     */
    public void restartNetworkSyncTask() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
        startNetworkSyncTask();
    }

    private void printBanner() {
        for (String line : BANNER) {
            getServer().getConsoleSender().sendMessage(ColorUtil.color("&b" + line));
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ReportManager getReportManager() {
        return reportManager;
    }

    public DiscordManager getDiscordManager() {
        return discordManager;
    }
}
