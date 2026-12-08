package com.ecommerce.textsql.seed;

import com.ecommerce.textsql.api.QueryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Local sample data, stored in a SQLite file. Nothing is opened at startup.
 * The file is created on the first question, then each question opens it and closes it.
 */
@Component
public class EcommerceDataFile {

    private static final Logger log = LoggerFactory.getLogger(EcommerceDataFile.class);

    private static final List<String> CITIES = Arrays.asList(
            "Mumbai", "Delhi", "Bangalore", "Chennai", "Hyderabad", "Pune", "Kolkata", "Jaipur");

    private static final List<String> STATUSES = Arrays.asList(
            "delivered", "shipped", "processing", "cancelled");

    private static final List<Product> PRODUCTS = Arrays.asList(
            new Product("Wireless Mouse", "Electronics", 599.0, 150),
            new Product("Bluetooth Headphones", "Electronics", 1499.0, 80),
            new Product("USB-C Hub", "Electronics", 2199.0, 60),
            new Product("Laptop Stand", "Accessories", 899.0, 100),
            new Product("Mechanical Keyboard", "Electronics", 3499.0, 45),
            new Product("Webcam HD", "Electronics", 1999.0, 70),
            new Product("Phone Case", "Accessories", 299.0, 200),
            new Product("Screen Protector", "Accessories", 199.0, 300),
            new Product("Power Bank 10000mAh", "Electronics", 1299.0, 90),
            new Product("Smartwatch", "Electronics", 4999.0, 35),
            new Product("Cotton T-Shirt", "Clothing", 499.0, 250),
            new Product("Running Shoes", "Footwear", 2999.0, 60),
            new Product("Backpack", "Accessories", 1599.0, 80),
            new Product("Water Bottle", "Kitchen", 399.0, 180),
            new Product("Yoga Mat", "Fitness", 799.0, 120)
    );

    private final Path dataFile;
    private final Object lock = new Object();

    public EcommerceDataFile(@Value("${app.data-file:data/ecommerce.db}") String dataFile) {
        this.dataFile = Paths.get(dataFile);
    }

    public void ensureReady() {
        synchronized (lock) {
            try {
                Class.forName("org.sqlite.JDBC");
                if (Files.exists(dataFile) && customerCount() > 0) {
                    return;
                }
                seed();
            } catch (Exception ex) {
                throw new QueryException(500, "Could not prepare the local data file: " + ex.getMessage());
            }
        }
    }

    public Connection openReadOnly() throws SQLException {
        ensureReady();
        return DriverManager.getConnection("jdbc:sqlite:file:" + dataFile.toAbsolutePath() + "?mode=ro");
    }

