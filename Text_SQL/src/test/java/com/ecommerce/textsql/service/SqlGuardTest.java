package com.ecommerce.textsql.service;

import com.ecommerce.textsql.api.QueryException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SqlGuardTest {

    @Test
    void allowsSelect() {
        assertEquals("SELECT id FROM customers", SqlGuard.validate("SELECT id FROM customers"));
    }

    @Test
    void stripsTrailingSemicolon() {
        assertEquals("SELECT id FROM customers", SqlGuard.validate("SELECT id FROM customers;"));
    }

    @Test
    void allowsCte() {
        String sql = "WITH totals AS (SELECT customer_id, SUM(total_amount) AS revenue FROM orders GROUP BY customer_id) "
                + "SELECT customer_id, revenue FROM totals ORDER BY revenue DESC LIMIT 5";
        assertEquals(sql, SqlGuard.validate(sql));
    }

    @Test
    void allowsForbiddenWordInsideAString() {
        assertEquals(
                "SELECT id FROM customers WHERE city = 'drop'",
                SqlGuard.validate("SELECT id FROM customers WHERE city = 'drop'"));
    }

    @Test
    void rejectsDrop() {
        assertThrows(QueryException.class, () -> SqlGuard.validate("DROP TABLE customers"));
    }

    @Test
    void rejectsStackedStatement() {
        assertThrows(QueryException.class, () -> SqlGuard.validate("SELECT 1; DROP TABLE customers"));
    }

    @Test
    void rejectsSelectInto() {
        assertThrows(QueryException.class, () -> SqlGuard.validate("SELECT id INTO backup FROM customers"));
    }

    @Test
    void stripsCommentsBeforeChecking() {
        assertThrows(QueryException.class, () -> SqlGuard.validate("SELECT 1 /* hide */ ; DELETE FROM customers"));
    }
}
