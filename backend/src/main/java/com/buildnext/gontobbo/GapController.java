package com.buildnext.gontobbo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GapController {

    private static final int STRONG_SCORE = 70;

    private final SkillController skillController;

    public GapController(SkillController skillController) {
        this.skillController = skillController;
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/api/roles/{id}/gap")
    public Map<String, Object> gap(@PathVariable int id, @RequestBody Map<String, Object> body) {
        Map<String, Object> role = skillController.skills(id);
        List<Map<String, Object>> required = (List<Map<String, Object>>) role.get("skills");

        // student's skills: lowercase name -> quiz score (-1 means not tested yet)
        // only a quiz/exam score counts; self-rating is no longer accepted
        Map<String, Integer> student = new HashMap<>();
        Object raw = body.get("skills");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m && m.get("skill") != null) {
                    String name = String.valueOf(m.get("skill")).trim().toLowerCase();
                    int score = -1;

                    if (m.get("quizScore") instanceof Number n) {
                        score = n.intValue();
                        if (score < -1 || score > 100) {
                            throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Quiz scores must be between 0 and 100, or -1 for no score"
                            );
                        }
                    }
                    student.put(name, score);
                }
            }
        }

        List<Map<String, Object>> results = new ArrayList<>();
        int strong = 0, partial = 0, missing = 0;
        double earned = 0, total = 0;

        for (Map<String, Object> r : required) {
            String skill = String.valueOf(r.get("skill"));
            int importance = ((Number) r.get("importancePercent")).intValue();
            Integer score = student.get(skill.toLowerCase());

            String status;
            double weight;
            if (score == null || score < 0) {
                status = "Missing";
                weight = 0;
                missing++;
            } else if (score >= STRONG_SCORE) {
                status = "Strong";
                weight = 1;
                strong++;
            } else {
                status = "Partial";
                weight = 0.5;
                partial++;
            }
            earned += importance * weight;
            total += importance;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", skill);
            item.put("status", status);
            item.put("importancePercent", importance);
            if (score != null && score >= 0) {
                item.put("quizScore", score);
            }
            results.add(item);
        }

        results.sort((a, b) ->
            ((Number) b.get("importancePercent")).intValue() - ((Number) a.get("importancePercent")).intValue());

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("strong", strong);
        summary.put("partial", partial);
        summary.put("missing", missing);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", role.get("role"));
        result.put("readinessPercent", total == 0 ? 0 : Math.round(earned * 100 / total));
        result.put("summary", summary);
        result.put("results", results);
        return result;
    }
}
