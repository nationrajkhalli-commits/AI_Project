package com.ecommerce.textsql.service;

import com.ecommerce.textsql.api.QueryResponse;
import com.ecommerce.textsql.config.SchemaCatalog;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TextToSqlService {

    private static final Logger log = LoggerFactory.getLogger(TextToSqlService.class);
    private static final int ROWS_IN_PROMPT = 20;

    private final GeminiClient geminiClient;
    private final SqlExecutor sqlExecutor;
    private final ObjectMapper objectMapper;

    public TextToSqlService(GeminiClient geminiClient, SqlExecutor sqlExecutor, ObjectMapper objectMapper) {
        this.geminiClient = geminiClient;
        this.sqlExecutor = sqlExecutor;
        this.objectMapper = objectMapper;
    }

    public QueryResponse answer(String question) {
        String sql = generateSql(question);
        log.info("Question: {}", question);
        log.info("Generated SQL: {}", sql);
        List<Map<String, Object>> rows = sqlExecutor.execute(sql);
        log.info("Rows returned: {}", rows.size());
        String answer = generateAnswer(question, sql, rows);
        return new QueryResponse(question, sql, rows, answer);
    }

    String generateSql(String question) {
        String prompt = "You are a SQL expert. Given the following SQLite database schema,\n"
                + "convert the user's natural language question into a valid SQLite SELECT query.\n\n"
                + SchemaCatalog.DESCRIPTION
                + "\nRules:\n"
                + "- Return ONLY the SQL query, no explanations or markdown.\n"
                + "- Use only SELECT statements (no INSERT, UPDATE, DELETE, DROP, or other DDL/DML).\n"
                + "- WITH ... SELECT is allowed.\n"
                + "- Use proper JOINs when the question involves multiple tables.\n"
                + "- Use aggregation functions (COUNT, SUM, AVG, MAX, MIN) when appropriate.\n"
                + "- Limit results to 50 rows unless the user specifies otherwise.\n"
                + "- Dates are stored as TEXT in YYYY-MM-DD form.\n\n"
                + "User Question: " + question + "\n\n"
                + "SQL Query:";
        return GeminiClient.stripSqlFences(geminiClient.generate(prompt, 0.0));
    }

    String generateAnswer(String question, String sql, List<Map<String, Object>> rows) {
        int shown = Math.min(rows.size(), ROWS_IN_PROMPT);
        List<Map<String, Object>> sample = rows.subList(0, shown);
        String resultJson;
        try {
            resultJson = objectMapper.writeValueAsString(sample);
        } catch (JsonProcessingException ex) {
            resultJson = sample.toString();
        }
        String prompt = "You are a helpful data analyst. Given a user's question, the SQL query used, "
                + "and the raw results, provide a clear, concise English answer. "
                + "Use bullet points when listing multiple items. Be specific with numbers.\n\n"
                + "Question: " + question + "\n\n"
                + "SQL Query: " + sql + "\n\n"
                + "Result rows shown: " + shown + " of " + rows.size() + "\n"
                + "Results: " + resultJson + "\n\n"
                + "Provide a clear English answer:";
        return geminiClient.generate(prompt, 0.2).trim();
    }
}
