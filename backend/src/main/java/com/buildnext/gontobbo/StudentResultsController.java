package com.buildnext.gontobbo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class StudentResultsController {

    private final StudentRepository students;
    private final ExamResultRepository examResults;

    public StudentResultsController(StudentRepository students, ExamResultRepository examResults) {
        this.students = students;
        this.examResults = examResults;
    }

    // all saved exam results of one student, newest first
    @GetMapping("/api/students/{id}/results")
    public Map<String, Object> results(@PathVariable Long id) {
        if (!students.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No student with this id");
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (ExamResult r : examResults.findByStudentIdOrderByCreatedAtDesc(id)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", r.getSkill());
            item.put("proficiencyPercent", r.getScore());
            item.put("takenAt", r.getCreatedAt().toString());
            list.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", id);
        result.put("results", list);
        return result;
    }
}