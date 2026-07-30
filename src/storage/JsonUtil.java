package storage;

import java.util.*;

public final class JsonUtil {

    private JsonUtil() {
    }

    public static String serialize(Object obj) {
        StringBuilder sb = new StringBuilder();
        serializeValue(obj, 0, sb);
        return sb.toString();
    }

    private static void serializeValue(Object obj, int indent, StringBuilder sb) {
        if (obj == null) {
            sb.append("null");
            return;
        }
        if (obj instanceof String) {
            sb.append("\"").append(escape((String) obj)).append("\"");
            return;
        }
        if (obj instanceof Boolean || obj instanceof Number) {
            sb.append(obj.toString());
            return;
        }
        
        String indentStr = "  ".repeat(indent);
        String nextIndentStr = "  ".repeat(indent + 1);

        if (obj instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) obj;
            if (map.isEmpty()) {
                sb.append("{}");
                return;
            }
            sb.append("{\n");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) sb.append(",\n");
                first = false;
                sb.append(nextIndentStr).append("\"").append(escape(entry.getKey().toString())).append("\": ");
                serializeValue(entry.getValue(), indent + 1, sb);
            }
            sb.append("\n").append(indentStr).append("}");
            return;
        }

        if (obj instanceof List) {
            List<?> list = (List<?>) obj;
            if (list.isEmpty()) {
                sb.append("[]");
                return;
            }
            // Inline small primitive lists for readability
            boolean allPrimitive = true;
            for (Object item : list) {
                if (item instanceof Map || item instanceof List) {
                    allPrimitive = false;
                    break;
                }
            }
            if (allPrimitive) {
                sb.append("[");
                boolean first = true;
                for (Object item : list) {
                    if (!first) sb.append(", ");
                    first = false;
                    serializeValue(item, 0, sb);
                }
                sb.append("]");
            } else {
                sb.append("[\n");
                boolean first = true;
                for (Object item : list) {
                    if (!first) sb.append(",\n");
                    first = false;
                    sb.append(nextIndentStr);
                    serializeValue(item, indent + 1, sb);
                }
                sb.append("\n").append(indentStr).append("]");
            }
            return;
        }

        // Fallback for other objects
        sb.append("\"").append(escape(obj.toString())).append("\"");
    }

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                default:
                    if (ch < 0x20 || (ch >= 0x7F && ch < 0xA0) || (ch >= 0x2000 && ch < 0x2100)) {
                        String ss = Integer.toHexString(ch);
                        sb.append("\\u");
                        for (int k = 0; k < 4 - ss.length(); k++) {
                            sb.append('0');
                        }
                        sb.append(ss.toUpperCase());
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }

    public static Object parse(String json) {
        if (json == null) return null;
        String trimmed = json.trim();
        if (trimmed.isEmpty()) return null;
        return new Parser(trimmed).parse();
    }

    private static class Parser {
        private final String src;
        private int idx;

        Parser(String src) {
            this.src = src;
            this.idx = 0;
        }

        Object parse() {
            skipWhiteSpace();
            if (idx >= src.length()) return null;
            char c = src.charAt(idx);
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't' || c == 'f') return parseBoolean();
            if (c == 'n') return parseNull();
            if (c == '-' || Character.isDigit(c)) return parseNumber();
            throw new RuntimeException("Invalid JSON near position " + idx + ": " + c);
        }

        private void skipWhiteSpace() {
            while (idx < src.length() && Character.isWhitespace(src.charAt(idx))) {
                idx++;
            }
        }

        private Map<String, Object> parseObject() {
            idx++; // skip '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhiteSpace();
            if (idx < src.length() && src.charAt(idx) == '}') {
                idx++; // skip '}'
                return map;
            }
            while (true) {
                skipWhiteSpace();
                if (idx >= src.length() || src.charAt(idx) != '"') {
                    throw new RuntimeException("Expected string key near position " + idx);
                }
                String key = parseString();
                skipWhiteSpace();
                if (idx >= src.length() || src.charAt(idx) != ':') {
                    throw new RuntimeException("Expected ':' near position " + idx);
                }
                idx++; // skip ':'
                Object val = parse();
                map.put(key, val);
                skipWhiteSpace();
                if (idx >= src.length()) {
                    throw new RuntimeException("Unexpected end of JSON inside object");
                }
                char next = src.charAt(idx);
                if (next == '}') {
                    idx++; // skip '}'
                    break;
                } else if (next == ',') {
                    idx++; // skip ','
                } else {
                    throw new RuntimeException("Expected ',' or '}' near position " + idx);
                }
            }
            return map;
        }

        private List<Object> parseArray() {
            idx++; // skip '['
            List<Object> list = new ArrayList<>();
            skipWhiteSpace();
            if (idx < src.length() && src.charAt(idx) == ']') {
                idx++; // skip ']'
                return list;
            }
            while (true) {
                Object val = parse();
                list.add(val);
                skipWhiteSpace();
                if (idx >= src.length()) {
                    throw new RuntimeException("Unexpected end of JSON inside array");
                }
                char next = src.charAt(idx);
                if (next == ']') {
                    idx++; // skip ']'
                    break;
                } else if (next == ',') {
                    idx++; // skip ','
                } else {
                    throw new RuntimeException("Expected ',' or ']' near position " + idx);
                }
            }
            return list;
        }

        private String parseString() {
            idx++; // skip '"'
            StringBuilder sb = new StringBuilder();
            while (idx < src.length()) {
                char c = src.charAt(idx);
                if (c == '"') {
                    idx++; // skip '"'
                    return sb.toString();
                } else if (c == '\\') {
                    idx++;
                    if (idx >= src.length()) {
                        throw new RuntimeException("Unterminated escape sequence in string");
                    }
                    char esc = src.charAt(idx);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (idx + 4 >= src.length()) {
                                throw new RuntimeException("Invalid unicode escape");
                            }
                            String hex = src.substring(idx + 1, idx + 5);
                            sb.append((char) Integer.parseInt(hex, 16));
                            idx += 4;
                            break;
                        default:
                            sb.append(esc);
                    }
                    idx++;
                } else {
                    sb.append(c);
                    idx++;
                }
            }
            throw new RuntimeException("Unterminated string");
        }

        private Boolean parseBoolean() {
            if (src.startsWith("true", idx)) {
                idx += 4;
                return Boolean.TRUE;
            } else if (src.startsWith("false", idx)) {
                idx += 5;
                return Boolean.FALSE;
            }
            throw new RuntimeException("Expected boolean near position " + idx);
        }

        private Object parseNull() {
            if (src.startsWith("null", idx)) {
                idx += 4;
                return null;
            }
            throw new RuntimeException("Expected null near position " + idx);
        }

        private Number parseNumber() {
            int start = idx;
            if (src.charAt(idx) == '-') idx++;
            boolean hasDot = false;
            while (idx < src.length()) {
                char c = src.charAt(idx);
                if (c == '.') {
                    hasDot = true;
                    idx++;
                } else if (Character.isDigit(c)) {
                    idx++;
                } else {
                    break;
                }
            }
            String numStr = src.substring(start, idx);
            if (hasDot) {
                return Double.parseDouble(numStr);
            } else {
                try {
                    return Integer.parseInt(numStr);
                } catch (NumberFormatException e) {
                    return Long.parseLong(numStr);
                }
            }
        }
    }
}
