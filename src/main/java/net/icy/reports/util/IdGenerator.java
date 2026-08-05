package net.icy.reports.util;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class IdGenerator {

    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private IdGenerator() {
    }

    /**
     * Generates an id in the form "id-XXXXXX" where X is 4-6 alphanumeric characters,
     * guaranteed not to collide with any id already present in {@code existingIds}.
     */
    public static String generate(Set<String> existingIds) {
        String id;
        do {
            int length = 4 + ThreadLocalRandom.current().nextInt(3); // 4,5 or 6
            StringBuilder sb = new StringBuilder("id-");
            for (int i = 0; i < length; i++) {
                sb.append(CHARS.charAt(ThreadLocalRandom.current().nextInt(CHARS.length())));
            }
            id = sb.toString();
        } while (existingIds.contains(id));
        return id;
    }
}
