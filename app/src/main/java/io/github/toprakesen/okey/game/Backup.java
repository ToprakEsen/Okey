package io.github.toprakesen.okey.game;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

/** Everything the app remembers as one text file: a line for each value, and a checksum so that a damaged file is refused. */
public final class Backup {
    private static final String HEAD = "okey-yedek 1";

    private Backup() { }

    public static String write(Map<String, ?> values) {
        StringBuilder b = new StringBuilder(HEAD).append('\n');
        for (Map.Entry<String, ?> e : new TreeMap<>(values).entrySet()) {
            Object v = e.getValue();
            char type = v instanceof Integer ? 'i' : v instanceof Long ? 'l' : v instanceof Boolean ? 'b' : v instanceof String ? 's' : 0;
            if (type != 0) b.append(type).append(' ').append(pack(e.getKey())).append('=').append(pack(v.toString())).append('\n');
        }
        return b + "son " + sum(b.toString()) + "\n";
    }

    /** Throws IllegalArgumentException when this is no backup, or a damaged one. */
    public static Map<String, Object> read(String text) {
        String s = text.replace("\r\n", "\n");
        int end = s.lastIndexOf("son ");
        if (!s.startsWith(HEAD + "\n") || end < 0 || !s.substring(end + 4).trim().equals(sum(s.substring(0, end)))) throw new IllegalArgumentException("not a backup");
        Map<String, Object> m = new LinkedHashMap<>();
        for (String line : s.substring(HEAD.length() + 1, end).split("\n")) {
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq < 3) throw new IllegalArgumentException("line");
            String key = unpack(line.substring(2, eq)), v = unpack(line.substring(eq + 1));
            switch (line.charAt(0)) {
                case 'i': m.put(key, Integer.valueOf(v)); break;
                case 'l': m.put(key, Long.valueOf(v)); break;
                case 'b': m.put(key, Boolean.valueOf(v)); break;
                case 's': m.put(key, v); break;
                default: throw new IllegalArgumentException("type");
            }
        }
        return m;
    }

    private static String sum(String s) {
        CRC32 c = new CRC32();
        c.update(s.getBytes(StandardCharsets.UTF_8));
        return Long.toHexString(c.getValue());
    }

    private static String pack(String s) { return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("=", "\\e"); }

    private static String unpack(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 == s.length()) { b.append(c); continue; }
            char n = s.charAt(++i);
            b.append(n == 'n' ? '\n' : n == 'r' ? '\r' : n == 'e' ? '=' : n);
        }
        return b.toString();
    }
}