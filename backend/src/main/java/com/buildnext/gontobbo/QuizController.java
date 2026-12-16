package com.buildnext.gontobbo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class QuizController {

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    private final Map<String, Object> data;

    @SuppressWarnings("unchecked")
    public QuizController() throws IOException {
        try (InputStream in = new ClassPathResource("data/quiz.json").getInputStream()) {
            this.data = JsonMapper.builder().build().readValue(in, Map.class);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> questionsFor(int id) {
        String roleName = ROLE_NAMES.get(id);
        if (roleName == null || !data.containsKey(roleName)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No quiz for this role yet");
        }
        return (List<Map<String, Object>>) data.get(roleName);
    }

    @GetMapping("/api/roles/{id}/quiz")
    public Map<String, Object> quiz(@PathVariable int id) {
        List<Map<String, Object>> questions = new ArrayList<>();
        for (Map<String, Object> q : questionsFor(id)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.get("id"));
            item.put("skill", q.get("skill"));
            item.put("question", q.get("question"));
            item.put("options", q.get("options"));
            questions.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", ROLE_NAMES.get(id));
        result.put("questions", questions);
        return result;
    }

    @PostMapping("/api/roles/{id}/quiz/submit")
    public Map<String, Object> submit(@PathVariable int id, @RequestBody Map<String, Object> body) {
        List<Map<String, Object>> questions = questionsFor(id);

        Map<Integer, Integer> chosen = new HashMap<>();
        if (body.get("answers") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m
                        && m.get("id") instanceof Number qid
                        && m.get("choice") instanceof Number pick) {
                    chosen.put(qid.intValue(), pick.intValue());
                }
            }
        }

        Map<String, int[]> perSkill = new LinkedHashMap<>();
        int correctAll = 0;
        for (Map<String, Object> q : questions) {
            String skill = String.valueOf(q.get("skill"));
            int qid = ((Number) q.get("id")).intValue();
            int answer = ((Number) q.get("answer")).intValue();
            int[] counts = perSkill.computeIfAbsent(skill, k -> new int[2]);
            counts[1]++;
            Integer given = chosen.get(qid);
            if (given != null && given == answer) {
                counts[0]++;
                correctAll++;
            }
        }

        List<Map<String, Object>> scores = new ArrayList<>();
        for (Map.Entry<String, int[]> e : perSkill.entrySet()) {
            int[] counts = e.getValue();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", e.getKey());
            item.put("correct", counts[0]);
            item.put("total", counts[1]);
            item.put("quizScore", Math.round(counts[0] * 100.0 / counts[1]));
            scores.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", ROLE_NAMES.get(id));
        result.put("overallPercent", Math.round(correctAll * 100.0 / questions.size()));
        result.put("scores", scores);
        return result;
    }
}