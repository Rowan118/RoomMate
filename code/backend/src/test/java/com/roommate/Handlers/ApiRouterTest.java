package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonObject;

/** Tests routing, method checking, CORS, and error handling in ApiRouter.handle. */
class ApiRouterTest extends AuthenticatedTestBase {

    private ApiRouter router;

    @BeforeEach
    void setUp() {
        router = new ApiRouter(users, sessions, preferences, matching);
    }

    private static String validRegisterBody() {
        JsonObject body = new JsonObject();
        body.addProperty("email", "new.student@wsu.edu");
        body.addProperty("password", "GoodPassword1");
        body.addProperty("account", "student");
        return body.toString();
    }

    // ---------------- CORS ----------------

    @Test
    void preflightRequestGets204AndCorsHeaders() throws Exception {
        TestExchange ex = new TestExchange("OPTIONS", "/api/login", "")
            .withHeader("Origin", "http://localhost:3000");

        router.handle(ex);

        assertEquals(204, ex.status());
        assertTrue(ex.isClosed());
        assertEquals("http://localhost:3000", ex.responseHeader("Access-Control-Allow-Origin"));
        assertEquals("true", ex.responseHeader("Access-Control-Allow-Credentials"));
        assertTrue(ex.responseHeader("Access-Control-Allow-Methods").contains("POST"));
        assertEquals("Content-Type", ex.responseHeader("Access-Control-Allow-Headers"));
    }

    @Test
    void corsFallsBackToTheDefaultOriginWhenNoneIsSent() throws Exception {
        TestExchange ex = new TestExchange("OPTIONS", "/api/login", "");

        router.handle(ex);

        assertEquals("http://localhost:8000", ex.responseHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void corsHeadersAreAlsoAddedToNormalResponses() throws Exception {
        TestExchange ex = new TestExchange("GET", "/api/session", "")
            .withHeader("Origin", "http://127.0.0.1:5500");

        router.handle(ex);

        assertEquals("http://127.0.0.1:5500", ex.responseHeader("Access-Control-Allow-Origin"));
        assertEquals("true", ex.responseHeader("Access-Control-Allow-Credentials"));
    }

    // ---------------- Routing ----------------

    @Test
    void unknownPathReturns404() throws Exception {
        TestExchange ex = new TestExchange("GET", "/api/nope", "");

        router.handle(ex);

        assertEquals(404, ex.status());
        assertEquals("Unknown endpoint: /api/nope", ex.message());
    }

    @Test
    void wrongHttpMethodReturns405() throws Exception {
        TestExchange ex = new TestExchange("GET", "/api/login", "");

        router.handle(ex);

        assertEquals(405, ex.status());
        assertEquals("Use POST for this endpoint", ex.message());
    }

    @Test
    void methodCheckIgnoresCase() throws Exception {
        TestExchange ex = loggedIn(new TestExchange("get", "/api/session?pageId=/homepage/homepage.html", ""));

        router.handle(ex);

        assertEquals(200, ex.status());
    }

    @Test
    void dispatchesToTheMatchingHandler() throws Exception {
        TestExchange ex = loggedIn(new TestExchange("GET", "/api/session?pageId=/homepage/homepage.html", ""));

        router.handle(ex);

        assertEquals(200, ex.status());
        assertEquals(EMAIL, ex.json().get("email").getAsString());
    }

    @ParameterizedTest
    @CsvSource({
        "POST,/api/register",
        "POST,/api/login",
        "GET,/api/session",
        "POST,/api/logout",
        "POST,/api/ra_emails",
        "POST,/api/addPreferences",
        "POST,/api/modifyPreferences",
        "GET,/api/getPreferences",
        "GET,/api/config",
        "GET,/api/dorms",
        "POST,/api/createAdmin",
        "GET,/api/systemInfo"
    })
    void everyExpectedRouteIsRegistered(String method, String path) throws Exception {
        TestExchange ex = new TestExchange(method, path, "");

        router.handle(ex);

        // The handler may reject the empty request (400/401) or fail (500),
        // but the router must have found it and accepted the method.
        assertNotEquals(404, ex.status(), path + " is not registered");
        assertNotEquals(405, ex.status(), path + " rejected its own HTTP method");
    }

    // ---------------- Error handling ----------------

    @Test
    void databaseErrorsBecome500() throws Exception {
        when(users.emailExists(anyString())).thenThrow(new SQLException("disk full"));
        TestExchange ex = new TestExchange("POST", "/api/register", validRegisterBody());

        router.handle(ex);

        assertEquals(500, ex.status());
        assertEquals("Database error", ex.message());
    }

    @Test
    void unexpectedErrorsBecome500() throws Exception {
        when(users.emailExists(anyString())).thenThrow(new IllegalStateException("boom"));
        TestExchange ex = new TestExchange("POST", "/api/register", validRegisterBody());

        router.handle(ex);

        assertEquals(500, ex.status());
        assertEquals("Server error", ex.message());
    }
}
