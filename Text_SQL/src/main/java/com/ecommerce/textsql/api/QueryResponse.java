package com.ecommerce.textsql.api;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public class QueryResponse {

    private final String question;
    private final String generatedSql;
    private final List<Map<String, Object>> rawResult;
    private final String answer;

    public QueryResponse(String question, String generatedSql, List<Map<String, Object>> rawResult, String answer) {
        this.question = question;
        this.generatedSql = generatedSql;
        this.rawResult = rawResult;
        this.answer = answer;
    }

    public String getQuestion() {
        return question;
    }

    @JsonProperty("generated_sql")
    public String getGeneratedSql() {
        return generatedSql;
    }

    @JsonProperty("raw_result")
    public List<Map<String, Object>> getRawResult() {
        return rawResult;
    }

    public String getAnswer() {
        return answer;
    }
}
