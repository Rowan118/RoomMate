package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;

class LoginHandlerTest {

    private static final String EMAIL = "student@wsu.edu";
    private static final String PASSWORD = "GoodPassword1";

    private UserDao users;
    private SessionStore sessions;
    private LoginHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        users = mock(UserDao.class);
        sessions = new SessionStore();
        handler = new LoginHandler(users, sessions);
        when(users.getAccountTypeByEmail(EMAIL)).thenReturn("student");
    }

    private static TestExchange request(String email, String password) {
        JsonObject body = new JsonObject();
        if (email != null) body.addProperty("email", email);
        if (password != null) body.addProperty("password", password);
        return new TestExchange("POST", "/api/login", body.toString());
    }

    /** Pulls the session id out of a "sessionId=...; Path=/; ..." header. */
    private static String sessionIdFrom(String setCookie) {
        assertNotNull(setCookie, "expected a Set-Cookie header");
        assertTrue(setCookie.startsWith("sessionId="), "unexpected cookie: " + setCookie);
        return setCookie.substring("sessionId=".length(), setCookie.indexOf(';'));
    }

    @Test
    void logsInAndSetsSessionCookie() throws Exception {
        when(users.credentialsMatch(EMAIL, PASSWORD)).thenReturn(true);
        TestExchange ex = request(EMAIL, PASSWORD);

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("Logged in", ex.message());

        String cookie = ex.responseHeader("Set-Cookie");
        assertTrue(cookie.contains("HttpOnly"), "cookie should be HttpOnly");
        assertTrue(cookie.contains("Path=/"), "cookie should apply to the whole site");
        assertEquals(EMAIL, sessions.getEmail(sessionIdFrom(cookie)));
    }

    @Test
    void rejectsWrongCredentialsWithoutSettingACookie() throws Exception {
        when(users.credentialsMatch(EMAIL, "WrongPassword1")).thenReturn(false);
        TestExchange ex = request(EMAIL, "WrongPassword1");

        handler.handle(ex);

        assertEquals(401, ex.status());
        assertEquals("Invalid email or password", ex.message());
        assertNull(ex.responseHeader("Set-Cookie"));
    }

    @Test
    void rejectsMissingEmail() throws Exception {
        TestExchange ex = request(null, PASSWORD);

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Email and password are required", ex.message());
    }

    @Test
    void rejectsMissingPassword() throws Exception {
        TestExchange ex = request(EMAIL, null);

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Email and password are required", ex.message());
    }

    @Test
    void replacesAnExistingSessionOnLogin() throws Exception {
        when(users.credentialsMatch(EMAIL, PASSWORD)).thenReturn(true);
        String oldSession = sessions.createSession(users, EMAIL);
        TestExchange ex = request(EMAIL, PASSWORD).withCookie("sessionId=" + oldSession);

        handler.handle(ex);

        String newSession = sessionIdFrom(ex.responseHeader("Set-Cookie"));
        assertNotEquals(oldSession, newSession);
        assertNull(sessions.getEmail(oldSession), "old session should be gone");
        assertEquals(EMAIL, sessions.getEmail(newSession));
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("POST", handler.getMethod());
        assertEquals("/api/login", handler.getPath());
    }
}
