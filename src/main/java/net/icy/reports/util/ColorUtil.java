package net.icy.reports.util;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates both legacy '&' colour codes and hex codes in the form &#RRGGBB.
 * <p>
 * Hex codes are converted to the vanilla §x§R§R§G§G§B§B sequence, which is the format
 * the client has understood since 1.16. On servers/clients older than 1.16 this sequence
 * simply won't render as a colour (no crash, just no effect) - see the note in pom.xml
 * about version support.
 */
public final class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private ColorUtil() {
    }

    public static String color(String message) {
        if (message == null) {
            return "";
        }

        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hex.toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(buffer, replacement.toString());
        }
        matcher.appendTail(buffer);

        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public static List<String> color(List<String> messages) {
        List<String> result = new ArrayList<>();
        if (messages == null) {
            return result;
        }
        for (String s : messages) {
            result.add(color(s));
        }
        return result;
    }
}
