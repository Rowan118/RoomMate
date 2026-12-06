package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class ModifyPreferencesHandlerTest extends AuthenticatedTestBase {

    private static final String BODY =
        "{\"firstName\":\"Jacob\",\"wakeTime\":\"Before 7AM\"}";

    private ModifyPreferencesHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ModifyPreferencesHandler(users, sessions, preferences);
    }

    private static TestExchange post(String body) {
        return new TestExchange("POST", "/api/modifyPreferences", body);
    }

    @Test
    void overwritesPreferencesForTheLoggedInUser() throws Exception {
        TestExchange ex = loggedIn(post(BODY));

        handler.handle(ex);

        ArgumentCaptor<JsonObject> saved = ArgumentCaptor.forClass(JsonObject.class);
        verify(preferences).overwrite(eq(USER_ID), saved.capture());
        JsonObject expected = JsonParser.parseString(BODY).getAsJsonObject();
        assertEquals(expected, saved.getValue());

        assertEquals(200, ex.status());
        assertEquals("Preferences saved", ex.message());
        assertEquals(expected, ex.json().getAsJsonObject("preferences"));
    }

    @Test
    void rejectsRequestsWithoutASession() throws Exception {
        TestExchange ex = post(BODY);

        handler.handle(ex);

        assertEquals(401, ex.status());
        assertEquals("Not logged in", ex.message());
        verifyNoInteractions(preferences);
    }

    @Test
    void rejectsASessionWhoseUserNoLongerExists() throws Exception {
        when(users.findUserIdByEmail(EMAIL)).thenReturn(null);
        TestExchange ex = loggedIn(post(BODY));

        handler.handle(ex);

        assertEquals(401, ex.status());
        verifyNoInteractions(preferences);
    }

    @Test
    void rejectsAnEmptyBody() throws Exception {
        TestExchange ex = loggedIn(post(""));

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("No preferences provided", ex.message());
        verifyNoInteractions(preferences);
    }

    @Test
    void reportsAFailureWhenTheDatabaseRejectsTheUpdate() throws Exception {
        doThrow(new SQLException("disk full"))
            .when(preferences).overwrite(eq(USER_ID), any(JsonObject.class));
        TestExchange ex = loggedIn(post(BODY));

        handler.handle(ex);

        assertEquals(500, ex.status());
        assertEquals("Failed to update preferences.", ex.message());
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("POST", handler.getMethod());
        assertEquals("/api/modifyPreferences", handler.getPath());
    }
}
