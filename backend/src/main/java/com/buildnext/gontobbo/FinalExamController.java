package com.buildnext.gontobbo;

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
public class FinalExamController {

    private static final int PASS_MARK = 70;

    private final ExamController exam;
    private final FinalResultRepository finals;

    public FinalExamController(ExamController exam, FinalResultRepository finals) {
        this.exam = exam;
        this.finals = finals;
    }

    // same body as /exam/submit, but studentId is required.
    // overall 70% or more = passed = visible to companies
    @PostMapping("/api/roles/{id}/final-exam/submit")
    public Map<String, Object> submit(@PathVariable int id, @RequestBody Map<String, Object> body) {
        if (!(body.get("studentId") instanceof Number sn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId is required");
        }
        Map<String, Object> graded = exam.submit(id, body);
        int overall = ((Number) graded.get("overallPercent")).intValue();
        boolean passed = overall >= PASS_MARK;
        finals.save(new FinalResult(sn.longValue(), id, overall, passed));

        Map<String, Object> result = new LinkedHashMap<>(graded);
        result.put("passMark", PASS_MARK);
        result.put("passed", passed);
        return result;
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
