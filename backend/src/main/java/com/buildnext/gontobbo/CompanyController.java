package com.buildnext.gontobbo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CompanyController {

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    private final FinalResultRepository finals;
    private final StudentRepository students;
    private final CvRepository cvs;
    private final ExamResultRepository results;

    public CompanyController(FinalResultRepository finals, StudentRepository students,
                             CvRepository cvs, ExamResultRepository results) {
        this.finals = finals;
        this.students = students;
        this.cvs = cvs;
        this.results = results;
    }

    // only students who passed the final exam; no email or full name until the company pays the contact fee
    @GetMapping("/api/companies/candidates")
    public Map<String, Object> candidates(
            @RequestParam(required = false) Integer roleId,
            @RequestParam(required = false) String skill) {

        String q = skill == null ? "" : skill.trim().toLowerCase(Locale.ROOT);
        Set<Long> seen = new HashSet<>();
        List<Map<String, Object>> list = new ArrayList<>();

        for (FinalResult f : finals.findByPassedTrueOrderByOverallPercentDesc()) {
            if (roleId != null && f.getRoleId() != roleId.intValue()) {
                continue;
            }
            if (!seen.add(f.getStudentId())) {
                continue;
            }
            Student s = students.findById(f.getStudentId()).orElse(null);
            if (s == null) {
                continue;
            }

            Map<String, Integer> latest = new LinkedHashMap<>();
            for (ExamResult r : results.findByStudentIdOrderByCreatedAtDesc(s.getId())) {
                latest.putIfAbsent(r.getSkill(), r.getScore());
            }

            if (!q.isEmpty()) {
                boolean ok = false;
                for (String k : latest.keySet()) {
                    if (k.toLowerCase(Locale.ROOT).contains(q)) {
                        ok = true;
                    }
                }
                if (!ok) {
                    for (Cv cv : cvs.findByStudentIdOrderByCreatedAtDesc(s.getId())) {
                        if (cv.getText().toLowerCase(Locale.ROOT).contains(q)) {
                            ok = true;
                            break;
                        }
                    }
                }
                if (!ok) {
                    continue;
                }
            }

            List<Map<String, Object>> skills = new ArrayList<>();
            for (Map.Entry<String, Integer> e : latest.entrySet()) {
                Map<String, Object> sk = new LinkedHashMap<>();
                sk.put("skill", e.getKey());
                sk.put("proficiencyPercent", e.getValue());
                skills.add(sk);
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studentId", s.getId());
            item.put("name", shortName(s.getName()));
            item.put("role", ROLE_NAMES.getOrDefault(f.getRoleId(), "Unknown"));
            item.put("overallPercent", f.getOverallPercent());
            item.put("skills", skills);
            list.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", list.size());
        result.put("candidates", list);
        return result;
    }

    // contact fee: 25-50% of one month's salary. DEMO payment, no real money.
    // body: {"studentId":1,"monthlySalary":40000,"feePercent":30,"company":"ABC Ltd"}
    @PostMapping("/api/companies/contact")
    public Map<String, Object> contact(@RequestBody Map<String, Object> body) {
        Student s = passedStudent(body);
        double salary = salary(body);
        int pct = 25;
        if (body.get("feePercent") instanceof Number p) {
            pct = Math.max(25, Math.min(50, p.intValue()));
        }
        double fee = Math.round(salary * pct) / 100.0;
        Map<String, Object> result = receipt(body, s, fee, "Contact fee: " + pct + "% of one month's salary");
        result.put("email", s.getEmail());
        return result;
    }

    // hiring fee: one month's salary. DEMO payment.
    // body: {"studentId":1,"monthlySalary":40000,"company":"ABC Ltd"}
    @PostMapping("/api/companies/hire")
    public Map<String, Object> hire(@RequestBody Map<String, Object> body) {
        Student s = passedStudent(body);
        double salary = salary(body);
        return receipt(body, s, salary, "Hiring fee: one month's salary");
    }

    private Map<String, Object> receipt(Map<String, Object> body, Student s, double fee, String rule) {
        Object c = body.get("company");
        String company = c == null || String.valueOf(c).isBlank() ? "Company" : String.valueOf(c).trim();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "paid");
        result.put("demo", true);
        result.put("transactionId", "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        result.put("company", company);
        result.put("studentId", s.getId());
        result.put("studentName", s.getName());
        result.put("feeAmount", fee);
        result.put("feeRule", rule);
        result.put("paidAt", Instant.now().toString());
        return result;
    }

    private Student passedStudent(Map<String, Object> body) {
        if (!(body.get("studentId") instanceof Number n)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId is required");
        }
        Long id = n.longValue();
        Student s = students.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No student with this id"));
        boolean passed = false;
        for (FinalResult f : finals.findByStudentIdOrderByCreatedAtDesc(id)) {
            if (f.isPassed()) {
                passed = true;
                break;
            }
        }
        if (!passed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This student has not passed the final exam");
        }
        return s;
    }

    private static double salary(Map<String, Object> body) {
        if (!(body.get("monthlySalary") instanceof Number n) || n.doubleValue() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "monthlySalary must be a number above 0");
        }
        return n.doubleValue();
    }

    private static String shortName(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length < 2) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }
}
