package net.icy.reports.storage;

import net.icy.reports.model.Report;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores each report as a Redis hash under "reports:hash:{id}", and keeps a Redis list
 * "reports:order" of ids to preserve creation order (Redis hashes/sets alone don't guarantee
 * ordering, and slot order matters for the GUI).
 */
public class RedisStorageProvider implements StorageProvider {

    private static final String ORDER_KEY = "reports:order";
    private static final String HASH_PREFIX = "reports:hash:";

    private final String address;
    private final String password;

    private JedisPool pool;

    public RedisStorageProvider(String address, String password) {
        this.address = address;
        this.password = password;
    }

    @Override
    public void init() {
        String host = address;
        int port = 6379;
        if (address.contains(":")) {
            String[] split = address.split(":", 2);
            host = split[0];
            port = Integer.parseInt(split[1]);
        }

        JedisPoolConfig config = new JedisPoolConfig();
        if (password != null && !password.isEmpty()) {
            pool = new JedisPool(config, host, port, 2000, password);
        } else {
            pool = new JedisPool(config, host, port, 2000);
        }
    }

    @Override
    public void saveReport(Report r) {
        try (Jedis jedis = pool.getResource()) {
            Map<String, String> fields = new HashMap<>();
            fields.put("uuid", nullToEmpty(r.getReportedUuid()));
            fields.put("username", nullToEmpty(r.getReportedName()));
            fields.put("reported", nullToEmpty(r.getReporterName()));
            fields.put("reason", nullToEmpty(r.getReason()));
            fields.put("time_val", nullToEmpty(r.getTime()));
            fields.put("date_val", nullToEmpty(r.getDate()));
            fields.put("server", nullToEmpty(r.getServer()));

            jedis.hset(HASH_PREFIX + r.getId(), fields);
            jedis.rpush(ORDER_KEY, r.getId());
        }
    }

    @Override
    public void deleteReport(String id) {
        try (Jedis jedis = pool.getResource()) {
            jedis.del(HASH_PREFIX + id);
            jedis.lrem(ORDER_KEY, 0, id);
        }
    }

    @Override
    public List<Report> loadAll() {
        List<Report> list = new ArrayList<>();
        try (Jedis jedis = pool.getResource()) {
            List<String> ids = jedis.lrange(ORDER_KEY, 0, -1);
            for (String id : ids) {
                Map<String, String> fields = jedis.hgetAll(HASH_PREFIX + id);
                if (fields.isEmpty()) {
                    continue; // stale index entry (e.g. a crash between hset and rpush)
                }
                Report r = new Report();
                r.setId(id);
                r.setReportedUuid(fields.get("uuid"));
                r.setReportedName(fields.get("username"));
                r.setReporterName(fields.get("reported"));
                r.setReason(fields.get("reason"));
                r.setTime(fields.get("time_val"));
                r.setDate(fields.get("date_val"));
                r.setServer(fields.get("server"));
                list.add(r);
            }
        }
        return list;
    }

    @Override
    public void close() {
        if (pool != null) {
            pool.close();
        }
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
