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

    /** Java, operating system, and uptime details. */
    private static JsonObject systemInfo() {
        RuntimeMXBean runtime = ManagementFactory.getRuntimeMXBean();
        JsonObject info = new JsonObject();
        info.addProperty("javaVersion", System.getProperty("java.version"));
        info.addProperty("javaVendor", System.getProperty("java.vendor"));
        info.addProperty("osName", System.getProperty("os.name"));
        info.addProperty("osVersion", System.getProperty("os.version"));
        info.addProperty("osArch", System.getProperty("os.arch"));
        info.addProperty("processors", Runtime.getRuntime().availableProcessors());
        info.addProperty("startedAt", Instant.ofEpochMilli(runtime.getStartTime()).toString());
        info.addProperty("uptimeSeconds", runtime.getUptime() / 1000);
        return info;
    }

    /** Heap memory usage in megabytes. */
    private static JsonObject memoryInfo() {
        Runtime runtime = Runtime.getRuntime();
        long allocated = runtime.totalMemory();
        long used = allocated - runtime.freeMemory();
        JsonObject info = new JsonObject();
        info.addProperty("usedMb", used / MB);
        info.addProperty("allocatedMb", allocated / MB);
        info.addProperty("maxMb", runtime.maxMemory() / MB);
        return info;
    }

    /** File name, existence, and size of each SQLite database (same env vars as Main). */
    private static JsonObject databaseInfo() {
        JsonObject info = new JsonObject();
        info.add("login", fileInfo(System.getenv().getOrDefault("LOGIN_DB", "logins.db")));
        info.add("preferences", fileInfo(System.getenv().getOrDefault("PREF_DB", "preferences.db")));
        return info;
    }

    /** Only the file name is reported, so the server's folder layout isn't exposed. */
    private static JsonObject fileInfo(String path) {
        File file = new File(path);
        JsonObject info = new JsonObject();
        info.addProperty("file", file.getName());
        info.addProperty("exists", file.exists());
        if (file.exists()) {
            info.addProperty("sizeKb", file.length() / 1024);
        }
        return info;
    }

    @Override
    public String getMethod() {
        return "GET";
    }

    @Override
    public String getPath() {
        return "/api/systemInfo";
    }
}
