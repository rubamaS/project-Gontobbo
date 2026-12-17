package com.buildnext.gontobbo;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AiDebugController {

    private final AiController ai;

    public AiDebugController(AiController ai) {
        this.ai = ai;
    }

    @GetMapping("/api/ai/debug")
    public Map<String, Object> debug() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            result.put("answer", ai.ask("Reply with exactly these words: Gontobbo AI is working"));
        } catch (ResponseStatusException e) {
            result.put("error", e.getReason());
        }
        try {
            result.put("models", ai.models());
        } catch (ResponseStatusException e) {
            result.put("modelsError", e.getReason());
        }
        return result;
    }
}