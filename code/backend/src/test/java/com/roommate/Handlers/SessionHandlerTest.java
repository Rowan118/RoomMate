package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;

class SessionHandlerTest {

    private SessionStore sessions;
    private SessionHandler handler;
    private UserDao users;

    @BeforeEach
    void setUp() throws Exception {
        users = mock(UserDao.class);
        when(users.findUserIdByEmail(anyString())).thenAnswer(inv -> (long) inv.getArgument(0, String.class).hashCode());
        when(users.getAccountTypeByEmail(anyString())).thenReturn("student");
        sessions = new SessionStore();
        handler = new SessionHandler(sessions);
    }

    @Test
    void returnsEmailForValidSession() throws Exception {
        String id = sessions.createSession(users, "student@wsu.edu");
        TestExchange ex = new TestExchange("GET", "/api/session?pageId=/homepage/homepage.html", "")
            .withCookie("sessionId=" + id);

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertTrue(ex.json().get("ok").getAsBoolean());
        assertEquals("student@wsu.edu", ex.json().get("email").getAsString());
    }

    @Test
    void rejectsRequestWithoutCookie() throws Exception {
        TestExchange ex = new TestExchange("GET", "/api/session?pageId=/homepage/homepage.html", "");

        handler.handle(ex);

        assertEquals(401, ex.status());
        assertEquals("Not logged in", ex.message());
    }

    @Test
    void rejectsUnknownSessionId() throws Exception {
        TestExchange ex = new TestExchange("GET", "/api/session?pageId=/homepage/homepage.html", "")
            .withCookie("sessionId=not-a-real-session");

        handler.handle(ex);

        assertEquals(401, ex.status());
        assertEquals("Not logged in", ex.message());
    }

    @Test
    void rejectsSessionThatWasRemoved() throws Exception {
        String id = sessions.createSession(users, "student@wsu.edu");
        sessions.removeSession(id);
        TestExchange ex = new TestExchange("GET", "/api/session?pageId=/homepage/homepage.html", "")
            .withCookie("sessionId=" + id);

        handler.handle(ex);

        assertEquals(401, ex.status());
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("GET", handler.getMethod());
        assertEquals("/api/session", handler.getPath());
    }
}
