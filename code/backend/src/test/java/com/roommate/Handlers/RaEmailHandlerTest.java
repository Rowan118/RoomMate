package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * RaEmailHandler reads src/main/java/com/roommate/emailList.json relative to the
 * working directory, which is the backend folder when Maven runs the tests.
 * The tests that need that file are skipped (not failed) if it isn't there.
 */
class RaEmailHandlerTest {

    private static final Path LIST =
        Path.of("src", "main", "java", "com", "roommate", "emailList.json");

    private RaEmailHandler handler;

    @BeforeEach
    void setUp() {
        handler = new RaEmailHandler();
    }

    private static TestExchange request(String json) {
        return new TestExchange("POST", "/api/ra_emails", json);
    }

    private static String emailBody(String email) {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        return body.toString();
    }

    /** Skips the calling test if the email list file isn't available. */
    private static void requireEmailList() {
        assumeTrue(Files.exists(LIST), "emailList.json not found at " + LIST.toAbsolutePath());
    }

    private static String firstListedEmail() throws IOException {
        try (var reader = Files.newBufferedReader(LIST, StandardCharsets.UTF_8)) {
            JsonObject list = JsonParser.parseReader(reader).getAsJsonObject();
            return list.getAsJsonArray("emails").get(0).getAsJsonObject()
                .get("email").getAsString();
        }
    }

    @Test
    void rejectsRequestWithoutEmail() throws Exception {
        TestExchange ex = request("{}");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Email is required", ex.message());
    }

    @Test
    void rejectsEmailThatIsNotAString() throws Exception {
        TestExchange ex = request("{\"email\":{\"nested\":true}}");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Email is required", ex.message());
    }

    @Test
    void returnsTrueForListedEmail() throws Exception {
        requireEmailList();
        TestExchange ex = request(emailBody(firstListedEmail()));

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("true", ex.bodyText());
    }

    @Test
    void ignoresCaseAndSurroundingSpaces() throws Exception {
        requireEmailList();
        String messy = "  " + firstListedEmail().toUpperCase() + "  ";
        TestExchange ex = request(emailBody(messy));

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("true", ex.bodyText());
    }

    @Test
    void returnsFalseForUnlistedEmail() throws Exception {
        requireEmailList();
        TestExchange ex = request(emailBody("nobody-" + UUID.randomUUID() + "@wsu.edu"));

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("false", ex.bodyText());
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("POST", handler.getMethod());
        assertEquals("/api/ra_emails", handler.getPath());
    }
}
