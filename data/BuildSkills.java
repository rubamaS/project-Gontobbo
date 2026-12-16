import java.nio.file.*;
import java.util.*;

public class BuildSkills {

    static List<String> parse(String line) {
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

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(args[0]));
        lines.set(0, lines.get(0).replace("\uFEFF", ""));
        List<String> header = parse(lines.get(0));
        int roleIdx = header.indexOf("role");
        int skillIdx = header.indexOf("skills_required");

        Map<String, Integer> ads = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> counts = new LinkedHashMap<>();
        Map<String, String> display = new HashMap<>();

        for (int n = 1; n < lines.size(); n++) {
            if (lines.get(n).isBlank()) continue;
            List<String> cols = parse(lines.get(n));
            if (cols.size() <= Math.max(roleIdx, skillIdx)) continue;
            String role = cols.get(roleIdx).trim();
            ads.merge(role, 1, Integer::sum);
            Map<String, Integer> roleCounts = counts.computeIfAbsent(role, k -> new LinkedHashMap<>());
            Set<String> seen = new HashSet<>();
            for (String s : cols.get(skillIdx).split(";")) {
                String name = s.trim();
                if (name.isEmpty()) continue;
                String key = name.toLowerCase();
                display.putIfAbsent(key, name);
                if (seen.add(key)) roleCounts.merge(display.get(key), 1, Integer::sum);
            }
        }

        StringBuilder json = new StringBuilder("{\n");
        int r = 0;
        for (String role : counts.keySet()) {
            List<Map.Entry<String, Integer>> list = new ArrayList<>(counts.get(role).entrySet());
            list.sort((a, b) -> b.getValue() - a.getValue());
            json.append("  \"").append(esc(role)).append("\": {\n");
            json.append("    \"ads_analysed\": ").append(ads.get(role)).append(",\n");
            json.append("    \"skills\": [\n");
            for (int i = 0; i < list.size(); i++) {
                json.append("      {\"skill\": \"").append(esc(list.get(i).getKey()))
                    .append("\", \"ads_mentioning\": ").append(list.get(i).getValue()).append("}");
                json.append(i < list.size() - 1 ? ",\n" : "\n");
            }
            json.append("    ]\n  }").append(++r < counts.size() ? ",\n" : "\n");
        }
        json.append("}\n");
        Files.writeString(Paths.get(args[1]), json.toString());
        System.out.println("Wrote " + args[1] + " with ads per role: " + ads);
    }
}