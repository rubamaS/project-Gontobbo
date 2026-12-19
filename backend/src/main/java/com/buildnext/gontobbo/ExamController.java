package com.buildnext.gontobbo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class ExamController {

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    private final Map<String, Object> data;
    private final GradeController grader;
    private final ExamResultRepository examResults;
    private final StudentRepository students;

    // Our own pool of threads so several AI gradings can run at the same time
    private final ExecutorService gradingPool = Executors.newFixedThreadPool(8, r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    @SuppressWarnings("unchecked")
    public ExamController(GradeController grader, ExamResultRepository examResults, StudentRepository students) throws IOException {
        this.grader = grader;
        this.examResults = examResults;
        this.students = students;
        try (InputStream in = new ClassPathResource("data/exam.json").getInputStream()) {
            this.data = JsonMapper.builder().build().readValue(in, Map.class);
        }
        // extra questions: add new skills to existing roles, or add whole new roles
        try (InputStream in2 = new ClassPathResource("data/exam-extra.json").getInputStream()) {
            Map<String, Object> extra = JsonMapper.builder().build().readValue(in2, Map.class);
            for (Map.Entry<String, Object> e : extra.entrySet()) {
                Object existing = this.data.get(e.getKey());
                if (existing instanceof Map && e.getValue() instanceof Map) {
                    ((Map<String, Object>) existing).putAll((Map<String, Object>) e.getValue());
                } else {
                    this.data.put(e.getKey(), e.getValue());
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> examFor(int id) {
        String role = ROLE_NAMES.get(id);
        if (role == null || !data.containsKey(role)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No exam for this role yet");
        }
        return (Map<String, Object>) data.get(role);
    }

    private static List<String> parseSkills(String csv, Map<String, Object> exam) {
        List<String> out = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            out.addAll(exam.keySet());
            return out;
        }
        for (String s : csv.split(",")) {
            String name = s.trim();
            for (String known : exam.keySet()) {
                if (known.equalsIgnoreCase(name) && !out.contains(known)) {
                    out.add(known);
                }
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/api/roles/{id}/exam")
    public Map<String, Object> exam(@PathVariable int id, @RequestParam(required = false) String skills) {
        Map<String, Object> exam = examFor(id);
        List<Map<String, Object>> sections = new ArrayList<>();
        for (String skill : parseSkills(skills, exam)) {
            Map<String, Object> e = (Map<String, Object>) exam.get(skill);

            List<Map<String, Object>> mcq = new ArrayList<>();
            for (Map<String, Object> q : (List<Map<String, Object>>) e.get("mcq")) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", q.get("id"));
                item.put("question", q.get("question"));
                item.put("options", q.get("options"));
                mcq.add(item);
            }

            Map<String, Object> c = (Map<String, Object>) e.get("creative");
            Map<String, Object> creative = new LinkedHashMap<>();
            creative.put("id", c.get("id"));
            creative.put("question", c.get("question"));

            Map<String, Object> section = new LinkedHashMap<>();
            section.put("skill", skill);
            section.put("mcq", mcq);
            section.put("creative", creative);
            sections.add(section);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", ROLE_NAMES.get(id));
        result.put("sections", sections);
        return result;
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/api/roles/{id}/exam/submit")
    public Map<String, Object> submit(@PathVariable int id, @RequestBody Map<String, Object> body) {
        Map<String, Object> exam = examFor(id);

        // optional: if a studentId is sent, the results are saved for that student
        Long studentId = null;
        if (body.get("studentId") instanceof Number sn) {
            studentId = sn.longValue();
            if (!students.existsById(studentId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No student with this id");
            }
        }

        Map<String, Integer> picks = new HashMap<>();
        if (body.get("mcqAnswers") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m && m.get("id") != null && m.get("choice") instanceof Number n) {
                    int choice = n.intValue();
                    if (choice < 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid answer choice");
                    }
                    picks.put(String.valueOf(m.get("id")), choice);
                }
            }
        }

        Map<String, String> written = new HashMap<>();
        if (body.get("creativeAnswers") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m && m.get("id") != null && m.get("answer") != null) {
                    written.put(String.valueOf(m.get("id")), String.valueOf(m.get("answer")));
                }
            }
        }

        String csv = null;
        if (body.get("skills") instanceof List<?> sl) {
            List<String> names = new ArrayList<>();
            for (Object s : sl) {
                names.add(String.valueOf(s));
            }
            csv = String.join(",", names);
        }

        List<String> skillList = parseSkills(csv, exam);

        // Start all AI grading at the same time instead of one after another
        Map<String, CompletableFuture<Map<String, Object>>> grading = new HashMap<>();
        for (String skill : skillList) {
            Map<String, Object> e = (Map<String, Object>) exam.get(skill);
            Map<String, Object> c = (Map<String, Object>) e.get("creative");
            String answer = written.getOrDefault(String.valueOf(c.get("id")), "");
            if (!answer.isBlank()) {
                grading.put(skill, CompletableFuture.supplyAsync(() -> grader.grade(Map.of(
                    "skill", skill,
                    "question", c.get("question"),
                    "rubric", c.get("rubric"),
                    "answer", answer)), gradingPool));
            }
        }

        List<Map<String, Object>> results = new ArrayList<>();
        double sum = 0;
        for (String skill : skillList) {
            Map<String, Object> e = (Map<String, Object>) exam.get(skill);

            List<Map<String, Object>> mcq = (List<Map<String, Object>>) e.get("mcq");
            int correct = 0;
            for (Map<String, Object> q : mcq) {
                Integer pick = picks.get(String.valueOf(q.get("id")));
                if (pick != null && pick.intValue() == ((Number) q.get("answer")).intValue()) {
                    correct++;
                }
            }
            int mcqPercent = (int) Math.round(correct * 100.0 / mcq.size());

            int creativeScore = 0;
            String feedback = "No written answer was submitted.";
            CompletableFuture<Map<String, Object>> future = grading.get(skill);
            if (future != null) {
                try {
                    Map<String, Object> g = future.join();
                    creativeScore = ((Number) g.get("score")).intValue();
                    feedback = String.valueOf(g.get("feedback"));
                } catch (RuntimeException ex) {
                    throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "AI grading is temporarily unavailable. Please submit again later.");
                }
            }

            int proficiency = (int) Math.round(0.4 * mcqPercent + 0.6 * creativeScore);
            String level = proficiency >= 70 ? "Strong" : proficiency >= 40 ? "Partial" : "Weak";
            sum += proficiency;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", skill);
            item.put("mcqCorrect", correct);
            item.put("mcqTotal", mcq.size());
            item.put("mcqPercent", mcqPercent);
            item.put("creativeScore", creativeScore);
            item.put("feedback", feedback);
            item.put("proficiencyPercent", proficiency);
            item.put("level", level);
            results.add(item);
        }

        // save the results only after all grading worked, so nothing half-saved is left behind
        boolean saved = false;
        if (studentId != null) {
            for (Map<String, Object> r : results) {
                examResults.save(new ExamResult(
                    studentId,
                    String.valueOf(r.get("skill")),
                    ((Number) r.get("proficiencyPercent")).intValue()));
            }
            saved = !results.isEmpty();
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", ROLE_NAMES.get(id));
        result.put("overallPercent", results.isEmpty() ? 0 : (int) Math.round(sum / results.size()));
        result.put("saved", saved);
        result.put("results", results);
        return result;
    }
}