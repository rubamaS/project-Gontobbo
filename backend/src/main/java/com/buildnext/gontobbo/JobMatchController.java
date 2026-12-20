package com.buildnext.gontobbo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class JobMatchController {

    private static final Map<Integer, String> ROLE_NAMES = Map.of(
        1, "Junior Web Developer",
        2, "Data Analyst",
        3, "Digital Marketer"
    );

    private final List<Map<String, String>> jobs = new ArrayList<>();
    private final CvRepository cvs;
    private final AiController ai;

    public JobMatchController(CvRepository cvs, AiController ai) throws IOException {
        this.cvs = cvs;
        this.ai = ai;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new ClassPathResource("data/jobs.csv").getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = r.readLine();
            while (headerLine != null && headerLine.isBlank()) {
                headerLine = r.readLine();
            }
            if (headerLine == null) {
                return;
            }
            List<String> header = splitCsv(headerLine.replace("\uFEFF", ""));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> cells = splitCsv(line);
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < header.size() && i < cells.size(); i++) {
                    row.put(header.get(i).trim(), cells.get(i).trim());
                }
                jobs.add(row);
            }
        }
    }

    private static List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }

    private static boolean has(String text, String skill) {
        String s = skill.toLowerCase(Locale.ROOT).trim();
        if (s.isEmpty()) {
            return false;
        }
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(s) + "(?![a-z0-9])").matcher(text).find();
    }

    // body: {"cvId":1,"roleId":1,"skills":["HTML","Git"],"limit":5}  (cvId and/or skills; roleId and limit optional)
    @PostMapping("/api/jobs/match")
    public Map<String, Object> match(@RequestBody Map<String, Object> body) {
        String text = "";
        if (body.get("cvId") instanceof Number cn) {
            Cv cv = cvs.findById(cn.longValue())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No CV with this id"));
            text = cv.getText();
        }
        if (body.get("skills") instanceof List<?> list) {
            for (Object o : list) {
                text = text + " ; " + o;
            }
        }
        text = text.toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cvId or skills is required");
        }

        String roleName = null;
        if (body.get("roleId") instanceof Number rn) {
            roleName = ROLE_NAMES.get(rn.intValue());
            if (roleName == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No jobs for this role");
            }
        }
        int limit = 5;
        if (body.get("limit") instanceof Number ln) {
            limit = Math.max(1, Math.min(10, ln.intValue()));
        }

        List<Map<String, Object>> matches = new ArrayList<>();
        for (Map<String, String> job : jobs) {
            if (roleName != null && !roleName.equals(job.get("role"))) {
                continue;
            }
            String raw = job.getOrDefault("skills_required", "");
            List<String> matched = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (String s : raw.split(";")) {
                String skill = s.trim();
                if (skill.isEmpty()) {
                    continue;
                }
                if (has(text, skill)) {
                    matched.add(skill);
                } else {
                    missing.add(skill);
                }
            }
            int total = matched.size() + missing.size();
            if (total == 0) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("jobTitle", job.get("job_title"));
            item.put("company", job.get("company"));
            item.put("location", job.get("location"));
            item.put("matchPercent", Math.round(matched.size() * 100.0 / total));
            item.put("matchedSkills", matched);
            item.put("missingSkills", missing);
            item.put("url", job.get("source_url"));
            matches.add(item);
        }

        matches.sort((a, b) ->
            ((Number) b.get("matchPercent")).intValue() - ((Number) a.get("matchPercent")).intValue());
        List<Map<String, Object>> top = new ArrayList<>(matches.subList(0, Math.min(limit, matches.size())));

        // short AI advice on the skills most often missing in the best jobs (skipped quietly if AI is down)
        String advice = null;
        Map<String, Integer> freq = new LinkedHashMap<>();
        for (Map<String, Object> m : top) {
            for (Object o : (List<?>) m.get("missingSkills")) {
                freq.merge(String.valueOf(o), 1, Integer::sum);
            }
        }
        if (!freq.isEmpty()) {
            List<String> names = new ArrayList<>(freq.keySet());
            names.sort((a, b) -> freq.get(b) - freq.get(a));
            String list = String.join(", ", names.subList(0, Math.min(4, names.size())));
            try {
                advice = ai.ask("A student matches some job ads but often lacks these skills: " + list
                    + ". Write 2 short sentences of advice on what to learn first. Plain text only, no markdown.").trim();
            } catch (RuntimeException e) {
                advice = null;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", roleName);
        result.put("jobsChecked", jobs.size());
        result.put("matches", top);
        result.put("advice", advice);
        return result;
    }
}
