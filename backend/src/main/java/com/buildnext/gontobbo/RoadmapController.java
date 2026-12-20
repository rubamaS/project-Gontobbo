package com.buildnext.gontobbo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class RoadmapController {

    private static final int SKILLS_PER_WEEK = 2;

    private final GapController gapController;
    private final CourseProgressRepository courses;
    private final Map<String, Object> resources;

    @SuppressWarnings("unchecked")
    public RoadmapController(GapController gapController, CourseProgressRepository courses) throws IOException {
        this.gapController = gapController;
        this.courses = courses;
        try (InputStream in = new ClassPathResource("data/resources.json").getInputStream()) {
            this.resources = JsonMapper.builder().build().readValue(in, Map.class);
        }
    }

    // The roadmap is only given after the student has bought at least one course.
    // Send the same body as /gap plus "studentId".
    @SuppressWarnings("unchecked")
    @PostMapping("/api/roles/{id}/roadmap")
    public Map<String, Object> roadmap(@PathVariable int id, @RequestBody Map<String, Object> body) {
        if (!(body.get("studentId") instanceof Number sn)) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                "Upload your CV and buy a course to unlock your roadmap");
        }
        if (courses.findByStudentIdOrderByIdAsc(sn.longValue()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                "Buy a course to unlock your roadmap");
        }

        Map<String, Object> gap = gapController.gap(id, body);
        List<Map<String, Object>> results = (List<Map<String, Object>>) gap.get("results");

        // results are already sorted by importance; keep Missing and Partial only
        List<Map<String, Object>> todo = new ArrayList<>();
        for (Map<String, Object> r : results) {
            if (!"Strong".equals(r.get("status"))) {
                todo.add(r);
            }
        }

        List<Map<String, Object>> weeks = new ArrayList<>();
        for (int i = 0; i < todo.size(); i += SKILLS_PER_WEEK) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (int j = i; j < Math.min(i + SKILLS_PER_WEEK, todo.size()); j++) {
                Map<String, Object> r = todo.get(j);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("skill", r.get("skill"));
                item.put("status", r.get("status"));
                item.put("importancePercent", r.get("importancePercent"));
                Object links = resources.get(String.valueOf(r.get("skill")));
                item.put("resources", links == null ? List.of() : links);
                items.add(item);
            }
            Map<String, Object> week = new LinkedHashMap<>();
            week.put("week", weeks.size() + 1);
            week.put("skills", items);
            weeks.add(week);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", gap.get("role"));
        result.put("readinessPercent", gap.get("readinessPercent"));
        result.put("weeks", weeks);
        return result;
    }
}
