package com.roommate.Services;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 
 * SessionStore
 * Manage user sessions.
 * When users log in, they get a session.
 * SessionStore manages basic session management.
 */
public class SessionStore {
    private final Map<String, SessionInfo> sessions = new ConcurrentHashMap<>();

    /**
     * Open a new user session via e-mail address.
     * @param email User's e-mail address.
     * @return The session ID String.
     */
    public String createSession(UserDao users, String email) throws SQLException {
        String accountType = users.getAccountTypeByEmail(email);
        if (accountType == null) {
            throw new IllegalStateException("Could not find account type for this user.");
        }

        String sessionId = UUID.randomUUID().toString();
        sessions.put(sessionId, new SessionInfo(email, accountType));
        return sessionId;
    }

    /**
     * Get the e-mail address from a session ID.
     * @param sessionId Session ID String.
     * @return The full user e-mail address.
     */
    public String getEmail(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return null;
        SessionInfo session = sessions.get(sessionId);
        return session == null ? null : session.email();
    }

    /**
     * Get the account type from a session ID.
     * @param sessionId Session ID String.
     * @return The user's account type.
     */
    public String getAccountType(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return null;
        SessionInfo session = sessions.get(sessionId);
        return session == null ? null : session.accountType();
    }

    /**
     * Expire a session by its ID.
     * @param sessionId The session ID to close.
     */
    public void removeSession(String sessionId) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }

    private record SessionInfo(String email, String accountType) {}
}
