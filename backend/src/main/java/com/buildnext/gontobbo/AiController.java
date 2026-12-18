package com.buildnext.gontobbo;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class AiController {

    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta";

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
    private final JsonMapper mapper = JsonMapper.builder().build();

    private String apiKey() {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "GEMINI_API_KEY is not set");
        }
        return key.trim();
    }

    private String model() {
        String m = System.getenv("GEMINI_MODEL");
        return (m == null || m.isBlank()) ? "gemini-flash-latest" : m.trim();
    }

    private String send(HttpRequest.Builder builder) {
        try {
            HttpResponse<String> res = http.send(
                builder.header("x-goog-api-key", apiKey()).build(),
                HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                String b = res.body() == null ? "" : res.body();
                System.err.println("GEMINI ERROR STATUS: " + res.statusCode());
System.err.println("GEMINI ERROR BODY: " + b);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Gemini error " + res.statusCode() + ": " + b.substring(0, Math.min(300, b.length())));
            }
            return res.body();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach Gemini: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Request interrupted");
        }
    }

    @SuppressWarnings("unchecked")
    private String askOnce(String prompt) {
        Map<String, Object> body = Map.of(
            "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
        String json = mapper.writeValueAsString(body);

        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create(BASE + "/models/" + model() + ":generateContent"))
            .timeout(Duration.ofSeconds(25))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json));

        Map<String, Object> parsed = mapper.readValue(send(builder), Map.class);
        try {
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) parsed.get("candidates");
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            return String.valueOf(parts.get(0).get("text"));
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected answer from Gemini");
        }
    }

    /** Sends one prompt to Gemini and returns the answer. Tries up to 3 times. */
    public String ask(String prompt) {
        ResponseStatusException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return askOnce(prompt);
            } catch (ResponseStatusException e) {
                last = e;
                if (attempt < 3) {
                    try {
                        Thread.sleep(1500L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        throw last;
    }

    @GetMapping("/api/ai/test")
    public Map<String, Object> test() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("model", model());
        result.put("answer", ask("Reply with exactly these words: Gontobbo AI is working"));
        return result;
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/api/ai/models")
    public Map<String, Object> models() {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE + "/models?pageSize=100"))
            .timeout(Duration.ofSeconds(30))
            .GET();
        Map<String, Object> parsed = mapper.readValue(send(builder), Map.class);
        List<String> names = new ArrayList<>();
        List<Map<String, Object>> list = (List<Map<String, Object>>) parsed.get("models");
        if (list != null) {
            for (Map<String, Object> m : list) {
                Object methods = m.get("supportedGenerationMethods");
                String name = String.valueOf(m.get("name"));
                if (methods instanceof List<?> l && l.contains("generateContent") && name.contains("flash")) {
                    names.add(name.replace("models/", ""));
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("currentModel", model());
        result.put("flashModelsAvailable", names);
        return result;
    }
}
