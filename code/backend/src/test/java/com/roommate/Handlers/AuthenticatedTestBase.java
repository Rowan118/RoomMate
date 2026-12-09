package com.roommate.Handlers;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;

import com.roommate.Services.MatchingService;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.roommate.Services.PreferencesService;

/**
 * Shared setup for tests of handlers that need a logged-in user.
 * Gives each test a mocked UserDao and PreferencesService, a real SessionStore,
 * and one valid session for {@link #EMAIL} whose user id is {@link #USER_ID}.
 */
abstract class AuthenticatedTestBase {

    static final String EMAIL = "student@wsu.edu";
    static final long USER_ID = 7L;

    MatchingService matching;
    UserDao users;
    SessionStore sessions;
    PreferencesService preferences;
    String sessionId;

    @BeforeEach
    void setUpAuthentication() throws Exception {
        users = mock(UserDao.class);
        matching = mock(MatchingService.class);
        preferences = mock(PreferencesService.class);
        sessions = new SessionStore();
        when(users.findUserIdByEmail(EMAIL)).thenReturn(USER_ID);
        when(users.getAccountTypeByEmail(EMAIL)).thenReturn("student");
        sessionId = sessions.createSession(users, EMAIL);
    }

    /** Attaches this test's valid session cookie to a request. */
    TestExchange loggedIn(TestExchange exchange) {
        return exchange.withCookie("sessionId=" + sessionId);
    }
}
