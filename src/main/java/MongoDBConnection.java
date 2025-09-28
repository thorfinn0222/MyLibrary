import com.mongodb.client.*;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;

public class MongoDBConnection {

    private static final String DB_URI = "mongodb://localhost:27017";
    private static final String DB_NAME = "Library";

    private final MongoDatabase database;

    private final MongoCollection<Document> booksCollection;
    private final MongoCollection<Document> usersCollection;
    private final MongoCollection<Document> transactionsCollection;

    public MongoDBConnection() {
        MongoClient mongoClient = MongoClients.create(DB_URI);
        this.database = mongoClient.getDatabase(DB_NAME);

        this.booksCollection = database.getCollection("Books");
        this.usersCollection = database.getCollection("Users");
        this.transactionsCollection = database.getCollection("Transactions");
    }

    // ---------------- BOOKS ----------------
    public void insertBook(String title, String author, String volume, int copies) {
        int bookID = getNextBookID(); // Auto-generate bookID
        Document book = new Document("bookID", bookID)
                .append("title", title)
                .append("author", author)
                .append("volume", volume)
                .append("copies", copies);

        booksCollection.insertOne(book);
    }

    public MongoCollection<Document> getBooksCollection() {
        return booksCollection;
    }

    // ---------------- USERS ----------------
    public void insertUser(String name, String userType, int limit) {
        int userID = getNextUserID(); // Auto-generate userID
        Document user = new Document("userID", userID)
                .append("name", name)
                .append("usertype", userType)
                .append("limit", limit);

        usersCollection.insertOne(user);
    }

    public MongoCollection<Document> getUsersCollection() {
        return usersCollection;
    }

    // ---------------- TRANSACTIONS ----------------
    public void insertTransaction(int userID, int bookID, String transStatus, String transDate, String transDateReturn) {
        int transID = getNextTransactionID(); // Auto-generate transaction ID
        Document trans = new Document("transID", transID)
                .append("userID", userID)
                .append("bookID", bookID)
                .append("transstatus", transStatus)
                .append("transdate", transDate)
                .append("transdatereturn", transDateReturn);

        transactionsCollection.insertOne(trans);
    }

    public MongoCollection<Document> getTransactionsCollection() {
        return transactionsCollection;
    }

    // ---------------- COUNTERS (Auto-increment IDs) ----------------
    private int getNextSequence(String name) {
        MongoCollection<Document> counters = database.getCollection("Counters");
        Document updated = counters.findOneAndUpdate(
                new Document("_id", name),
                new Document("$inc", new Document("sequence_value", 1)),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        return updated.getInteger("sequence_value");
    }

    public int getNextBookID() {
        return getNextSequence("bookid");
    }

    public int getNextUserID() {
        return getNextSequence("userid");
    }

    public int getNextTransactionID() {
        return getNextSequence("transactionid");
    }
}
