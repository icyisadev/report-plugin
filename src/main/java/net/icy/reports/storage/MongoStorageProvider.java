package net.icy.reports.storage;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import net.icy.reports.model.Report;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;

public class MongoStorageProvider implements StorageProvider {

    private final String address;
    private final String database;
    private final String username;
    private final String password;

    private MongoClient client;
    private MongoCollection<Document> collection;

    public MongoStorageProvider(String address, String database, String username, String password) {
        this.address = address;
        this.database = database;
        this.username = username;
        this.password = password;
    }

    @Override
    public void init() throws Exception {
        String uri;
        if (username != null && !username.isEmpty()) {
            uri = "mongodb://" + username + ":" + password + "@" + address + "/" + database;
        } else {
            uri = "mongodb://" + address + "/" + database;
        }

        client = MongoClients.create(uri);
        MongoDatabase db = client.getDatabase(database);
        collection = db.getCollection("reports");
    }

    @Override
    public void saveReport(Report r) {
        Document doc = new Document("_id", r.getId())
                .append("uuid", r.getReportedUuid())
                .append("username", r.getReportedName())
                .append("reported", r.getReporterName())
                .append("reason", r.getReason())
                .append("time_val", r.getTime())
                .append("date_val", r.getDate())
                .append("server", r.getServer())
                // preserved purely so documents sort back out in creation order on loadAll()
                .append("created_at", System.currentTimeMillis());

        Bson filter = eq("_id", r.getId());
        collection.replaceOne(filter, doc, new com.mongodb.client.model.ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteReport(String id) {
        collection.deleteOne(eq("_id", id));
    }

    @Override
    public List<Report> loadAll() {
        List<Report> list = new ArrayList<>();
        FindIterable<Document> results = collection.find().sort(ascending("created_at"));
        for (Document doc : results) {
            Report r = new Report();
            r.setId(doc.getString("_id"));
            r.setReportedUuid(doc.getString("uuid"));
            r.setReportedName(doc.getString("username"));
            r.setReporterName(doc.getString("reported"));
            r.setReason(doc.getString("reason"));
            r.setTime(doc.getString("time_val"));
            r.setDate(doc.getString("date_val"));
            r.setServer(doc.getString("server"));
            list.add(r);
        }
        return list;
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }
}
