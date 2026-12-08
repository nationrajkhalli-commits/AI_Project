package com.ecommerce.textsql.seed;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EcommerceDataFileTest {

    @Test
    void writesTheSampleFileAndReusesIt() throws Exception {
        Path dir = Files.createTempDirectory("ecommerce-data");
        EcommerceDataFile dataFile = new EcommerceDataFile(dir.resolve("ecommerce.db").toString());

        dataFile.ensureReady();
        dataFile.ensureReady();

        try (Connection connection = dataFile.openReadOnly();
             Statement statement = connection.createStatement()) {
            assertEquals(50, count(statement, "customers"));
            assertEquals(15, count(statement, "products"));
            assertEquals(200, count(statement, "orders"));
            assertTrue(count(statement, "order_items") >= 200);
            assertEquals(1, count(statement, "products WHERE name = 'Wireless Mouse'"));
            assertEquals(1, count(statement, "customers WHERE email = 'customer1@example.com'"));
        }
    }

    private int count(Statement statement, String fromClause) throws Exception {
        try (ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM " + fromClause)) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }
}
