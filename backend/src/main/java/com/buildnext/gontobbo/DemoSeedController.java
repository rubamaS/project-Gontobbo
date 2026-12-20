package com.buildnext.gontobbo;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoSeedController {

    private final StudentRepository students;
    private final ExamResultRepository results;
    private final FinalResultRepository finals;

    public DemoSeedController(StudentRepository students, ExamResultRepository results, FinalResultRepository finals) {
        this.students = students;
        this.results = results;
        this.finals = finals;
    }

    // DEMO ONLY: adds sample students who passed the final exam, so the company search has candidates
    @PostMapping("/api/demo/seed")
    public Map<String, Object> seed() {
        Object[][] data = {
            {"Mim Khan", "mim.demo@example.com", 1, new String[] {"HTML", "CSS", "JavaScript"}, new int[] {88, 82, 76}},
            {"Rafi Ahmed", "rafi.demo@example.com", 1, new String[] {"JavaScript", "Git"}, new int[] {79, 85}},
            {"Nusrat Jahan", "nusrat.demo@example.com", 2, new String[] {"SQL", "Excel", "Power BI"}, new int[] {90, 84, 73}},
            {"Tanvir Hasan", "tanvir.demo@example.com", 3, new String[] {"SEO", "Analytics"}, new int[] {81, 77}}
        };

        int created = 0;
        for (Object[] row : data) {
            String name = (String) row[0];
            String email = (String) row[1];
            int roleId = (Integer) row[2];
            String[] skills = (String[]) row[3];
            int[] scores = (int[]) row[4];

            Student s = students.findByEmail(email).orElseGet(() -> students.save(new Student(name, email)));
            if (!finals.findByStudentIdOrderByCreatedAtDesc(s.getId()).isEmpty()) {
                continue;
            }
            int sum = 0;
            for (int i = 0; i < skills.length; i++) {
                results.save(new ExamResult(s.getId(), skills[i], scores[i]));
                sum += scores[i];
            }
            finals.save(new FinalResult(s.getId(), roleId, Math.round((float) sum / skills.length), true));
            created++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("demo", true);
        result.put("created", created);
        return result;
    }
}
