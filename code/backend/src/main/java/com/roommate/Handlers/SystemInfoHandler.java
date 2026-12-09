package com.roommate.Handlers;
 
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.time.Instant;
 
import com.google.gson.JsonObject;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

/**
 * Handles runtime details for admins only.
 * SystemInfoHandler
 */
public class SystemInfoHandler implements ApiEndpoint{
    private static final long MB = 1024L * 1024L;

    private final UserDao users;
    private final SessionStore sessions;

    /**
     * Create the handler.
     *
     * @param users    Used by the admin check to look up the caller's account type.
     * @param sessions Used to find the logged-in user from the session cookie.
     */
    public SystemInfoHandler(UserDao users, SessionStore sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    /**    (non-Javadoc)
     * Send the server/database info to current logged in admin.
     */
     @Override
    public void handle(HttpExchange exchange) throws Exception {
        String adminEmail = ApiRouter.getAuthenticatedAdmin(exchange, sessions, users);
        if (adminEmail == null) return; // the helper already sent 401 or 403

        JsonObject response = ApiRouter.success("System info retrieved");
        response.add("system", systemInfo());
        response.add("memory", memoryInfo());
        response.add("databases", databaseInfo());
        response.addProperty("serverTime", Instant.now().toString());
        ApiRouter.sendJson(exchange, 200, response);
    }
}
