package com.ecommerce.textsql.service;

import com.ecommerce.textsql.api.QueryException;
import com.ecommerce.textsql.seed.EcommerceDataFile;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class SqlExecutor {

    static final int QUERY_TIMEOUT_SECONDS = 4;
    static final int MAX_ROWS = 100;

    private final EcommerceDataFile dataFile;

    public SqlExecutor(EcommerceDataFile dataFile) {
        this.dataFile = dataFile;
    }

    public List<Map<String, Object>> execute(String sql) {
        String safeSql = SqlGuard.validate(sql);
        try (Connection connection = dataFile.openReadOnly();
             Statement statement = connection.createStatement()) {
            statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
            statement.setMaxRows(MAX_ROWS);
            try (ResultSet resultSet = statement.executeQuery(safeSql)) {
                return readRows(resultSet);
            }
        } catch (QueryException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new QueryException(400, "SQL execution error: " + ex.getMessage());
        }
    }

    private List<Map<String, Object>> readRows(ResultSet resultSet) throws SQLException {
        ResultSetMetaData meta = resultSet.getMetaData();
        int columns = meta.getColumnCount();
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        while (resultSet.next()) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            for (int i = 1; i <= columns; i++) {
                row.put(meta.getColumnLabel(i), resultSet.getObject(i));
            }
            rows.add(row);
        }
        return rows;
    }
}
