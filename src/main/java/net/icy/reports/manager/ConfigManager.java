package net.icy.reports.manager;

import net.icy.reports.ReportsPlugin;
import net.icy.reports.util.ColorUtil;
import net.icy.reports.util.MaterialCompat;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads config.yml, staffgui.yml and confirmgui.yml from the plugin's data folder
 * (copying the bundled defaults on first run) and exposes convenient accessors.
 * Whatever is present on disk always takes priority - reload() simply re-reads the files.
 * <p>
 * PERFORMANCE NOTE: colour translation (hex regex + legacy '&' codes) and material lookups
 * are done ONCE here, at load()/reload() time, and cached. Every other part of the plugin
 * (commands fired every few seconds, GUIs opened repeatedly) reads the pre-computed cache
 * instead of re-running ChatColor/regex work on the hot path.
 */
public class ConfigManager {

    private final ReportsPlugin plugin;

    private YamlConfiguration config;
    private YamlConfiguration staffGui;
    private YamlConfiguration confirmGui;

    private File configFile;
    private File staffGuiFile;
    private File confirmGuiFile;

    // ---- precomputed/cached values ----
    private String cachedPrefix;
    private final Map<String, String> cachedMessages = new HashMap<>();

    private String cachedGuiTitleTemplate;
    private String cachedHeadNameTemplate;
    private List<String> cachedHeadLoreTemplate = Collections.emptyList();

    private String cachedGoBackName;
    private ItemStack cachedGoBackItem;
    private String cachedInfoName;
    private List<String> cachedInfoLore = Collections.emptyList();
    private ItemStack cachedInfoItem;
    private String cachedNextPageName;
    private ItemStack cachedNextPageItem;

    private String cachedConfirmGuiTitle;
    private int cachedCancelSlot;
    private String cachedCancelName;
    private List<String> cachedCancelLore = Collections.emptyList();
    private ItemStack cachedCancelItem;
    private int cachedConfirmSlot;
    private String cachedConfirmName;
    private List<String> cachedConfirmLore = Collections.emptyList();
    private ItemStack cachedConfirmItem;

    public ConfigManager(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.getDataFolder().mkdirs();

        configFile = new File(plugin.getDataFolder(), "config.yml");
        staffGuiFile = new File(plugin.getDataFolder(), "staffgui.yml");
        confirmGuiFile = new File(plugin.getDataFolder(), "confirmgui.yml");

        copyDefaultIfMissing("config.yml", configFile);
        copyDefaultIfMissing("staffgui.yml", staffGuiFile);
        copyDefaultIfMissing("confirmgui.yml", confirmGuiFile);

        config = YamlConfiguration.loadConfiguration(configFile);
        staffGui = YamlConfiguration.loadConfiguration(staffGuiFile);
        confirmGui = YamlConfiguration.loadConfiguration(confirmGuiFile);

        rebuildCache();
    }

    public void reload() {
        load();
    }

    private void copyDefaultIfMissing(String resourceName, File target) {
        if (!target.exists()) {
            plugin.saveResource(resourceName, false);
        }
    }

    /**
     * Runs all colour translation / material resolution once, right after the yaml files are
     * (re)read, so the hot path (commands, GUI opens) never has to repeat that work.
     */
    private void rebuildCache() {
        cachedPrefix = ColorUtil.color(config.getString("prefix", "&b&lREPORTS &8| "));

        cachedMessages.clear();
        if (config.isConfigurationSection("messages")) {
            for (String key : config.getConfigurationSection("messages").getKeys(false)) {
                String raw = config.getString("messages." + key, "");
                cachedMessages.put(key, ColorUtil.color(cachedPrefix + raw));
            }
        }

        cachedGuiTitleTemplate = ColorUtil.color(staffGui.getString("gui-title", "&8Reports GUI: <number>"));
        cachedHeadNameTemplate = ColorUtil.color(staffGui.getString("head-name", "&e<username>"));
        cachedHeadLoreTemplate = ColorUtil.color(staffGui.getStringList("head-lore"));

        cachedGoBackName = ColorUtil.color(staffGui.getString("go-back-name", "&cGo Back"));
        cachedGoBackItem = MaterialCompat.resolveConfigured(
                staffGui.getString("go-back-material", "WHITE_WOOL"), MaterialCompat.whiteWool());

        cachedInfoName = ColorUtil.color(staffGui.getString("info-name", "&bReports GUI"));
        cachedInfoLore = ColorUtil.color(staffGui.getStringList("info-lore"));
        cachedInfoItem = MaterialCompat.resolveConfigured(
                staffGui.getString("info-material", "BEACON"), MaterialCompat.beacon());

        cachedNextPageName = ColorUtil.color(staffGui.getString("next-page-name", "&aNext Page"));
        cachedNextPageItem = MaterialCompat.resolveConfigured(
                staffGui.getString("next-page-material", "WHITE_WOOL"), MaterialCompat.whiteWool());

        cachedConfirmGuiTitle = ColorUtil.color(confirmGui.getString("gui-title", "&8Confirm Deletion"));
        cachedCancelSlot = confirmGui.getInt("cancel-slot", 11);
        cachedCancelName = ColorUtil.color(confirmGui.getString("cancel-name", "&c&lCancel"));
        cachedCancelLore = ColorUtil.color(confirmGui.getStringList("cancel-lore"));
        cachedCancelItem = MaterialCompat.resolveConfigured(
                confirmGui.getString("cancel-material", "WHITE_WOOL"), MaterialCompat.whiteWool());

        cachedConfirmSlot = confirmGui.getInt("confirm-slot", 15);
        cachedConfirmName = ColorUtil.color(confirmGui.getString("confirm-name", "&a&lConfirm"));
        cachedConfirmLore = ColorUtil.color(confirmGui.getStringList("confirm-lore"));
        cachedConfirmItem = MaterialCompat.resolveConfigured(
                confirmGui.getString("confirm-material", "WHITE_WOOL"), MaterialCompat.whiteWool());
    }

