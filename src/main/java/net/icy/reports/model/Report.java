package net.icy.reports.model;

public class Report {

    private String id;
    private String reportedUuid;
    private String reportedName;
    private String reporterName;
    private String reason;
    private String time;
    private String date;
    private String server;

    public Report() {
    }

    public Report(String id, String reportedUuid, String reportedName, String reporterName,
                   String reason, String time, String date, String server) {
        this.id = id;
        this.reportedUuid = reportedUuid;
        this.reportedName = reportedName;
        this.reporterName = reporterName;
        this.reason = reason;
        this.time = time;
        this.date = date;
        this.server = server;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getReportedUuid() {
        return reportedUuid;
    }

    public void setReportedUuid(String reportedUuid) {
        this.reportedUuid = reportedUuid;
    }

    public String getReportedName() {
        return reportedName;
    }

    public void setReportedName(String reportedName) {
        this.reportedName = reportedName;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getServer() {
        return server;
    }

    public void setServer(String server) {
        this.server = server;
    }
}
