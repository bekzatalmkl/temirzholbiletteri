package kz.ktzh.tickets;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** SQLite қосылымы және кесте құрылымы. */
public class Database implements AutoCloseable {
    private final Connection connection;

    private Database(Connection connection) {
        this.connection = connection;
    }

    public static Database open(String url) {
        try {
            Database db = new Database(DriverManager.getConnection(url));
            db.init();
            return db;
        } catch (SQLException e) {
            throw new DataAccessException("Дерекқорды ашу мүмкін болмады: " + e.getMessage(), e);
        }
    }

    public Connection connection() {
        return connection;
    }

    private void init() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS tickets ("
                    + "id INTEGER PRIMARY KEY, passenger TEXT NOT NULL, train_id TEXT NOT NULL, "
                    + "wagon_no INTEGER NOT NULL, seat_no INTEGER NOT NULL, wagon_type TEXT NOT NULL, "
                    + "from_idx INTEGER NOT NULL, to_idx INTEGER NOT NULL, from_station TEXT NOT NULL, "
                    + "to_station TEXT NOT NULL, price INTEGER NOT NULL, status TEXT NOT NULL, paid_at TEXT)");
            st.execute("CREATE TABLE IF NOT EXISTS payments ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, ticket_id INTEGER NOT NULL, "
                    + "amount INTEGER NOT NULL, paid_at TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS refunds ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, ticket_id INTEGER NOT NULL, "
                    + "amount INTEGER NOT NULL, refunded_at TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS stations ("
        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
        + "name TEXT NOT NULL UNIQUE)");

st.execute("CREATE TABLE IF NOT EXISTS trains ("
        + "id TEXT PRIMARY KEY, "
        + "name TEXT NOT NULL, "
        + "departure TEXT NOT NULL)");

st.execute("CREATE TABLE IF NOT EXISTS train_stops ("
        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
        + "train_id TEXT NOT NULL, "
        + "station_id INTEGER NOT NULL, "
        + "stop_order INTEGER NOT NULL, "
        + "FOREIGN KEY(train_id) REFERENCES trains(id), "
        + "FOREIGN KEY(station_id) REFERENCES stations(id), "
        + "UNIQUE(train_id, stop_order))");

st.execute("CREATE TABLE IF NOT EXISTS wagons ("
        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
        + "train_id TEXT NOT NULL, "
        + "wagon_number INTEGER NOT NULL, "
        + "wagon_type TEXT NOT NULL, "
        + "seat_count INTEGER NOT NULL, "
        + "price_multiplier REAL NOT NULL, "
        + "FOREIGN KEY(train_id) REFERENCES trains(id), "
        + "UNIQUE(train_id, wagon_number))");        
            st.execute("DROP TABLE IF EXISTS test_connection");        
        }
    }
    

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // жабу кезіндегі қателік маңызды емес
        }
    }
}
