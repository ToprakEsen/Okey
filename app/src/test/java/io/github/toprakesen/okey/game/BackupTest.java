package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class BackupTest {
    private static Map<String, Object> values() {
        Map<String, Object> m = new HashMap<>();
        m.put("name", "Şükrü = \\n \"İ\"");
        m.put("save", "a=1\nb=2;son 12\r\n\\");
        m.put("stat_hands", 61);
        m.put("lastUpdateCheck", 1766800000000L);
        m.put("sound", false);
        m.put("empty", "");
        return m;
    }

    @Test public void everythingComesBack() {
        String s = Backup.write(values());
        assertEquals(values(), Backup.read(s));
        assertEquals(values(), Backup.read(s.replace("\n", "\r\n"))); // sent through a program that changes line ends
        assertEquals(new HashMap<>(), Backup.read(Backup.write(new HashMap<>())));
    }

    @Test public void damagedFilesAreRefused() {
        String s = Backup.write(values());
        for (String bad : new String[]{"", "x", s.substring(0, s.length() / 2), s.replace("61", "62"), s.replace("okey-yedek 1", "okey-yedek 2"), "PK\u0003\u0004"})
            assertThrows(IllegalArgumentException.class, () -> Backup.read(bad));
    }
}