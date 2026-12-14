package com.buildnext.gontobbo;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RoleController {

    @GetMapping("/api/roles")
    public List<Map<String, Object>> roles() {
        return List.of(
            Map.of("id", 1, "name", "Junior Web Developer"),
            Map.of("id", 2, "name", "Data Analyst"),
            Map.of("id", 3, "name", "Digital Marketer")
        );
    }
}
