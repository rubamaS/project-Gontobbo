package com.buildnext.gontobbo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class FinalExamController {

    private static final int PASS_MARK = 70;

    private final ExamController exam;
    private final FinalResultRepository finals;
    private final CourseProgressRepository courses;

    public FinalExamController(ExamController exam, FinalResultRepository finals,
                               CourseProgressRepository courses) {
        this.exam = exam;
        this.finals = finals;
        this.courses = courses;
    }

    // same body as /exam/submit, but studentId is required.
    // Course students: only bought courses can be examined, and ALL of them must be passed.
    // Students without courses: all role skills are examined, overall 70% or more passes.
    @SuppressWarnings("unchecked")
    @PostMapping({"/api/roles/{id}/final-exam/submit", "/api/roles/{id}/finalexam/submit"})
    public Map<String, Object> submit(@PathVariable int id, @RequestBody Map<String, Object> body) {
        if (!(body.get("studentId") instanceof Number sn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId is required");
        }

        // the skills of this role
        List<String> roleSkills = new ArrayList<>();
        for (Map<String, Object> s : (List<Map<String, Object>>) exam.exam(id, null).get("sections")) {
            roleSkills.add(lower(s.get("skill")));
        }

        // the courses this student bought for this role
        List<String> bought = new ArrayList<>();
        for (CourseProgress c : courses.findByStudentIdOrderByIdAsc(sn.longValue())) {
            if (roleSkills.contains(lower(c.getSkill()))) {
                bought.add(lower(c.getSkill()));
            }
        }

        List<String> asked = new ArrayList<>();
        if (body.get("skills") instanceof List<?> list) {
            for (Object o : list) {
                asked.add(lower(o));
            }
        }

        if (!bought.isEmpty() && (asked.isEmpty() || !bought.containsAll(asked))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "You can only take the final exam for courses you bought");
        }
        if (bought.isEmpty() && !asked.isEmpty() && !asked.containsAll(roleSkills)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Without a course, the final exam must cover all skills");
        }

        Map<String, Object> graded = exam.submit(id, body);
        int overall = ((Number) graded.get("overallPercent")).intValue();

        List<String> passedSkills = new ArrayList<>();
        for (Map<String, Object> r : (List<Map<String, Object>>) graded.get("results")) {
            if (((Number) r.get("proficiencyPercent")).intValue() >= PASS_MARK) {
                passedSkills.add(lower(r.get("skill")));
            }
        }

        boolean passed = overall >= PASS_MARK && passedSkills.containsAll(bought);
        finals.save(new FinalResult(sn.longValue(), id, overall, passed));

        Map<String, Object> result = new LinkedHashMap<>(graded);
        result.put("passMark", PASS_MARK);
        result.put("passed", passed);
        return result;
    }

    private static String lower(Object o) {
        return String.valueOf(o).trim().toLowerCase(Locale.ROOT);
    }

    @GetMapping("/api/students/{id}/final-result")
    public Map<String, Object> latest(@PathVariable Long id) {
        List<FinalResult> list = finals.findByStudentIdOrderByCreatedAtDesc(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", id);
        if (list.isEmpty()) {
            result.put("taken", false);
            return result;
        }
        FinalResult f = list.get(0);
        result.put("taken", true);
        result.put("roleId", f.getRoleId());
        result.put("overallPercent", f.getOverallPercent());
        result.put("passed", f.isPassed());
        result.put("takenAt", f.getCreatedAt().toString());
        return result;
    }
}