    // ---------------- config.yml ----------------

    public YamlConfiguration getConfig() {
        return config;
    }

    public String getPrefix() {
        return cachedPrefix;
    }

    /**
     * Returns the pre-coloured, pre-prefixed message for the given key. Any &lt;placeholder&gt;
     * tokens are left intact for the caller to replace - colour translation has already run.
     */
    public String getMessage(String key) {
        return cachedMessages.getOrDefault(key, cachedPrefix);
    }

    public int getCooldownSeconds() {
        return config.getInt("report-cooldown-seconds", 300);
    }

    public boolean isDiscordEnabled() {
        return config.getBoolean("discord-integration", false);
    }

    public String getBotName() {
        return config.getString("bot-name", "Reports");
    }

    public String getBotToken() {
        return config.getString("bot-token", "");
    }

    public String getGuildId() {
        return config.getString("guild-id", "");
    }

    public String getChannelId() {
        return config.getString("channel", "");
    }

    public String getStorageMethod() {
        return config.getString("storage-method", "yaml");
    }

    public String getServerName() {
        return config.getString("server-name", "Server-1");
    }

    public int getSyncIntervalSeconds() {
        return config.getInt("sync-interval-seconds", 15);
    }

    public String getDataAddress() {
        return config.getString("data.address", "localhost");
    }

    public String getDataDatabase() {
        return config.getString("data.database", "reports");
    }

    public String getDataUsername() {
        return config.getString("data.username", "root");
    }

    public String getDataPassword() {
        return config.getString("data.password", "");
    }

    // ---------------- staffgui.yml ----------------

    /** Pre-coloured; still contains the literal "<number>" token to be replaced per GUI build. */
    public String getGuiTitleTemplate() {
        return cachedGuiTitleTemplate;
    }

    public String getHeadNameTemplate() {
        return cachedHeadNameTemplate;
    }

    public List<String> getHeadLoreTemplate() {
        return cachedHeadLoreTemplate;
    }

    public String getGoBackName() {
        return cachedGoBackName;
    }

    /** Returns a fresh clone each call - callers set per-item ItemMeta on it. */
    public ItemStack getGoBackItem() {
        return cachedGoBackItem.clone();
    }

    public String getInfoName() {
        return cachedInfoName;
    }

    public List<String> getInfoLoreTemplate() {
        return cachedInfoLore;
    }

    public ItemStack getInfoItem() {
        return cachedInfoItem.clone();
    }

    public String getNextPageName() {
        return cachedNextPageName;
    }

    public ItemStack getNextPageItem() {
        return cachedNextPageItem.clone();
    }

    // ---------------- confirmgui.yml ----------------

    public String getConfirmGuiTitle() {
        return cachedConfirmGuiTitle;
    }

    public int getCancelSlot() {
        return cachedCancelSlot;
    }

    public String getCancelName() {
        return cachedCancelName;
    }

    public List<String> getCancelLore() {
        return new ArrayList<>(cachedCancelLore);
    }

    /** Returns a fresh clone each call - callers set per-item ItemMeta on it. */
    public ItemStack getCancelItem() {
        return cachedCancelItem.clone();
    }

    public int getConfirmSlot() {
        return cachedConfirmSlot;
    }

    public String getConfirmName() {
        return cachedConfirmName;
    }

    public List<String> getConfirmLore() {
        return new ArrayList<>(cachedConfirmLore);
    }

    /** Returns a fresh clone each call - callers set per-item ItemMeta on it. */
    public ItemStack getConfirmItem() {
        return cachedConfirmItem.clone();
    }
}
