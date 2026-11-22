// E-02 Java consumer (#17, disposable). JDK only, no dependencies.
// Loads all definitions in one format, validates them with the same rules.json as Godot,
// prints a summary and, with --expect, asserts every field value equals Godot's canonical dump.
// Build: javac -d build prototypes/e02/java/E02Load.java
// Run:   java -cp build E02Load --format=json|tres --data=<dir> --rules=<rules.json> [--expect=<godot dump>] [--dump=<file>]
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class E02Load {
    static final List<String> errors = new ArrayList<>();
    static Map<String, Object> rules;
    static Pattern idRe;

    record Def(String file, String kind, Map<String, Object> obj) {}

    public static void main(String[] argv) throws Exception {
        Map<String, String> a = new HashMap<>();
        for (String s : argv) { String[] kv = s.replaceFirst("^--", "").split("=", 2); a.put(kv[0], kv.length > 1 ? kv[1] : ""); }
        String fmt = a.getOrDefault("format", "json");
        Path dir = Path.of(a.get("data"));
        rules = asMap(new Json(Files.readString(Path.of(a.get("rules")))).value());
        idRe = Pattern.compile((String) rules.get("id_pattern"));
        long t0 = System.nanoTime();
        List<Def> defs = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> w = Files.walk(dir)) { files = w.filter(p -> p.toString().endsWith("." + fmt)).sorted().toList(); }
        for (Path p : files) {
            String rel = dir.relativize(p).toString().replace('\\', '/');
            try {
                Def d = fmt.equals("json") ? loadJson(p, rel) : loadTres(p, rel);
                if (d != null) defs.add(d);
            } catch (RuntimeException e) { err(rel, "-", "parse error: " + e.getMessage()); }
        }
        validate(defs);
        double ms = (System.nanoTime() - t0) / 1e6;
        if (!errors.isEmpty()) {
            errors.forEach(e -> System.out.println("E02 ERROR " + e));
            System.out.println("E02 FAIL format=" + fmt + " errors=" + errors.size());
            System.exit(1);
        }
        List<String> lines = new ArrayList<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (Def d : defs) {
            flatten(d.obj.get("id") + "|", d.obj, lines);
            counts.merge(d.kind, 1, Integer::sum);
            System.out.println("E02 DEF " + d.kind + " " + d.obj.get("id") + " (" + d.file + ")");
        }
        Collections.sort(lines);
        String text = String.join("\n", lines) + "\n";
        String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        System.out.printf(Locale.ROOT, "E02 OK java=%s format=%s defs=%d %s lines=%d sha256=%s load_ms=%.1f%n",
            Runtime.version(), fmt, defs.size(), counts, lines.size(), sha, ms);
        if (a.containsKey("dump")) Files.writeString(Path.of(a.get("dump")), text);
        if (a.containsKey("expect")) {
            List<String> want = Files.readAllLines(Path.of(a.get("expect")));
            Set<String> missing = new TreeSet<>(want); lines.forEach(missing::remove);
            Set<String> extra = new TreeSet<>(lines); want.forEach(extra::remove);
            if (!missing.isEmpty() || !extra.isEmpty()) {
                missing.forEach(l -> System.out.println("E02 MISMATCH godot-only " + l));
                extra.forEach(l -> System.out.println("E02 MISMATCH java-only " + l));
                System.exit(2);
            }
            System.out.println("E02 ASSERT OK: all " + want.size() + " field values equal the Godot dump " + a.get("expect"));
        }
    }

    static void err(String file, String field, String msg) { errors.add(file + ": " + field + ": " + msg); }

    @SuppressWarnings("unchecked")
    static Map<String, Object> asMap(Object o) { return (Map<String, Object>) o; }

    static Def loadJson(Path p, String rel) throws IOException {
        Object o = new Json(Files.readString(p)).value();
        if (!(o instanceof Map)) { err(rel, "-", "top level is not an object"); return null; }
        Map<String, Object> m = asMap(o);
        var match = m.get("id") instanceof String s ? idRe.matcher(s) : null;
        if (match == null || !match.find()) { err(rel, "id", "missing or not a namespaced id (" + idRe + ")"); return null; }
        return new Def(rel, match.group(1), m);
    }

    // shortcut: reads only the .tres subset Godot writes for these classes (strings, ints, typed arrays, sub-resources); upgrade if ADR-04 picks Resources and Java must read them.
    static Def loadTres(Path p, String rel) throws IOException {
        Map<String, Map<String, Object>> subs = new HashMap<>();
        Map<String, Object> cur = null, res = null;
        String kind = null;
        for (String line : Files.readAllLines(p)) {
            if (line.startsWith("[gd_resource")) {
                var m = Pattern.compile("script_class=\"(\\w+)\"").matcher(line);
                if (m.find()) kind = switch (m.group(1)) { case "ClassDef" -> "class"; case "SkillDef" -> "skill"; case "StatusDef" -> "status"; default -> null; };
            } else if (line.startsWith("[sub_resource")) {
                var m = Pattern.compile("id=\"([^\"]+)\"").matcher(line); m.find();
                cur = new LinkedHashMap<>(); subs.put(m.group(1), cur);
            } else if (line.equals("[resource]")) {
                cur = res = new LinkedHashMap<>();
            } else if (line.startsWith("[")) {
                cur = null;
            } else if (cur != null && line.contains(" = ")) {
                String[] kv = line.split(" = ", 2);
                if (!kv[0].equals("script")) cur.put(kv[0], new Tres(kv[1], subs).value());
            }
        }
        if (kind == null || res == null) { err(rel, "-", "not a ClassDef/SkillDef/StatusDef resource"); return null; }
        return new Def(rel, kind, res);
    }

    static void validate(List<Def> defs) {
        List<String[]> refs = new ArrayList<>();
        Map<String, String> seen = new HashMap<>();
        for (Def d : defs) {
            validateObj(d.file, d.kind, d.obj, "", refs);
            if (d.obj.get("id") instanceof String id) {
                if (seen.containsKey(id)) err(d.file, "id", "duplicate id " + id + " (also defined in " + seen.get(id) + ")");
                else seen.put(id, d.file);
            }
        }
        for (String[] r : refs) if (!seen.containsKey(r[2])) err(r[0], r[1], "unknown referenced id " + r[2]);
    }

    static void validateObj(String file, String kind, Map<String, Object> obj, String prefix, List<String[]> refs) {
        Map<String, Object> spec = asMap(asMap(rules.get("kinds")).get(kind));
        for (String k : obj.keySet()) if (!spec.containsKey(k)) err(file, prefix + k, "unknown field");
        for (var e : spec.entrySet()) {
            Map<String, Object> s = asMap(e.getValue());
            String path = prefix + e.getKey(), type = (String) s.get("type");
            Object v = obj.get(e.getKey());
            if (v == null || (v instanceof List<?> l && l.isEmpty())) {
                if (Boolean.TRUE.equals(s.get("required"))) err(file, path, "missing required field");
                continue;
            }
            switch (type) {
                case "int" -> {
                    Long n = v instanceof Long x ? x : v instanceof Double x && x == Math.floor(x) ? (Long) x.longValue() : null;
                    long min = (Long) s.get("min"), max = (Long) s.get("max");
                    if (n == null) err(file, path, "wrong type: expected int, got " + typeName(v));
                    else if (n < min || n > max) err(file, path, "out of range: " + n + " not in [" + min + ", " + max + "]");
                }
                case "string", "enum", "id" -> {
                    if (!(v instanceof String str)) err(file, path, "wrong type: expected string, got " + typeName(v));
                    else if (type.equals("enum") && !((List<?>) s.get("values")).contains(str)) err(file, path, "out of range: '" + str + "' not one of " + s.get("values"));
                    else if (type.equals("id")) {
                        if (!idRe.matcher(str).find()) err(file, path, "not a namespaced id: " + str);
                        else if (s.containsKey("ref")) refs.add(new String[]{file, path, str});
                    }
                }
                default -> { // string_list, id_list, object_list
                    if (!(v instanceof List<?> list)) { err(file, path, "wrong type: expected array, got " + typeName(v)); continue; }
                    for (int i = 0; i < list.size(); i++) {
                        Object item = list.get(i);
                        String ip = path + "[" + i + "]";
                        if (type.equals("object_list")) {
                            if (item instanceof Map) validateObj(file, (String) s.get("item"), asMap(item), ip + ".", refs);
                            else err(file, ip, "wrong type: expected object");
                        } else if (!(item instanceof String str)) err(file, ip, "wrong type: expected string, got " + typeName(item));
                        else if (type.equals("id_list")) refs.add(new String[]{file, ip, str});
                    }
                }
            }
        }
    }

    static String typeName(Object v) {
        return v instanceof String ? "String" : v instanceof Long ? "int" : v instanceof Double ? "float" : v instanceof List ? "Array" : v instanceof Map ? "Dictionary" : String.valueOf(v);
    }

    static void flatten(String prefix, Object v, List<String> out) {
        if (v instanceof Map<?, ?> m) {
            for (Object k : new TreeSet<>(m.keySet())) flatten(prefix + (prefix.endsWith("|") ? "" : ".") + k, m.get(k), out);
        } else if (v instanceof List<?> l) {
            for (int i = 0; i < l.size(); i++) flatten(prefix + "[" + i + "]", l.get(i), out);
        } else if (v instanceof Double d) {
            out.add(prefix + "=" + d.longValue());
        } else out.add(prefix + "=" + v);
    }

    /** Minimal recursive-descent JSON reader: objects, arrays, strings, numbers, true/false/null. */
    static class Json {
        final String s; int i;
        Json(String s) { this.s = s; }
        Object value() {
            ws();
            if (i >= s.length()) throw new IllegalStateException("unexpected end at offset " + i);
            char c = s.charAt(i);
            if (c == '{') {
                Map<String, Object> m = new LinkedHashMap<>(); i++; ws();
                if (peek('}')) { i++; return m; }
                do { ws(); String k = str(); ws(); expect(':'); m.put(k, value()); ws(); } while (opt(','));
                expect('}'); return m;
            }
            if (c == '[') {
                List<Object> l = new ArrayList<>(); i++; ws();
                if (peek(']')) { i++; return l; }
                do { l.add(value()); ws(); } while (opt(','));
                expect(']'); return l;
            }
            if (c == '"') return str();
            for (String lit : new String[]{"true", "false", "null"})
                if (s.startsWith(lit, i)) { i += lit.length(); return lit.equals("null") ? null : Boolean.valueOf(lit); }
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            String n = s.substring(st, i);
            if (n.isEmpty()) throw new IllegalStateException("unexpected '" + c + "' at line " + line());
            return n.matches("-?\\d+") ? (Object) Long.parseLong(n) : (Object) Double.parseDouble(n);
        }
        String str() {
            expect('"'); StringBuilder b = new StringBuilder();
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\') {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n' -> b.append('\n'); case 't' -> b.append('\t'); case 'r' -> b.append('\r');
                        case 'b' -> b.append('\b'); case 'f' -> b.append('\f');
                        case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                        default -> b.append(e);
                    }
                } else b.append(c);
            }
            i++; return b.toString();
        }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        boolean peek(char c) { return i < s.length() && s.charAt(i) == c; }
        boolean opt(char c) { ws(); if (peek(c)) { i++; return true; } return false; }
        void expect(char c) { ws(); if (!peek(c)) throw new IllegalStateException("expected '" + c + "' at line " + line()); i++; }
        int line() { return (int) s.substring(0, Math.min(i, s.length())).chars().filter(x -> x == '\n').count() + 1; }
    }

    /** Value reader for the Godot text-resource subset used here: "str", &"name", ints, floats, [..], Array[T]([..]), SubResource("id"). */
    static class Tres extends Json {
        final Map<String, Map<String, Object>> subs;
        Tres(String s, Map<String, Map<String, Object>> subs) { super(s); this.subs = subs; }
        @Override Object value() {
            ws();
            if (s.startsWith("&\"", i)) { i++; return str(); }
            if (s.startsWith("Array[", i)) { i = s.indexOf("](", i) + 2; Object l = value(); expect(')'); return l; }
            if (s.startsWith("SubResource(", i)) { i += 12; String id = str(); expect(')'); return subs.get(id); }
            if (s.startsWith("ExtResource(", i)) { i += 12; String id = str(); expect(')'); return "ExtResource:" + id; }
            return super.value();
        }
    }
}
