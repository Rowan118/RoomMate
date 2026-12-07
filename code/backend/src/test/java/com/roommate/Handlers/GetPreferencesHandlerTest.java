package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class GetPreferencesHandlerTest extends AuthenticatedTestBase {

    private GetPreferencesHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GetPreferencesHandler(users, sessions, preferences);
    }

    private static TestExchange get() {
        return new TestExchange("GET", "/api/getPreferences", "");
    }

    @Test
    void returnsTheSavedPreferences() throws Exception {
        JsonObject saved = JsonParser.parseString(
            "{\"firstName\":\"Jacob\",\"dorm\":\"Orton\"}").getAsJsonObject();
        when(preferences.getPreferences(USER_ID, EMAIL)).thenReturn(null);
        TestExchange ex = loggedIn(get());

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertTrue(ex.json().get("ok").getAsBoolean());
        assertEquals("Preferences retrieved", ex.message());
        assertEquals(saved, ex.json().getAsJsonObject("preferences"));
    }

    @Test
    void returns404WhenNothingIsSavedYet() throws Exception {
        when(preferences.getPreferences(anyLong(), anyString())).thenReturn(null);
        TestExchange ex = loggedIn(get());

        handler.handle(ex);

        assertEquals(404, ex.status());
        assertEquals("No preferences found for this user", ex.message());
    }

    @Test
    void rejectsRequestsWithoutASession() throws Exception {
        TestExchange ex = get();

        handler.handle(ex);

        assertEquals(401, ex.status());
        assertEquals("Not logged in", ex.message());
        verifyNoInteractions(preferences);
    }

    @Test
    void rejectsASessionWhoseUserNoLongerExists() throws Exception {
        when(users.findUserIdByEmail(EMAIL)).thenReturn(null);
        TestExchange ex = loggedIn(get());

        handler.handle(ex);

        assertEquals(401, ex.status());
        verifyNoInteractions(preferences);
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("GET", handler.getMethod());
        assertEquals("/api/getPreferences", handler.getPath());
    }
}
