# Text-to-SQL e-commerce assistant

Ask a question in English. The app turns it into a SQLite `SELECT`, runs that query on a local sample-data file, and answers in English.

There is no database server. The sample rows live in `data/ecommerce.db`. That file is created the first time you ask a question, then every question opens it, runs the query, and closes it.

The sample set matches the reference seed:

- 50 customers in Mumbai, Delhi, Bangalore, Chennai, Hyderabad, Pune, Kolkata, and Jaipur
- 15 products (electronics, accessories, clothing, footwear, kitchen, fitness)
- 200 orders with 1–4 line items
- Order status: `delivered`, `shipped`, `processing`, or `cancelled`

## Run

Java 8, and Maven.

```bash
export GEMINI_API_KEY="your-key"
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080).

Optional: `GEMINI_MODEL` (default `gemini-3.5-flash-lite`). See `.env.example`.

Delete `data/ecommerce.db` if you want a fresh random sample on the next question.

## API

`POST /api/query`

```json
{ "question": "What is the total revenue?" }
```

The response has `answer`, `generated_sql`, and `raw_result`.

`GET /api/schema` returns the table description sent to the model.
