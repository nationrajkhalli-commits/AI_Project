package com.ecommerce.textsql.api;

import com.ecommerce.textsql.config.SchemaCatalog;
import com.ecommerce.textsql.service.TextToSqlService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class QueryController {

    private static final int MAX_QUESTION_LENGTH = 1000;

    private final TextToSqlService textToSqlService;

    public QueryController(TextToSqlService textToSqlService) {
        this.textToSqlService = textToSqlService;
    }

    @PostMapping("/query")
    public QueryResponse query(@RequestBody QueryRequest request) {
        if (request == null || request.getQuestion() == null || request.getQuestion().trim().isEmpty()) {
            throw new QueryException(400, "Question cannot be empty.");
        }
        String question = request.getQuestion().trim();
        if (question.length() > MAX_QUESTION_LENGTH) {
            throw new QueryException(400, "Question is too long (max 1000 characters).");
        }
        return textToSqlService.answer(question);
    }

    @GetMapping("/schema")
    public Map<String, String> schema() {
        return Collections.singletonMap("schema", SchemaCatalog.DESCRIPTION);
    }
}
