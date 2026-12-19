package com.buildnext.gontobbo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CompareController {

    // words in a CV that count as having a skill (lowercase skill name -> words to look for)
    private static final Map<String, List<String>> KEYWORDS = Map.ofEntries(
        Map.entry("javascript", List.of("javascript", "js", "es6", "typescript", "react", "node.js", "nodejs", "jquery", "vue", "angular", "next.js")),
        Map.entry("css", List.of("css", "css3", "tailwind", "bootstrap", "sass", "scss")),
        Map.entry("html", List.of("html", "html5")),
        Map.entry("php", List.of("php", "laravel")),
        Map.entry("git", List.of("git", "github", "gitlab", "version control")),
        Map.entry("react", List.of("react", "react.js", "reactjs", "next.js", "redux")),
        Map.entry("mysql", List.of("mysql")),
        Map.entry("laravel", List.of("laravel")),
        Map.entry("wordpress", List.of("wordpress", "elementor", "woocommerce")),
        Map.entry("python", List.of("python", "django", "flask", "fastapi", "pandas")),
        Map.entry("excel", List.of("excel", "spreadsheet", "spreadsheets", "google sheets", "pivot table", "pivot tables", "vlookup")),
        Map.entry("sql", List.of("sql", "mysql", "postgresql", "postgres", "sqlite", "mssql", "sql server", "oracle")),
        Map.entry("power bi", List.of("power bi", "powerbi", "power-bi")),
        Map.entry("tableau", List.of("tableau")),
        Map.entry("database management", List.of("database", "databases", "dbms", "sql", "mysql", "postgresql", "postgres", "mongodb", "oracle")),
        Map.entry("data analysis", List.of("data analysis", "data analytics", "data analyst", "analyzing data", "analysing data", "statistical analysis", "pandas", "data visualization")),
        Map.entry("content and copywriting", List.of("copywriting", "copywriter", "content writing", "content creation", "content marketing", "content strategy", "content calendar", "blog writing", "blogging")),
        Map.entry("social media and paid ads", List.of("social media", "facebook ads", "meta ads", "instagram ads", "google ads", "paid ads", "paid campaign", "paid campaigns", "ppc", "tiktok ads", "linkedin ads", "facebook marketing", "instagram marketing")),
        Map.entry("seo", List.of("seo", "search engine optimization", "search engine optimisation", "keyword research", "on-page", "off-page")),
        Map.entry("analytics", List.of("analytics", "google analytics", "ga4", "search console", "looker studio", "data studio", "campaign reporting")),
        Map.entry("marketing fundamentals", List.of("digital marketing", "marketing strategy", "marketing campaign", "marketing campaigns", "marketing", "brand", "branding", "market research", "email marketing", "lead generation"))
    );

    private final CvRepository cvs;
    private final SkillController skillController;

    public CompareController(CvRepository cvs, SkillController skillController) {
        this.cvs = cvs;
        this.skillController = skillController;
    }

    // compares a saved CV with the top skills of a role and lists what is matched and what is lacking
    @SuppressWarnings("unchecked")
    @GetMapping("/api/compare")
    public Map<String, Object> compare(
            @RequestParam("cvId") Long cvId,
            @RequestParam("roleId") int roleId) {

        Cv cv = cvs.findById(cvId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No CV with this id"));

        Map<String, Object> role = skillController.skills(roleId);
        List<Map<String, Object>> roleSkills = (List<Map<String, Object>>) role.get("skills");

        String text = cv.getText().toLowerCase(Locale.ROOT);

        List<Map<String, Object>> matched = new ArrayList<>();
        List<Map<String, Object>> lacking = new ArrayList<>();

        for (Map<String, Object> s : roleSkills) {
            String name = String.valueOf(s.get("skill"));
            String key = name.toLowerCase(Locale.ROOT);
            List<String> words = KEYWORDS.getOrDefault(key, List.of(key));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skill", name);
            item.put("importancePercent", s.get("importancePercent"));

            if (hasAny(text, words)) {
                matched.add(item);
            } else {
                lacking.add(item);
            }
        }

        int total = roleSkills.size();
        long matchPercent = total == 0 ? 0 : Math.round(matched.size() * 100.0 / total);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cvId", cv.getId());
        result.put("studentId", cv.getStudentId());
        result.put("role", role.get("role"));
        result.put("matchPercent", matchPercent);
        result.put("matched", matched);
        result.put("lacking", lacking);
        return result;
    }

    private boolean hasAny(String text, List<String> words) {
        for (String w : words) {
            Pattern p = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(w) + "(?![a-z0-9])");
            if (p.matcher(text).find()) {
                return true;
            }
        }
        return false;
    }
}
