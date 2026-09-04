package dev.yae.vaultforecast.session;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionKeyTest {
    @Test
    void replacesEverythingAFilesystemMightObjectTo() {
        String name = SessionKey.fileName("multiplayer/mc.example.com:25565");

        assertTrue(name.matches("[a-zA-Z0-9._-]+\\.nbt"), name);
    }

    @Test
    void keysThatSanitiseAlikeStillGetSeparateFiles() {
        assertNotEquals(
                SessionKey.fileName("multiplayer/example.com"),
                SessionKey.fileName("multiplayer:example.com"));
    }

    @Test
    void theSameKeyAlwaysGivesTheSameFile() {
        assertEquals(
                SessionKey.fileName("singleplayer/New World"),
                SessionKey.fileName("singleplayer/New World"));
    }

    @Test
    void longKeysAreTrimmedButStayUnique() {
        String first = SessionKey.fileName("multiplayer/" + "a".repeat(200) + "1");
        String second = SessionKey.fileName("multiplayer/" + "a".repeat(200) + "2");

        assertTrue(first.length() < 90, first);
        assertNotEquals(first, second);
    }
}
