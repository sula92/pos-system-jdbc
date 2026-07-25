package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    // Database connection details. We try to get these from system settings first.
    // If not found, we use the default values provided.
    private static final String URL = System.getenv().getOrDefault(
            "POS_DB_URL",
            "jdbc:postgresql://localhost:5432/pos_system"
    );
    // The username for the database
    private static final String USER     = System.getenv().getOrDefault("POS_DB_USER",     "postgres");
    // The password for the database
    private static final String PASSWORD = System.getenv().getOrDefault("POS_DB_PASSWORD", "postgres");

    private Database() {} // Prevents creating an instance of this utility class

    /** 
     * Creates a new connection to the PostgreSQL database.
     * The person calling this method must remember to close the connection when done.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // List of SQL commands to set up the database structure (Tables and Data)
    private static final String[] SCHEMA_SQL = {

        // 1. Create the CUSTOMER table if it doesn't exist
        "CREATE TABLE IF NOT EXISTS customers (" +
        "    id          VARCHAR(10)  PRIMARY KEY," +
        "    name        VARCHAR(100) NOT NULL," +
        "    address     VARCHAR(255)," +
        "    email       VARCHAR(150)" +
        ")",

        // 2. Create the ITEM table for products
        "CREATE TABLE IF NOT EXISTS items (" +
        "    code        VARCHAR(10)   PRIMARY KEY," +
        "    description VARCHAR(255)  NOT NULL," +
        "    unit_price  NUMERIC(10,2) NOT NULL CHECK (unit_price  >= 0)," +
        "    qty_on_hand INTEGER       NOT NULL CHECK (qty_on_hand >= 0)" +
        ")",

        // 3. Create the ORDERS table to store main transaction info
        "CREATE TABLE IF NOT EXISTS orders (" +
        "    order_id    VARCHAR(10) PRIMARY KEY," +
        "    date        DATE        NOT NULL," +
        "    customer_id VARCHAR(10) NOT NULL," +
        "    CONSTRAINT fk_orders_customer" +
        "        FOREIGN KEY (customer_id) REFERENCES customers(id)" +
        ")",

        // 4. Create the ORDER_DETAILS table for each item in an order (many-to-many link)
        "CREATE TABLE IF NOT EXISTS order_details (" +
        "    order_id   VARCHAR(10)   NOT NULL," +
        "    item_code  VARCHAR(10)   NOT NULL," +
        "    qty        INTEGER       NOT NULL CHECK (qty > 0)," +
        "    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0)," +
        "    PRIMARY KEY (order_id, item_code)," +
        "    CONSTRAINT fk_order_details_order" +
        "        FOREIGN KEY (order_id)  REFERENCES orders(order_id) ON DELETE CASCADE," +
        "    CONSTRAINT fk_order_details_item" +
        "        FOREIGN KEY (item_code) REFERENCES items(code)" +
        ")",

        // 5. Setup ID counters (sequences) for automatic ID generation
        "CREATE SEQUENCE IF NOT EXISTS customer_seq START 3",
        "CREATE SEQUENCE IF NOT EXISTS item_seq     START 3",
        "CREATE SEQUENCE IF NOT EXISTS order_seq    START 1",

        // 6. Add some initial test data for customers
        "INSERT INTO customers (id, name, address, email) VALUES " +
        "('C001', 'Nimal', 'Colombo', 'nimal@example.com')," +
        "('C002', 'Kamal', 'Galle',   'kamal@example.com') " +
        "ON CONFLICT (id) DO NOTHING",

        // 7. Add some initial test data for items
        "INSERT INTO items (code, description, unit_price, qty_on_hand) VALUES " +
        "('I001', 'Lux Soap', 120.00, 100)," +
        "('I002', 'Signal',   150.00,  50) " +
        "ON CONFLICT (code) DO NOTHING"
    };

    /**
     * This method runs all the SQL commands above to prepare the database for use.
     * It's safe to run every time the app starts because it won't duplicate data.
     */
    public static void initializeSchema() {
        System.out.println("[POS-JDBC] Initializing database schema...");
        try (Connection conn = getConnection();
             Statement  stmt = conn.createStatement()) {
            for (String sql : SCHEMA_SQL) {
                stmt.execute(sql); // Execute each line of SQL
            }
            System.out.println("[POS-JDBC] Database schema ready.");
        } catch (SQLException e) {
            // If something goes wrong (e.g. Postgres is not running), we show a helpful error
            throw new RuntimeException(
                    "[POS-JDBC] Schema initialization failed. " +
                    "Make sure PostgreSQL is running and the database/user exist.\n" +
                    "  DB URL  : " + URL + "\n" +
                    "  DB User : " + USER, e);
        }
    }
}
