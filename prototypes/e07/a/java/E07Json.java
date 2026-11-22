import java.util.*;

/** Minimal JSON reader/writer (objects, arrays, strings without escapes beyond \" \\ \n, integers, booleans, null). */
public final class E07Json {
    private final String s; private int p;
    private E07Json(String s) { this.s = s; }

    public static Object parse(String text) {
        E07Json j = new E07Json(text);
        Object v = j.value(); j.ws();
        if (j.p != j.s.length()) throw new IllegalArgumentException("trailing data at " + j.p);
        return v;
    }

    private void ws() { while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++; }

    private Object value() {
        ws();
        if (p >= s.length()) throw new IllegalArgumentException("unexpected end");
        char c = s.charAt(p);
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>(); p++; ws();
            if (s.charAt(p) == '}') { p++; return m; }
            while (true) {
                ws(); String k = str(); ws(); expect(':'); m.put(k, value()); ws();
                if (s.charAt(p) == ',') { p++; continue; }
                expect('}'); return m;
            }
        }
        if (c == '[') {
            List<Object> l = new ArrayList<>(); p++; ws();
            if (s.charAt(p) == ']') { p++; return l; }
            while (true) {
                l.add(value()); ws();
                if (s.charAt(p) == ',') { p++; continue; }
                expect(']'); return l;
            }
        }
        if (c == '"') return str();
        if (s.startsWith("true", p)) { p += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p)) { p += 5; return Boolean.FALSE; }
        if (s.startsWith("null", p)) { p += 4; return null; }
        int st = p;
        if (c == '-') p++;
        while (p < s.length() && Character.isDigit(s.charAt(p))) p++;
        if (p == st || (p < s.length() && (s.charAt(p) == '.' || s.charAt(p) == 'e' || s.charAt(p) == 'E')))
            throw new IllegalArgumentException("only integers are allowed at " + st);
        return Long.parseLong(s.substring(st, p));
    }

    private void expect(char c) { if (p >= s.length() || s.charAt(p) != c) throw new IllegalArgumentException("expected " + c + " at " + p); p++; }

    private String str() {
        expect('"'); StringBuilder b = new StringBuilder();
        while (true) {
            char c = s.charAt(p++);
            if (c == '"') return b.toString();
            if (c == '\\') { char e = s.charAt(p++); b.append(e == 'n' ? '\n' : e); } else b.append(c);
        }
    }

    public static String write(Object v) {
        StringBuilder b = new StringBuilder(); w(b, v); return b.toString();
    }

    private static void w(StringBuilder b, Object v) {
        if (v == null) b.append("null");
        else if (v instanceof String str) b.append('"').append(str.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
        else if (v instanceof Map<?, ?> m) {
            b.append('{'); boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) { if (!first) b.append(','); first = false; w(b, e.getKey().toString()); b.append(':'); w(b, e.getValue()); }
            b.append('}');
        } else if (v instanceof Collection<?> c) {
            b.append('['); boolean first = true;
            for (Object o : c) { if (!first) b.append(','); first = false; w(b, o); }
            b.append(']');
        } else b.append(v);
    }
}
