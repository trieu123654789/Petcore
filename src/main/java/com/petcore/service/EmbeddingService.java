package com.petcore.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@Slf4j
public class EmbeddingService {

    private static final int EMBEDDING_DIMENSION = 768;
    private final Random random = new Random();
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String embeddingUrl;

    public EmbeddingService(@Value("${app.ai.api-key:}") String apiKey,
                            @Value("${app.ai.embedding-url:https://generativelanguage.googleapis.com/v1alpha/models/gemini-embedding-exp-03-07:embedContent}") String embeddingUrl) {
        this.apiKey = apiKey;
        this.embeddingUrl = embeddingUrl;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public double[] generateEmbedding(String text) {
        if (apiKey == null || apiKey.isBlank()) {
            return generateRandomEmbedding();
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", "models/text-embedding-004");
            body.put("content", Map.of("parts", List.of(Map.of("text", text))));

            String requestUrl = embeddingUrl + "?key=" + apiKey;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(requestUrl, request, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode values = root.path("embedding").path("values");
            if (values.isArray() && !values.isEmpty()) {
                double[] result = new double[values.size()];
                for (int i = 0; i < values.size(); i++) {
                    result[i] = values.get(i).asDouble();
                }
                return result;
            }
        } catch (Exception e) {
            log.warn("Gemini Embedding API call failed: {}", e.getMessage());
        }
        return generateRandomEmbedding();
    }

    public List<double[]> generateEmbeddings(List<String> texts) {
        List<double[]> results = new ArrayList<>();
        for (String text : texts) {
            results.add(generateEmbedding(text));
        }
        return results;
    }

    private double[] generateRandomEmbedding() {
        double[] vec = new double[EMBEDDING_DIMENSION];
        for (int i = 0; i < EMBEDDING_DIMENSION; i++) {
            vec[i] = random.nextGaussian();
        }
        double norm = 0;
        for (double v : vec) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vec.length; i++) vec[i] /= norm;
        }
        return vec;
    }
}
