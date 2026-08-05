package net.icy.reports.storage;

import net.icy.reports.model.Report;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared JDBC logic for the SQL-backed storage providers (MySQL, PostgreSQL). Subclasses only
 * need to provide a JDBC {@link Connection} and their dialect's upsert statement, since MySQL
 * (REPLACE INTO) and PostgreSQL (INSERT ... ON CONFLICT) don't share upsert syntax.
 */
public abstract class SqlStorageProvider implements StorageProvider {

    protected Connection connection;

    protected abstract Connection openConnection() throws SQLException;

    /**
     * @return this dialect's "insert or replace" statement, with placeholders in the exact
     * order: id, uuid, username, reported, reason, time_val, date_val, server.
     */
    protected abstract String getUpsertSql();

    @Override
    public void init() throws Exception {
        connection = openConnection();
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS reports (" +
                            "id VARCHAR(16) PRIMARY KEY," +
                            "uuid VARCHAR(64)," +
                            "username VARCHAR(32)," +
                            "reported VARCHAR(32)," +
                            "reason VARCHAR(512)," +
                            "time_val VARCHAR(32)," +
                            "date_val VARCHAR(32)," +
                            "server VARCHAR(64)" +
                            ")"
            );
        }
    }

    @Override
    public synchronized void saveReport(Report r) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement(getUpsertSql())) {
            ps.setString(1, r.getId());
            ps.setString(2, r.getReportedUuid());
            ps.setString(3, r.getReportedName());
            ps.setString(4, r.getReporterName());
            ps.setString(5, r.getReason());
            ps.setString(6, r.getTime());
            ps.setString(7, r.getDate());
            ps.setString(8, r.getServer());
            ps.executeUpdate();
        }
    }

    @Override
    public synchronized void deleteReport(String id) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM reports WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public synchronized List<Report> loadAll() throws Exception {
        List<Report> list = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM reports")) {
            while (rs.next()) {
                Report r = new Report();
                r.setId(rs.getString("id"));
                r.setReportedUuid(rs.getString("uuid"));
                r.setReportedName(rs.getString("username"));
                r.setReporterName(rs.getString("reported"));
                r.setReason(rs.getString("reason"));
                r.setTime(rs.getString("time_val"));
                r.setDate(rs.getString("date_val"));
                r.setServer(rs.getString("server"));
                list.add(r);
            }
        }
        return list;
    }

    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
