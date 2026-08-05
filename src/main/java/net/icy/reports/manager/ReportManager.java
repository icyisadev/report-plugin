package net.icy.reports.manager;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.model.Report;
import net.icy.reports.storage.MongoStorageProvider;
import net.icy.reports.storage.MySqlStorageProvider;
import net.icy.reports.storage.PostgreSqlStorageProvider;
import net.icy.reports.storage.RedisStorageProvider;
import net.icy.reports.storage.StorageProvider;
import net.icy.reports.storage.YamlStorageProvider;
import net.icy.reports.util.IdGenerator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ReportManager {

    private final ReportsPlugin plugin;

    /**
     * Insertion-ordered id -> report map. Using a map (instead of scanning a list) makes
     * lookups/creates/deletes O(1) rather than O(n) - the only O(n) operation left is
     * producing an ordered snapshot for the GUI, which only happens when a GUI is actually
     * opened, not on every report/lookup call.
     */
    private final Map<String, Report> reportsById = new LinkedHashMap<>();
    private final Object reportsLock = new Object();

    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    private StorageProvider storage;

    /** True for any backend that's actually shared across a network (i.e. not local yaml). */
    private boolean networked = false;

    public ReportManager(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    public void init() {
        String method = plugin.getConfigManager().getStorageMethod().toLowerCase();
        networked = false;

        switch (method) {
            case "yaml":
            case "yaml-combined":
                storage = new YamlStorageProvider(plugin);
                break;
            case "mysql":
                storage = new MySqlStorageProvider(
                        plugin.getConfigManager().getDataAddress(),
                        plugin.getConfigManager().getDataDatabase(),
                        plugin.getConfigManager().getDataUsername(),
                        plugin.getConfigManager().getDataPassword()
                );
                networked = true;
                break;
            case "postgresql":
            case "postgres":
                storage = new PostgreSqlStorageProvider(
                        plugin.getConfigManager().getDataAddress(),
                        plugin.getConfigManager().getDataDatabase(),
                        plugin.getConfigManager().getDataUsername(),
                        plugin.getConfigManager().getDataPassword()
                );
                networked = true;
                break;
            case "mongodb":
            case "mongo":
                storage = new MongoStorageProvider(
                        plugin.getConfigManager().getDataAddress(),
                        plugin.getConfigManager().getDataDatabase(),
                        plugin.getConfigManager().getDataUsername(),
                        plugin.getConfigManager().getDataPassword()
                );
                networked = true;
                break;
            case "redis":
            case "redisdb":
                storage = new RedisStorageProvider(
                        plugin.getConfigManager().getDataAddress(),
                        plugin.getConfigManager().getDataPassword()
                );
                networked = true;
                break;
            default:
                plugin.getLogger().warning("Storage method '" + method + "' is not recognised " +
                        "(supported: yaml, mysql, postgresql, mongodb, redis). Falling back to 'yaml'.");
                storage = new YamlStorageProvider(plugin);
                break;
        }

        try {
            storage.init();
            loadInto(storage.loadAll());
            plugin.getLogger().info("Loaded " + reportsById.size() + " report(s) using storage method '" + method + "'.");
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to initialise storage backend '" + method + "': " + e.getMessage());
            plugin.getLogger().severe("Falling back to YAML storage so the plugin can still function.");
            storage = new YamlStorageProvider(plugin);
            try {
                storage.init();
                loadInto(storage.loadAll());
            } catch (Exception fatal) {
                plugin.getLogger().severe("YAML fallback also failed: " + fatal.getMessage());
            }
        }
    }

    private void loadInto(List<Report> loaded) {
        synchronized (reportsLock) {
            reportsById.clear();
            for (Report r : loaded) {
                reportsById.put(r.getId(), r);
            }
        }
    }

    /** Whether the active storage backend is shared across a network (anything but yaml). */
    public boolean isNetworked() {
        return networked;
    }

    /**
     * Re-reads every report from the storage backend, replacing the in-memory cache.
     * Used by the periodic network-sync task so reports/deletions made by OTHER servers
     * sharing the same backend eventually show up here too. Safe to call from any thread -
     * it only touches the storage backend and a synchronized map, no Bukkit API calls.
     */
    public void refreshFromStorage() {
        try {
            loadInto(storage.loadAll());
        } catch (Exception e) {
            plugin.getLogger().warning("Network sync: failed to refresh reports from storage: " + e.getMessage());
        }
    }

    public void shutdown() {
        if (storage != null) {
            storage.close();
        }
    }

    /**
     * @return true if the report was created, false if the player is still on cooldown.
     */
    public boolean isOnCooldown(UUID uuid) {
        Long expiry = cooldowns.get(uuid);
        return expiry != null && expiry > System.currentTimeMillis();
    }

    public long getRemainingCooldownSeconds(UUID uuid) {
        Long expiry = cooldowns.get(uuid);
        if (expiry == null) {
            return 0;
        }
        long remaining = (expiry - System.currentTimeMillis()) / 1000L;
        return Math.max(0, remaining);
    }

    public Report createReport(UUID reporterUuid, String reporterName, UUID reportedUuid,
                                String reportedName, String reason) {
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
        SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy");
        Date now = new Date();

        Report report;
        synchronized (reportsLock) {
            // O(1) membership check against the live key set instead of rebuilding one from a list.
            String id = IdGenerator.generate(reportsById.keySet());

            report = new Report(
                    id,
                    reportedUuid != null ? reportedUuid.toString() : "",
                    reportedName,
                    reporterName,
                    reason,
                    timeFormat.format(now),
                    dateFormat.format(now),
                    plugin.getConfigManager().getServerName()
            );

            reportsById.put(id, report);
        }

        try {
            storage.saveReport(report);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to persist report " + report.getId() + ": " + e.getMessage());
        }

        long cooldownMillis = plugin.getConfigManager().getCooldownSeconds() * 1000L;
        cooldowns.put(reporterUuid, System.currentTimeMillis() + cooldownMillis);

        return report;
    }

    public void deleteReport(String id) {
        synchronized (reportsLock) {
            reportsById.remove(id);
        }
        try {
            storage.deleteReport(id);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to delete report " + id + ": " + e.getMessage());
        }
    }

    /**
     * Returns a snapshot list of all currently held reports, in insertion order. Order is
     * what makes "reports shift back a slot when one is deleted" work for free in the GUI
     * renderer - it just re-renders this list sequentially into slots 0..N.
     * <p>
     * This is the one O(n) operation in this class, and it only runs when a GUI is actually
     * being built (i.e. on demand), not on every report create/delete/lookup.
     */
    public List<Report> getReports() {
        synchronized (reportsLock) {
            return new ArrayList<>(reportsById.values());
        }
    }

    public Report getReport(String id) {
        synchronized (reportsLock) {
            return reportsById.get(id);
        }
    }
}
