package com.ecommerce.textsql.config;

public final class SchemaCatalog {

    public static final String DESCRIPTION = ""
            + "SQLite e-commerce database stored in a local file.\n"
            + "\n"
            + "1. customers (id, name, email, city, joined_date)\n"
            + "2. products (id, name, category, price, stock)\n"
            + "3. orders (id, customer_id, order_date, status, total_amount)\n"
            + "   - status is one of: 'delivered', 'shipped', 'processing', 'cancelled'\n"
            + "   - Foreign key: customer_id -> customers.id\n"
            + "4. order_items (id, order_id, product_id, quantity, price)\n"
            + "   - Foreign key: order_id -> orders.id\n"
            + "   - Foreign key: product_id -> products.id\n"
            + "\n"
            + "Dates are stored as TEXT in YYYY-MM-DD form.\n";

    private SchemaCatalog() {
    }
}
