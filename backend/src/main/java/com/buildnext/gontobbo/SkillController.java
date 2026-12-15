package com.buildnext.gontobbo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class SkillController {

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    private final Map<String, Object> data;

    @SuppressWarnings("unchecked")
    public SkillController() throws IOException {
        try (InputStream in = new ClassPathResource("data/skills.json").getInputStream()) {
            this.data = JsonMapper.builder().build().readValue(in, Map.class);
        }
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/api/roles/{id}/skills")
    public Map<String, Object> skills(@PathVariable int id) {
        String roleName = ROLE_NAMES.get(id);
        if (roleName == null || !data.containsKey(roleName)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No skill data for this role yet");
        }
        Map<String, Object> role = (Map<String, Object>) data.get(roleName);
        int ads = ((Number) role.get("ads_analysed")).intValue();
        List<Map<String, Object>> rawSkills = (List<Map<String, Object>>) role.get("skills");

        List<Map<String, Object>> skills = new ArrayList<>();
        for (Map<String, Object> s : rawSkills) {
            int count = ((Number) s.get("ads_mentioning")).intValue();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", s.get("skill"));
            item.put("adsMentioning", count);
            item.put("importancePercent", Math.round(count * 100.0 / ads));
            skills.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", roleName);
        result.put("adsAnalysed", ads);
        result.put("skills", skills);
        return result;
    }
}