    private int customerCount() throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dataFile.toAbsolutePath());
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM customers")) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        } catch (SQLException ex) {
            return 0;
        }
    }

    private void seed() throws Exception {
        Path parent = dataFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (Files.exists(dataFile)) {
            Files.delete(dataFile);
        }

        Random random = new Random();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dataFile.toAbsolutePath())) {
            connection.setAutoCommit(false);
            createTables(connection);
            seedCustomers(connection, random);
            seedProducts(connection);
            int items = seedOrders(connection, random);
            connection.commit();
            log.info("Saved sample data to {}. customers=50 products={} orders=200 order_items={}",
                    dataFile.toAbsolutePath(), PRODUCTS.size(), items);
        }
    }

    private void createTables(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP TABLE IF EXISTS order_items");
            statement.executeUpdate("DROP TABLE IF EXISTS orders");
            statement.executeUpdate("DROP TABLE IF EXISTS products");
            statement.executeUpdate("DROP TABLE IF EXISTS customers");
            statement.executeUpdate("CREATE TABLE customers ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "email TEXT UNIQUE NOT NULL, "
                    + "city TEXT NOT NULL, "
                    + "joined_date TEXT NOT NULL)");
            statement.executeUpdate("CREATE TABLE products ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "category TEXT NOT NULL, "
                    + "price REAL NOT NULL, "
                    + "stock INTEGER NOT NULL)");
            statement.executeUpdate("CREATE TABLE orders ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "customer_id INTEGER NOT NULL, "
                    + "order_date TEXT NOT NULL, "
                    + "status TEXT NOT NULL, "
                    + "total_amount REAL NOT NULL, "
                    + "FOREIGN KEY (customer_id) REFERENCES customers(id))");
            statement.executeUpdate("CREATE TABLE order_items ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "order_id INTEGER NOT NULL, "
                    + "product_id INTEGER NOT NULL, "
                    + "quantity INTEGER NOT NULL, "
                    + "price REAL NOT NULL, "
                    + "FOREIGN KEY (order_id) REFERENCES orders(id), "
                    + "FOREIGN KEY (product_id) REFERENCES products(id))");
        }
    }

    private void seedCustomers(Connection connection, Random random) throws SQLException {
        LocalDate start = LocalDate.of(2023, 1, 1);
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO customers (name, email, city, joined_date) VALUES (?, ?, ?, ?)")) {
            for (int i = 1; i <= 50; i++) {
                ps.setString(1, "Customer_" + i);
                ps.setString(2, "customer" + i + "@example.com");
                ps.setString(3, CITIES.get(random.nextInt(CITIES.size())));
                ps.setString(4, start.plusDays(random.nextInt(501)).toString());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void seedProducts(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO products (name, category, price, stock) VALUES (?, ?, ?, ?)")) {
            for (Product product : PRODUCTS) {
                ps.setString(1, product.name);
                ps.setString(2, product.category);
                ps.setDouble(3, product.price);
                ps.setInt(4, product.stock);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int seedOrders(Connection connection, Random random) throws SQLException {
        LocalDate start = LocalDate.of(2024, 1, 1);
        int itemRows = 0;
        try (PreparedStatement orderPs = connection.prepareStatement(
                "INSERT INTO orders (customer_id, order_date, status, total_amount) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS);
             PreparedStatement itemPs = connection.prepareStatement(
                     "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)")) {
            for (int n = 0; n < 200; n++) {
                int customerId = 1 + random.nextInt(50);
                String orderDate = start.plusDays(random.nextInt(366)).toString();
                String status = STATUSES.get(random.nextInt(STATUSES.size()));
                int numItems = 1 + random.nextInt(4);

                List<Integer> chosen = new ArrayList<Integer>();
                for (int id = 1; id <= PRODUCTS.size(); id++) {
                    chosen.add(id);
                }
                Collections.shuffle(chosen, random);
                chosen = chosen.subList(0, numItems);

                double total = 0.0;
                List<OrderItem> items = new ArrayList<OrderItem>();
                for (int productId : chosen) {
                    int quantity = 1 + random.nextInt(3);
                    double price = PRODUCTS.get(productId - 1).price;
                    items.add(new OrderItem(productId, quantity, price));
                    total += price * quantity;
                }
                total = Math.round(total * 100.0) / 100.0;

                orderPs.setInt(1, customerId);
                orderPs.setString(2, orderDate);
                orderPs.setString(3, status);
                orderPs.setDouble(4, total);
                orderPs.executeUpdate();

                long orderId;
                try (ResultSet ids = orderPs.getGeneratedKeys()) {
                    if (!ids.next()) {
                        throw new SQLException("SQLite did not return the new order id.");
                    }
                    orderId = ids.getLong(1);
                }

                for (OrderItem item : items) {
                    itemPs.setLong(1, orderId);
                    itemPs.setInt(2, item.productId);
                    itemPs.setInt(3, item.quantity);
                    itemPs.setDouble(4, item.price);
                    itemPs.addBatch();
                    itemRows++;
                }
                itemPs.executeBatch();
            }
        }
        return itemRows;
    }

    private static final class Product {
        private final String name;
        private final String category;
        private final double price;
        private final int stock;

        private Product(String name, String category, double price, int stock) {
            this.name = name;
            this.category = category;
            this.price = price;
            this.stock = stock;
        }
    }

    private static final class OrderItem {
        private final int productId;
        private final int quantity;
        private final double price;

        private OrderItem(int productId, int quantity, double price) {
            this.productId = productId;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
