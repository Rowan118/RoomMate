package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Tests the static helper methods on ApiRouter that every handler relies on. */
class ApiRouterHelpersTest extends AuthenticatedTestBase {

    // ---------------- readBody ----------------

    @Test
    void readBodyReturnsEmptyObjectForBlankBody() throws Exception {
        TestExchange ex = new TestExchange("POST", "/x", "   ");

        JsonObject body = ApiRouter.readBody(ex);

        assertEquals(0, body.size());
    }

    @Test
    void readBodyParsesJson() throws Exception {
        TestExchange ex = new TestExchange("POST", "/x", "{\"email\":\"a@wsu.edu\",\"n\":3}");

        JsonObject body = ApiRouter.readBody(ex);

        assertEquals("a@wsu.edu", body.get("email").getAsString());
        assertEquals(3, body.get("n").getAsInt());
    }

    // ---------------- optString ----------------

    @Test
    void optStringReturnsValueMissingAndNull() {
        JsonObject obj = JsonParser.parseString("{\"a\":\"x\",\"b\":null}").getAsJsonObject();

        assertEquals("x", ApiRouter.optString(obj, "a"));
        assertNull(ApiRouter.optString(obj, "b"), "JSON null should read as null");
        assertNull(ApiRouter.optString(obj, "missing"));
    }

    // ---------------- readCookie ----------------

    @Test
    void readCookieFindsTheRightCookieAmongSeveral() {
        TestExchange ex = new TestExchange("GET", "/x", "")
            .withCookie("theme=dark; sessionId=abc123; other=1");

        assertEquals("abc123", ApiRouter.readCookie(ex, "sessionId"));
        assertEquals("dark", ApiRouter.readCookie(ex, "theme"));
    }

    @Test
    void readCookieReturnsNullWhenThereIsNoCookieHeader() {
        TestExchange ex = new TestExchange("GET", "/x", "");

        assertNull(ApiRouter.readCookie(ex, "sessionId"));
    }

    @Test
    void readCookieReturnsNullWhenTheNamedCookieIsAbsent() {
        TestExchange ex = new TestExchange("GET", "/x", "").withCookie("theme=dark");

        assertNull(ApiRouter.readCookie(ex, "sessionId"));
    }

    @Test
    void readCookieDoesNotMatchSimilarlyNamedCookies() {
        TestExchange ex = new TestExchange("GET", "/x", "")
            .withCookie("xsessionId=wrong; sessionId=right");

        assertEquals("right", ApiRouter.readCookie(ex, "sessionId"));
    }

    // ---------------- sendJson / success / error ----------------

    @Test
    void sendJsonWritesStatusHeaderAndBody() throws Exception {
        TestExchange ex = new TestExchange("GET", "/x", "");
        JsonObject payload = new JsonObject();
        payload.addProperty("hello", "world");

        ApiRouter.sendJson(ex, 201, payload);

        assertEquals(201, ex.status());
        assertEquals("application/json; charset=utf-8", ex.responseHeader("Content-Type"));
        assertEquals("world", ex.json().get("hello").getAsString());
    }

    @Test
    void successPayloadHasOkTrueAndMessage() {
        JsonObject payload = ApiRouter.success("All good");

        assertTrue(payload.get("ok").getAsBoolean());
        assertEquals("All good", payload.get("message").getAsString());
    }

    @Test
    void errorPayloadHasOkFalseAndMessage() {
        JsonObject payload = ApiRouter.error("Nope");

        assertFalse(payload.get("ok").getAsBoolean());
        assertEquals("Nope", payload.get("message").getAsString());
    }

    // ---------------- getAuthenticatedUserId ----------------

    @Test
    void getAuthenticatedUserIdReturnsTheIdForAValidSession() throws Exception {
        TestExchange ex = loggedIn(new TestExchange("GET", "/x", ""));

        Long id = ApiRouter.getAuthenticatedUserId(ex, sessions, users);

        assertEquals(Long.valueOf(USER_ID), id);
        assertEquals(-1, ex.status(), "nothing should be sent for a valid session");
    }

    @Test
    void getAuthenticatedUserIdSends401WithoutACookie() throws Exception {
        TestExchange ex = new TestExchange("GET", "/x", "");

        Long id = ApiRouter.getAuthenticatedUserId(ex, sessions, users);

        assertNull(id);
        assertEquals(401, ex.status());
        assertEquals("Not logged in", ex.message());
    }

    @Test
    void getAuthenticatedUserIdSends401ForAnUnknownSession() throws Exception {
        TestExchange ex = new TestExchange("GET", "/x", "").withCookie("sessionId=bogus");

        Long id = ApiRouter.getAuthenticatedUserId(ex, sessions, users);

        assertNull(id);
        assertEquals(401, ex.status());
    }

    @Test
    void getAuthenticatedUserIdSends401WhenTheUserNoLongerExists() throws Exception {
        when(users.findUserIdByEmail(EMAIL)).thenReturn(null);
        TestExchange ex = loggedIn(new TestExchange("GET", "/x", ""));

        Long id = ApiRouter.getAuthenticatedUserId(ex, sessions, users);

        assertNull(id);
        assertEquals(401, ex.status());
    }
}
