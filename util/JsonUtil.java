package util;

import java.util.*;

/**
 * Custom JSON serializer and parser — no external libraries.
 * Uses a recursive-descent parser with a shared position index.
 */
public class JsonUtil {

    // ── Parser state (thread-safe via synchronized entry points) ──────────
    private static int pos;

    // ═══════════════════════════════════════════════════════════════════════
    //  Public deserialization helpers
    // ═══════════════════════════════════════════════════════════════════════

    /** Parse a JSON object string into a Map<String, Object>. */
    public static synchronized Map<String, Object> fromJson(String json) {
        if (json == null || json.trim().isEmpty()) return new LinkedHashMap<>();
        pos = 0;
        skipWhitespace(json);
        return parseObject(json);
    }

    /** Parse a JSON array string into a List of Maps. */
    public static synchronized List<Map<String, Object>> fromJsonArray(String json) {
        if (json == null || json.trim().isEmpty()) return new ArrayList<>();
        pos = 0;
        skipWhitespace(json);
        List<Object> raw = parseArray(json);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object o : raw) {
            if (o instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) o;
                result.add(m);
            }
        }
        return result;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Recursive descent parser
    // ═══════════════════════════════════════════════════════════════════════

    private static Map<String, Object> parseObject(String s) {
        Map<String, Object> map = new LinkedHashMap<>();
        // expect '{'
        if (pos < s.length() && s.charAt(pos) == '{') pos++;
        skipWhitespace(s);
        if (pos < s.length() && s.charAt(pos) == '}') { pos++; return map; }

        while (pos < s.length()) {
            skipWhitespace(s);
            if (pos >= s.length() || s.charAt(pos) == '}') { if (pos < s.length()) pos++; break; }

            String key = parseString(s);
            skipWhitespace(s);
            if (pos < s.length() && s.charAt(pos) == ':') pos++;
            skipWhitespace(s);
            Object value = parseValue(s);
            map.put(key, value);

            skipWhitespace(s);
            if (pos < s.length() && s.charAt(pos) == ',') { pos++; }
            else if (pos < s.length() && s.charAt(pos) == '}') { pos++; break; }
        }
        return map;
    }

    private static List<Object> parseArray(String s) {
        List<Object> list = new ArrayList<>();
        if (pos < s.length() && s.charAt(pos) == '[') pos++;
        skipWhitespace(s);
        if (pos < s.length() && s.charAt(pos) == ']') { pos++; return list; }

        while (pos < s.length()) {
            skipWhitespace(s);
            if (pos >= s.length() || s.charAt(pos) == ']') { if (pos < s.length()) pos++; break; }

            list.add(parseValue(s));
            skipWhitespace(s);
            if (pos < s.length() && s.charAt(pos) == ',') { pos++; }
            else if (pos < s.length() && s.charAt(pos) == ']') { pos++; break; }
        }
        return list;
    }

    private static Object parseValue(String s) {
        skipWhitespace(s);
        if (pos >= s.length()) return null;
        char c = s.charAt(pos);
        if (c == '"')  return parseString(s);
        if (c == '{')  return parseObject(s);
        if (c == '[')  return parseArray(s);
        if (c == 't')  { pos += 4; return Boolean.TRUE; }
        if (c == 'f')  { pos += 5; return Boolean.FALSE; }
        if (c == 'n')  { pos += 4; return null; }
        if (c == '-' || Character.isDigit(c)) return parseNumber(s);
        return null;
    }

    private static String parseString(String s) {
        if (pos < s.length() && s.charAt(pos) == '"') pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < s.length()) {
            char c = s.charAt(pos);
            if (c == '\\') {
                pos++;
                if (pos < s.length()) {
                    char esc = s.charAt(pos);
                    switch (esc) {
                        case '"':  sb.append('"');  break;
                        case '\\': sb.append('\\'); break;
                        case '/':  sb.append('/');  break;
                        case 'n':  sb.append('\n'); break;
                        case 'r':  sb.append('\r'); break;
                        case 't':  sb.append('\t'); break;
                        default:   sb.append(esc);  break;
                    }
                    pos++;
                }
            } else if (c == '"') {
                pos++;
                break;
            } else {
                sb.append(c);
                pos++;
            }
        }
        return sb.toString();
    }

    private static Number parseNumber(String s) {
        StringBuilder sb = new StringBuilder();
        while (pos < s.length()) {
            char c = s.charAt(pos);
            if (c == ',' || c == '}' || c == ']' || Character.isWhitespace(c)) break;
            sb.append(c);
            pos++;
        }
        String n = sb.toString().trim();
        if (n.contains(".")) return Double.parseDouble(n);
        return Long.parseLong(n);
    }

    private static void skipWhitespace(String s) {
        while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Serialization helpers
    // ═══════════════════════════════════════════════════════════════════════

    /** Serialize a Map to a JSON object string. */
    public static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(e.getKey())).append("\":");
            sb.append(valueToJson(e.getValue()));
        }
        sb.append("}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static String valueToJson(Object v) {
        if (v == null)           return "null";
        if (v instanceof String) return "\"" + escape((String) v) + "\"";
        if (v instanceof Boolean || v instanceof Number) return v.toString();
        if (v instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : (List<?>) v) {
                if (!first) sb.append(",");
                first = false;
                sb.append(valueToJson(item));
            }
            sb.append("]");
            return sb.toString();
        }
        if (v instanceof Map) return toJson((Map<String, Object>) v);
        return "\"" + escape(v.toString()) + "\"";
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n",  "\\n")
                .replace("\r",  "\\r")
                .replace("\t",  "\\t");
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Convenience response builders
    // ═══════════════════════════════════════════════════════════════════════

    public static String error(String message) {
        return "{\"error\":\"" + escape(message) + "\"}";
    }

    public static String success(String message) {
        return "{\"message\":\"" + escape(message) + "\"}";
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Map-key helpers for safe numeric extraction
    // ═══════════════════════════════════════════════════════════════════════

    public static String getString(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v == null ? null : v.toString();
    }

    public static double getDouble(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v == null) return 0.0;
        if (v instanceof Number) return ((Number) v).doubleValue();
        return Double.parseDouble(v.toString());
    }

    public static int getInt(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v == null) return 0;
        if (v instanceof Number) return ((Number) v).intValue();
        return Integer.parseInt(v.toString());
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> getList(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v instanceof List) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object item : (List<?>) v) {
                if (item instanceof Map) result.add((Map<String, Object>) item);
            }
            return result;
        }
        return new ArrayList<>();
    }
}

