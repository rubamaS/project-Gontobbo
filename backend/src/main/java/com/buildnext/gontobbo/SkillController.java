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

    // how many skills to keep per role (change this number if you want more or fewer)
    private static final int TOP_N = 5;

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    // duplicate names that mean the same skill (lowercase key -> name to keep)
    private static final Map<String, String> ALIASES = Map.of(
        "css3", "CSS",
        "html5", "HTML",
        "react.js", "React",
        "apis", "REST APIs",
        "advanced excel", "Excel",
        "databases", "Database Management"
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

        // merge duplicates; an ad can mention both names, so keep the higher count
        Map<String, Integer> merged = new LinkedHashMap<>();
        for (Map<String, Object> s : rawSkills) {
            String name = String.valueOf(s.get("skill")).trim();
            String keep = ALIASES.getOrDefault(name.toLowerCase(), name);
            int count = ((Number) s.get("ads_mentioning")).intValue();
            merged.merge(keep, count, Math::max);
        }

        // most mentioned first (ties keep the order of the data file), then top N only
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(merged.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());
        if (sorted.size() > TOP_N) {
            sorted = sorted.subList(0, TOP_N);
        }

        List<Map<String, Object>> skills = new ArrayList<>();
        for (Map.Entry<String, Integer> e : sorted) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", e.getKey());
            item.put("adsMentioning", e.getValue());
            item.put("importancePercent", Math.round(e.getValue() * 100.0 / ads));
            skills.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", roleName);
        result.put("adsAnalysed", ads);
        result.put("skills", skills);
        return result;
    }
}
