package com.ecommerce.textsql.service;

import com.ecommerce.textsql.api.QueryException;
import com.ecommerce.textsql.config.GeminiProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {

    private final RestTemplate restTemplate;
    private final GeminiProperties properties;

    public GeminiClient(RestTemplate restTemplate, GeminiProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public String generate(String prompt, double temperature) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new QueryException(503, "GEMINI_API_KEY is not set.");
        }

        String model = properties.getModel() == null || properties.getModel().trim().isEmpty()
                ? "gemini-3.5-flash-lite"
                : properties.getModel().trim();
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent";

        Map<String, Object> part = new HashMap<String, Object>();
        part.put("text", prompt);
        Map<String, Object> content = new HashMap<String, Object>();
        content.put("parts", Collections.singletonList(part));

        Map<String, Object> generationConfig = new HashMap<String, Object>();
        generationConfig.put("temperature", temperature);

        Map<String, Object> body = new HashMap<String, Object>();
        body.put("contents", Collections.singletonList(content));
        body.put("generationConfig", generationConfig);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        try {
            Map<String, Object> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<Map<String, Object>>(body, headers),
                    Map.class
            ).getBody();
            return extractText(response);
        } catch (HttpStatusCodeException ex) {
            String responseBody = ex.getResponseBodyAsString();
            if (responseBody != null && responseBody.length() > 300) {
                responseBody = responseBody.substring(0, 300);
            }
            throw new QueryException(502, "Gemini API error (" + ex.getRawStatusCode() + "): " + responseBody);
        } catch (RestClientException ex) {
            throw new QueryException(502, "Gemini request failed: " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> body) {
        if (body == null) {
            throw new QueryException(502, "Empty response from Gemini.");
        }
        Object candidatesObject = body.get("candidates");
        if (!(candidatesObject instanceof List) || ((List<?>) candidatesObject).isEmpty()) {
            throw new QueryException(502, "Gemini returned no text.");
        }
        Object candidateObject = ((List<?>) candidatesObject).get(0);
        if (!(candidateObject instanceof Map)) {
            throw new QueryException(502, "Gemini returned an unexpected response.");
        }
        Object contentObject = ((Map<String, Object>) candidateObject).get("content");
        if (!(contentObject instanceof Map)) {
            throw new QueryException(502, "Gemini returned no content.");
        }
        Object partsObject = ((Map<String, Object>) contentObject).get("parts");
        if (!(partsObject instanceof List) || ((List<?>) partsObject).isEmpty()) {
            throw new QueryException(502, "Gemini returned an empty answer.");
        }
        Object firstPart = ((List<?>) partsObject).get(0);
        if (!(firstPart instanceof Map) || ((Map<String, Object>) firstPart).get("text") == null) {
            throw new QueryException(502, "Gemini returned an empty answer.");
        }
        return ((Map<String, Object>) firstPart).get("text").toString();
    }

    public static String stripSqlFences(String raw) {
        String sql = raw == null ? "" : raw.trim();
        if (sql.startsWith("```")) {
            int firstNewline = sql.indexOf('\n');
            if (firstNewline >= 0) {
                sql = sql.substring(firstNewline + 1);
            } else {
                sql = sql.substring(3);
            }
        }
        if (sql.endsWith("```")) {
            sql = sql.substring(0, sql.length() - 3);
        }
        return sql.trim();
    }
}
