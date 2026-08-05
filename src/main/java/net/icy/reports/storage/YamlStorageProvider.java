package net.icy.reports.storage;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.model.Report;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class YamlStorageProvider implements StorageProvider {

    private final ReportsPlugin plugin;
    private File file;
    private YamlConfiguration yaml;

    public YamlStorageProvider(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void init() throws Exception {
        file = new File(plugin.getDataFolder(), "reports.yml");
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            plugin.saveResource("reports.yml", false);
        }
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    @Override
    public synchronized void saveReport(Report r) throws Exception {
        String path = r.getId();
        yaml.set(path + ".username", r.getReportedName());
        yaml.set(path + ".reported", r.getReporterName());
        yaml.set(path + ".reason", r.getReason());
        yaml.set(path + ".time", r.getTime() + " & " + r.getDate());
        yaml.set(path + ".uuid", r.getReportedUuid());
        yaml.set(path + ".server", r.getServer());
        save();
    }

    @Override
    public synchronized void deleteReport(String id) throws Exception {
        yaml.set(id, null);
        save();
    }

    @Override
    public synchronized List<Report> loadAll() throws Exception {
        List<Report> list = new ArrayList<>();
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            Report r = new Report();
            r.setId(key);
            r.setReportedName(section.getString("username"));
            r.setReporterName(section.getString("reported"));
            r.setReason(section.getString("reason"));
            r.setReportedUuid(section.getString("uuid", ""));
            r.setServer(section.getString("server", ""));

            String combined = section.getString("time", " & ");
            String[] parts = combined.split(" & ", 2);
            r.setTime(parts.length > 0 ? parts[0] : "");
            r.setDate(parts.length > 1 ? parts[1] : "");

            list.add(r);
        }
        return list;
    }

    private void save() throws IOException {
        yaml.save(file);
    }

    @Override
    public void close() {
        try {
            save();
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save reports.yml on close: " + e.getMessage());
        }
    }
}
