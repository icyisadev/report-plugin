package net.icy.reports.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySqlStorageProvider extends SqlStorageProvider {

    private final String address;
    private final String database;
    private final String username;
    private final String password;

    public MySqlStorageProvider(String address, String database, String username, String password) {
        this.address = address;
        this.database = database;
        this.username = username;
        this.password = password;
    }

    @Override
    protected Connection openConnection() throws SQLException {
        String host = address;
        String port = "3306";
        if (address.contains(":")) {
            String[] split = address.split(":", 2);
            host = split[0];
            port = split[1];
        }
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database +
                "?useSSL=false&autoReconnect=true&characterEncoding=utf8";
        return DriverManager.getConnection(url, username, password);
    }

    @Override
    protected String getUpsertSql() {
        return "REPLACE INTO reports (id, uuid, username, reported, reason, time_val, date_val, server) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    }
}
