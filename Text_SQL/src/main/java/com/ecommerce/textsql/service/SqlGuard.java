package com.ecommerce.textsql.service;

import com.ecommerce.textsql.api.QueryException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Allows a single read-only SELECT. The database session is also set read-only
 * before execution, so a missed keyword still cannot write.
 */
public final class SqlGuard {

    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|truncate|grant|revoke|copy|create|call|vacuum|"
                    + "merge|attach|detach|pragma|execute|comment|lock|reindex|cluster|discard|"
                    + "pg_read_file|pg_read_binary_file|pg_ls_dir|pg_stat_file|lo_import|lo_export|"
                    + "dblink|pg_sleep)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern SELECT_INTO = Pattern.compile("\\binto\\b", Pattern.CASE_INSENSITIVE);

    private SqlGuard() {
    }

    public static String validate(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new QueryException(400, "The model returned an empty SQL query.");
        }
        if (sql.length() > 4000) {
            throw new QueryException(400, "The generated SQL is too long.");
        }

        String cleaned = stripComments(sql).trim();
        if (cleaned.endsWith(";")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }

        String masked = maskStringLiterals(cleaned);
        if (masked.contains(";")) {
            throw new QueryException(400, "Only a single SELECT statement is allowed.");
        }
        if (masked.contains("$$")) {
            throw new QueryException(400, "Dollar-quoted SQL is not allowed.");
        }

        String start = cleaned.toLowerCase(Locale.ROOT);
        if (!start.startsWith("select") && !start.startsWith("with")) {
            throw new QueryException(400, "Only SELECT queries are allowed.");
        }

        if (FORBIDDEN.matcher(masked).find()) {
            throw new QueryException(400, "Only read-only SELECT queries are allowed.");
        }
        if (SELECT_INTO.matcher(masked).find()) {
            throw new QueryException(400, "SELECT INTO is not allowed.");
        }
        return cleaned;
    }

    static String stripComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlock.replaceAll("--[^\n\r]*", " ");
    }

    static String maskStringLiterals(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        boolean inSingle = false;
        for (int i = 0; i < sql.length(); i++) {
            char current = sql.charAt(i);
            if (current == '\'') {
                if (inSingle && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    out.append("  ");
                    i++;
                    continue;
                }
                inSingle = !inSingle;
                out.append(' ');
                continue;
            }
            out.append(inSingle ? ' ' : current);
        }
        return out.toString();
    }
}
