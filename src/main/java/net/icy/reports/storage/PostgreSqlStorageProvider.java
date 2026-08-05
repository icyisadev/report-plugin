package net.icy.reports.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgreSqlStorageProvider extends SqlStorageProvider {

    private final String address;
    private final String database;
    private final String username;
    private final String password;

    public PostgreSqlStorageProvider(String address, String database, String username, String password) {
        this.address = address;
        this.database = database;
        this.username = username;
        this.password = password;
    }

    @Override
    protected Connection openConnection() throws SQLException {
        String host = address;
        String port = "5432";
        if (address.contains(":")) {
            String[] split = address.split(":", 2);
            host = split[0];
            port = split[1];
        }
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + database;
        return DriverManager.getConnection(url, username, password);
    }

    @Override
    protected String getUpsertSql() {
        // Postgres has no MERGE/REPLACE INTO - use the standard upsert idiom instead.
        return "INSERT INTO reports (id, uuid, username, reported, reason, time_val, date_val, server) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (id) DO UPDATE SET " +
                "uuid = EXCLUDED.uuid, username = EXCLUDED.username, reported = EXCLUDED.reported, " +
                "reason = EXCLUDED.reason, time_val = EXCLUDED.time_val, date_val = EXCLUDED.date_val, " +
                "server = EXCLUDED.server";
    }
}
