package com.buildnext.gontobbo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ProgressController {

    private final StudentRepository students;
    private final CourseProgressRepository progress;

    public ProgressController(StudentRepository students, CourseProgressRepository progress) {
        this.students = students;
        this.progress = progress;
    }

    private void requireStudent(Long id) {
        if (!students.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No student with this id");
        }
    }

    // call this when the student buys courses: {"skills":["SEO","Analytics"]}
    @PostMapping("/api/students/{id}/courses/enroll")
    public Map<String, Object> enroll(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireStudent(id);
        if (body.get("skills") instanceof List<?> list) {
            for (Object o : list) {
                String s = String.valueOf(o).trim();
                if (s.isEmpty()) {
                    continue;
                }
                if (s.length() > 100) {
                    s = s.substring(0, 100);
                }
                if (progress.findByStudentIdAndSkillIgnoreCase(id, s).isEmpty()) {
                    progress.save(new CourseProgress(id, s));
                }
            }
        }
        return progressFor(id);
    }

    // mark a course done: {"skill":"SEO","completed":true}
    @PostMapping("/api/students/{id}/courses/complete")
    public Map<String, Object> complete(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        requireStudent(id);
        Object raw = body.get("skill");
        String skill = raw == null ? "" : String.valueOf(raw).trim();
        if (skill.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skill is required");
        }
        boolean done = !Boolean.FALSE.equals(body.get("completed"));
        CourseProgress row = progress.findByStudentIdAndSkillIgnoreCase(id, skill)
                .orElseGet(() -> new CourseProgress(id, skill));
        row.setCompleted(done);
        progress.save(row);
        return progressFor(id);
    }

    @GetMapping("/api/students/{id}/progress")
    public Map<String, Object> get(@PathVariable Long id) {
        requireStudent(id);
        return progressFor(id);
    }

    private Map<String, Object> progressFor(Long id) {
        List<Map<String, Object>> courses = new ArrayList<>();
        int done = 0;
        for (CourseProgress c : progress.findByStudentIdOrderByIdAsc(id)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", c.getSkill());
            item.put("completed", c.isCompleted());
            courses.add(item);
            if (c.isCompleted()) {
                done++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", id);
        result.put("total", courses.size());
        result.put("completed", done);
        result.put("completionPercent", courses.isEmpty() ? 0 : Math.round(done * 100.0 / courses.size()));
        result.put("courses", courses);
        return result;
    }
}
