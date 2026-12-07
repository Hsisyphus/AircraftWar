package edu.hitsz.server;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 极简 JSON 工具（零第三方依赖）。
 * <p>
 * 实验五的报文都是「一层扁平对象」，字段只有 String / int / boolean，
 * 因此不引 Gson、不引 org.json，手写一个够用的编解码器即可；
 * 报文格式由客户端与服务端共同约定，见 {@code PROTOCOL.md}。
 */
public final class Json {

    private Json() {
    }

    /** 把 value 转义成可以放进 JSON 双引号里的字符串 */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    /** 拼一个扁平 JSON 对象，值支持 String / Number / Boolean */
    public static String build(Map<String, Object> fields) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : fields.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(escape(e.getKey())).append("\":");
            Object v = e.getValue();
            if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else {
                sb.append('"').append(escape(String.valueOf(v))).append('"');
            }
        }
        return sb.append('}').toString();
    }

    /** 便捷构造：key1, value1, key2, value2 ... */
    public static String obj(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return build(map);
    }

    /**
     * 解析扁平 JSON 对象；值统一按字符串返回（调用方用 {@link #getInt} 转换）。
     * 只支持本协议用到的子集，遇到嵌套结构直接忽略。
     */
    public static Map<String, String> parse(String json) {
        Map<String, String> out = new LinkedHashMap<>();
        if (json == null) {
            return out;
        }
        int i = 0;
        int n = json.length();
        while (i < n && json.charAt(i) != '{') {
            i++;
        }
        i++;
        while (i < n) {
            while (i < n && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ',')) {
                i++;
            }
            if (i >= n || json.charAt(i) == '}') {
                break;
            }
            if (json.charAt(i) != '"') {
                break;
            }
            // key
            StringBuilder key = new StringBuilder();
            i = readString(json, i, key);
            while (i < n && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ':')) {
                i++;
            }
            // value
            String value;
            if (i < n && json.charAt(i) == '"') {
                StringBuilder sb = new StringBuilder();
                i = readString(json, i, sb);
                value = sb.toString();
            } else {
                StringBuilder sb = new StringBuilder();
                while (i < n && json.charAt(i) != ',' && json.charAt(i) != '}') {
                    sb.append(json.charAt(i));
                    i++;
                }
                value = sb.toString().trim();
            }
            out.put(key.toString(), value);
        }
        return out;
    }

    /** 从 i 指向的引号开始读一个字符串，返回读完后的下标 */
    private static int readString(String s, int i, StringBuilder into) {
        i++; // 跳过起始引号
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case 'n' -> into.append('\n');
                    case 'r' -> into.append('\r');
                    case 't' -> into.append('\t');
                    case 'u' -> {
                        if (i + 5 < s.length()) {
                            into.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                            i += 6;
                            continue;
                        }
                        into.append(next);
                    }
                    default -> into.append(next);
                }
                i += 2;
                continue;
            }
            if (c == '"') {
                return i + 1;
            }
            into.append(c);
            i++;
        }
        return i;
    }

    public static int getInt(Map<String, String> m, String key, int def) {
        String v = m.get(key);
        if (v == null) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static String getString(Map<String, String> m, String key, String def) {
        String v = m.get(key);
        return v == null ? def : v;
    }
}
