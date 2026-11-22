import java.nio.file.*;
import java.util.*;

/**
 * Test harness for the Java rules.
 *   cases   <content.json> <cases.json>            run the named cases, print PASS/FAIL, exit 1 on any FAIL
 *   vectors <content.json> <vectors.json> <out>   run vectors, write "id|events|hash" lines
 *   replay  <content.json> <golden.json> <n>      replay the golden combat n times, print hashes
 */
public final class E07Cli {
    @SuppressWarnings("unchecked")
    static Map<String, Object> obj(String path) throws Exception { return (Map<String, Object>) E07Json.parse(Files.readString(Path.of(path))); }

    /** Runs setup + commands; returns [events joined by ';', final hash]. */
    @SuppressWarnings("unchecked")
    static String[] run(E07Rules rules, Map<String, Object> vec) {
        E07Rules.State s = rules.create((Map<String, Object>) vec.get("setup"));
        List<String> all = new ArrayList<>();
        for (Object co : (List<Object>) vec.get("commands")) {
            Map<String, Object> c = (Map<String, Object>) co;
            all.addAll(rules.apply(s, (String) c.get("skill"), ((Number) c.get("target")).intValue()));
        }
        return new String[] { String.join(";", all), E07Rules.hash(s) };
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        E07Rules rules = new E07Rules(obj(a[1]));
        switch (a[0]) {
            case "cases" -> {
                int fail = 0;
                for (Object o : (List<Object>) obj(a[2]).get("cases")) {
                    Map<String, Object> c = (Map<String, Object>) o;
                    String got = run(rules, c)[0];
                    String want = String.join(";", (List<String>) c.get("expect_events"));
                    boolean ok = got.equals(want);
                    if (!ok) fail++;
                    System.out.println((ok ? "PASS " : "FAIL ") + c.get("name") + (ok ? "" : "  got=" + got + "  want=" + want));
                }
                System.out.println("java cases: " + fail + " failed");
                System.exit(fail == 0 ? 0 : 1);
            }
            case "vectors" -> {
                StringBuilder out = new StringBuilder();
                for (Object o : (List<Object>) obj(a[2]).get("vectors")) {
                    Map<String, Object> v = (Map<String, Object>) o;
                    String[] r = run(rules, v);
                    out.append(v.get("id")).append('|').append(r[0]).append('|').append(r[1]).append('\n');
                }
                Files.writeString(Path.of(a[3]), out.toString());
            }
            case "replay" -> {
                Map<String, Object> g = obj(a[2]);
                for (int k = 0; k < Integer.parseInt(a[3]); k++) System.out.println("replay " + (k + 1) + " " + run(rules, g)[1]);
            }
            default -> throw new IllegalArgumentException(a[0]);
        }
    }
}
