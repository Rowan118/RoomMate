package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.google.gson.JsonObject;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;

class RegisterHandlerTest {

    private static final String EMAIL = "jacob.cady@wsu.edu";
    private static final String PASSWORD = "GoodPassword1";

    private UserDao users;
    private RegisterHandler handler;

    @BeforeEach
    void setUp() {
        users = mock(UserDao.class);
        handler = new RegisterHandler(users);
    }

    /** Builds a JSON request body; pass null to leave a field out. */
    private static TestExchange request(String email, String password, String account) {
        JsonObject body = new JsonObject();
        if (email != null) body.addProperty("email", email);
        if (password != null) body.addProperty("password", password);
        if (account != null) body.addProperty("account", account);
        return new TestExchange("POST", "/api/register", body.toString());
    }

    @Test
    void createsAccountWithValidInput() throws Exception {
        TestExchange ex = request(EMAIL, PASSWORD, "student");

        handler.handle(ex);

        assertEquals(201, ex.status());
        assertEquals("Account created", ex.message());
        verify(users).createUser(EMAIL, PASSWORD, "student");
    }

    @Test
    void acceptsUppercaseWsuEmail() throws Exception {
        TestExchange ex = request("JACOB.CADY@WSU.EDU", PASSWORD, "student");

        handler.handle(ex);

        assertEquals(201, ex.status());
    }

    @Test
    void rejectsMissingAccountType() throws Exception {
        TestExchange ex = request(EMAIL, PASSWORD, null);

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Please select an account type", ex.message());
        verify(users, never()).createUser(any(), any(), any());
    }

    @Test
    void rejectsAccountTypeNoneInAnyCase() throws Exception {
        TestExchange lower = request(EMAIL, PASSWORD, "none");
        TestExchange mixed = request(EMAIL, PASSWORD, "None");

        handler.handle(lower);
        handler.handle(mixed);

        assertEquals(400, lower.status());
        assertEquals(400, mixed.status());
        assertEquals("Please select an account type", mixed.message());
    }

    @Test
    void rejectsMissingEmail() throws Exception {
        TestExchange ex = request(null, PASSWORD, "student");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Not a valid WSU email", ex.message());
    }

    @Test
    void rejectsNonWsuEmail() throws Exception {
        TestExchange ex = request("someone@gmail.com", PASSWORD, "student");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Not a valid WSU email", ex.message());
        verify(users, never()).createUser(any(), any(), any());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Short1a|Password must be at least 10 characters long",
        "Securepassword3|Using the example as your password is not allowed",
        "NOLOWERCASE123|Password must contain at least one lowercase letter",
        "nouppercase123|Password must contain at least one capital letter",
        "NoDigitsHereAtAll|Password must contain at least one number"
    })
    void rejectsWeakPasswords(String password, String expectedMessage) throws Exception {
        TestExchange ex = request(EMAIL, password, "student");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals(expectedMessage, ex.message());
        verify(users, never()).createUser(any(), any(), any());
    }

    @Test
    void rejectsMissingPassword() throws Exception {
        TestExchange ex = request(EMAIL, null, "student");

        handler.handle(ex);

        assertEquals(400, ex.status());
        assertEquals("Password must be at least 10 characters long", ex.message());
    }

    @Test
    void rejectsEmailThatAlreadyExists() throws Exception {
        when(users.emailExists(EMAIL)).thenReturn(true);
        TestExchange ex = request(EMAIL, PASSWORD, "student");

        handler.handle(ex);

        assertEquals(409, ex.status());
        assertEquals("An account with that email already exists", ex.message());
        verify(users, never()).createUser(any(), any(), any());
    }

    @Test
    void reportsConflictWhenInsertHitsUniqueConstraint() throws Exception {
        doThrow(new SQLException("UNIQUE constraint failed"))
            .when(users).createUser(anyString(), anyString(), anyString());
        TestExchange ex = request(EMAIL, PASSWORD, "student");

        handler.handle(ex);

        assertEquals(409, ex.status());
        assertEquals("An account with that email already exists", ex.message());
    }

    @Test
    void exposesRouteMetadata() {
        assertEquals("POST", handler.getMethod());
        assertEquals("/api/register", handler.getPath());
    }
}
