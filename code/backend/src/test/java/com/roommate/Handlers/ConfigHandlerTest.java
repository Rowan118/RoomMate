package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * These tests use the ConfigHandler constructor that takes a folder, so they read
 * from a temporary directory instead of the real CONF_DIR.
 */
class ConfigHandlerTest {

    @TempDir
    Path confDir;

    @Test
    void servesTheFileContentsAsJson() throws Exception {
        String content = "{\"dorms\":[\"Orton\",\"Regents\"]}";
        Files.writeString(confDir.resolve("preferences.json"), content);
        ConfigHandler handler = new ConfigHandler("preferences.json", "/api/config", confDir);
        TestExchange ex = new TestExchange("GET", "/api/config", "");

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals(content, ex.bodyText());
        assertEquals("application/json; charset=utf-8", ex.responseHeader("Content-Type"));
        assertEquals("no-store", ex.responseHeader("Cache-Control"));
        assertTrue(ex.isClosed(), "handler should close the exchange");
    }

    @Test
    void eachHandlerServesItsOwnFile() throws Exception {
        Files.writeString(confDir.resolve("preferences.json"), "{\"a\":1}");
        Files.writeString(confDir.resolve("dorms.json"), "{\"b\":2}");
        ConfigHandler prefs = new ConfigHandler("preferences.json", "/api/config", confDir);
        ConfigHandler dorms = new ConfigHandler("dorms.json", "/api/dorms", confDir);
        TestExchange first = new TestExchange("GET", "/api/config", "");
        TestExchange second = new TestExchange("GET", "/api/dorms", "");

        prefs.handle(first);
        dorms.handle(second);

        assertEquals("{\"a\":1}", first.bodyText());
        assertEquals("{\"b\":2}", second.bodyText());
    }

    @Test
    void failsWhenTheFileIsMissing() {
        ConfigHandler handler = new ConfigHandler("missing.json", "/api/config", confDir);
        TestExchange ex = new TestExchange("GET", "/api/config", "");

        // ApiRouter turns this exception into a 500 response.
        assertThrows(NoSuchFileException.class, () -> handler.handle(ex));
    }

    @Test
    void exposesRouteMetadata() {
        ConfigHandler handler = new ConfigHandler("dorms.json", "/api/dorms", confDir);

        assertEquals("GET", handler.getMethod());
        assertEquals("/api/dorms", handler.getPath());
    }
}
