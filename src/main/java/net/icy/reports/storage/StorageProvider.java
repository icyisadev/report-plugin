package net.icy.reports.storage;

import net.icy.reports.model.Report;

import java.util.List;

public interface StorageProvider {

    /**
     * Prepares the backend (opens connections, creates files/tables as needed).
     */
    void init() throws Exception;

    void saveReport(Report report) throws Exception;

    void deleteReport(String id) throws Exception;

    List<Report> loadAll() throws Exception;

    void close();
}
