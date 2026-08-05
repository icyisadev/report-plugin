package net.icy.reports.discord;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.icy.reports.ReportsPlugin;
import net.icy.reports.model.Report;
import org.bukkit.ChatColor;

/**
 * Handles the optional Discord bot integration described in config.yml.
 * <p>
 * NOTE: the spec only asks for the bot to log in, report its connection status to console,
 * and identify the channel where users "type the link command" - it doesn't specify what that
 * link command should actually do once received. {@link #onMessageReceived} below is wired up
 * and ready to use, but the actual linking logic (e.g. matching a Discord user to an in-game
 * account) is left as a clearly marked extension point since it wasn't specified further.
 */
public class DiscordManager extends ListenerAdapter {

    private final ReportsPlugin plugin;
    private JDA jda;

    public DiscordManager(ReportsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfigManager().isDiscordEnabled()) {
            return;
        }

        String token = plugin.getConfigManager().getBotToken();
        if (token == null || token.trim().isEmpty()) {
            plugin.getLogger().info(ChatColor.stripColor(net.icy.reports.util.ColorUtil.color(
                    "Discord Integration: &cbroken")) + " (no bot-token configured)");
            return;
        }

        try {
            jda = JDABuilder.createDefault(token)
                    .addEventListeners(this)
                    .build();
            jda.awaitReady();

            plugin.getServer().getConsoleSender().sendMessage(net.icy.reports.util.ColorUtil.color(
                    "Discord Integration: &aconnected"));
            plugin.getServer().getConsoleSender().sendMessage(net.icy.reports.util.ColorUtil.color(
                    "&fHello &b" + plugin.getConfigManager().getBotName() + "&f!"));
        } catch (Exception e) {
            plugin.getServer().getConsoleSender().sendMessage(net.icy.reports.util.ColorUtil.color(
                    "Discord Integration: &cbroken"));
            plugin.getLogger().warning("Discord login failed: " + e.getMessage());
            jda = null;
        }
    }

    public void stop() {
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }

        String channelId = plugin.getConfigManager().getChannelId();
        if (channelId == null || channelId.isEmpty()) {
            return;
        }

        if (!event.getChannel().getId().equals(channelId)) {
            return;
        }

        // --- Extension point ---
        // This is where an account-linking command (e.g. "!link <ign>") would be parsed and
        // handled. Left unimplemented since the exact linking behaviour wasn't specified.
    }

    /**
     * Optional bonus: forwards a summary of a newly created report to the configured Discord
     * channel, if integration is enabled and connected. Safe no-op otherwise.
     */
    public void announceReport(Report report) {
        if (jda == null) {
            return;
        }
        String channelId = plugin.getConfigManager().getChannelId();
        if (channelId == null || channelId.isEmpty()) {
            return;
        }
        MessageChannel channel = jda.getChannelById(MessageChannel.class, channelId);
        if (channel == null) {
            return;
        }
        channel.sendMessage("New report [" + report.getId() + "]: " + report.getReportedName() +
                " reported by " + report.getReporterName() + " - " + report.getReason()).queue();
    }
}
