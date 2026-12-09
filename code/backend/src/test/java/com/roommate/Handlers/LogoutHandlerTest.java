package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;

class LogoutHandlerTest {

    private UserDao users;
    private SessionStore sessions;
    private LogoutHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        users = mock(UserDao.class);
        when(users.getAccountTypeByEmail(anyString())).thenReturn("student");
        sessions = new SessionStore();
        handler = new LogoutHandler(sessions);
    }

    @Test
    void removesTheSessionAndExpiresTheCookie() throws Exception {
        String id = sessions.createSession(users, "student@wsu.edu");
        TestExchange ex = new TestExchange("POST", "/api/logout", "")
            .withCookie("sessionId=" + id);

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("Logged out", ex.message());
        assertNull(sessions.getEmail(id), "session should be removed");

        String cookie = ex.responseHeader("Set-Cookie");
        assertNotNull(cookie);
        assertTrue(cookie.startsWith("sessionId=;"), "cookie value should be cleared");
        assertTrue(cookie.contains("Max-Age=0"), "cookie should expire immediately");
    }

    @Test
    void succeedsEvenWhenNobodyIsLoggedIn() throws Exception {
        TestExchange ex = new TestExchange("POST", "/api/logout", "");

        handler.handle(ex);

        assertEquals(200, ex.status());
        assertEquals("Logged out", ex.message());
    }

    @Test
    void onlyEndsTheCallersSession() throws Exception {
        String mine = sessions.createSession(users, "me@wsu.edu");
        String theirs = sessions.createSession(users, "them@wsu.edu");
        TestExchange ex = new TestExchange("POST", "/api/logout", "")
            .withCookie("sessionId=" + mine);

        handler.handle(ex);

        assertNull(sessions.getEmail(mine));
        assertEquals("them@wsu.edu", sessions.getEmail(theirs));
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("POST", handler.getMethod());
        assertEquals("/api/logout", handler.getPath());
    }
}
