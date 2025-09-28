import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.text.SimpleDateFormat;
import java.util.Date;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.and;

public class LibraryService {

    private final MongoDBConnection db;
    private final MongoCollection<Document> booksCollection;
    private final MongoCollection<Document> transactionsCollection;
    private final MongoCollection<Document> usersCollection;

    public LibraryService() {
        this(new MongoDBConnection());
    }

    public LibraryService(MongoDBConnection db) {
        this.db = db;
        this.booksCollection = db.getBooksCollection();
        this.transactionsCollection = db.getTransactionsCollection();
        this.usersCollection = db.getUsersCollection();
    }

    // Add a new book
    public void addBook(String title, String author, String volume, int copies) {
        db.insertBook(title, author, volume, copies);
    }

    // Add a new user
    public void addUser(String name, String userType, int limit) {
        db.insertUser(name, userType, limit);
    }

    // Borrow a book
    public void borrowBook(int userID, int bookID) {
        Document book = booksCollection.find(eq("bookID", bookID)).first();
        if (book == null) throw new RuntimeException("Book not found");

        int availableCopies = book.getInteger("copies", 0);
        if (availableCopies <= 0) throw new RuntimeException("No copies available");

        Document user = usersCollection.find(eq("userID", userID)).first();
        if (user == null) throw new RuntimeException("User not found");

        int userLimit = user.getInteger("limit", 0);
        if (userLimit <= 0) throw new RuntimeException("User has reached borrow limit");

        String today = new SimpleDateFormat("MM-dd-yy").format(new Date());

        // Insert transaction
        db.insertTransaction(userID, bookID, "Borrowed", today, null);

        // Update book copies and user limit
        booksCollection.updateOne(eq("bookID", bookID),
                new Document("$inc", new Document("copies", -1)));
        usersCollection.updateOne(eq("userID", userID),
                new Document("$inc", new Document("limit", -1)));
    }

    // Return a book
    public void returnBook(int userID, int bookID) {
        Document trans = transactionsCollection.find(
                and(eq("userID", userID), eq("bookID", bookID), eq("transstatus", "Borrowed"))
        ).first();

        if (trans == null) throw new RuntimeException("This book is not currently borrowed by the user");

        String today = new SimpleDateFormat("MM-dd-yy").format(new Date());

        // Update transaction
        transactionsCollection.updateOne(
                new Document("userID", userID).append("bookID", bookID).append("transstatus", "Borrowed"),
                new Document("$set", new Document("transstatus", "Returned").append("transdatereturn", today))
        );

        // Update book copies and user limit
        booksCollection.updateOne(eq("bookID", bookID),
                new Document("$inc", new Document("copies", 1)));
        usersCollection.updateOne(eq("userID", userID),
                new Document("$inc", new Document("limit", 1)));
    }

    // Check if a user can return a book
    public boolean canReturnBook(int userID, int bookID) {
        Document trans = transactionsCollection.find(
                and(eq("userID", userID), eq("bookID", bookID), eq("transstatus", "Borrowed"))
        ).first();
        return trans != null;
    }

    // Get all books
    public FindIterable<Document> getBooks() {
        return booksCollection.find();
    }

    // Get all users
    public FindIterable<Document> getUsers() {
        return usersCollection.find();
    }
}
