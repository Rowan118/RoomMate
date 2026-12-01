package com.roommate.Handlers;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roommate.Services.SessionStore;
import com.sun.net.httpserver.HttpExchange;

/**
 * 
 * SessionHandler
 */
final class SessionHandler implements ApiEndpoint {

    private final SessionStore sessions;

    /**
     * Create a new SessionHandler instance.
     * @param sessions A SessionStore instance.
     */
    SessionHandler(SessionStore sessions) {
        this.sessions = sessions;
    }

    /**
     * Handle API requests for sessions.
     * @param api The API request.
     * @param exchange The http exchange request.
     * @throws Exception May fail if there's an unexpected network error.
     */
    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String sessionId = ApiRouter.readCookie(exchange, "sessionId");
        String email = sessions.getEmail(sessionId);
        if (email == null) {
            ApiRouter.sendJson(exchange, 401, ApiRouter.error("Not logged in"));
            return;
        }

        String pageId;
        try {
            pageId = readPageId(exchange);
        } catch (IllegalArgumentException e) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Invalid page ID"));
            return;
        }
        if (pageId == null) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Page ID is required"));
            return;
        }

        String confDir = System.getenv().getOrDefault("CONF_DIR", "configuration");
        Path pageAccessPath = Paths.get(confDir, "pageAccess.json");
        JsonObject pageAccess = JsonParser.parseString(
            Files.readString(pageAccessPath, StandardCharsets.UTF_8)
        ).getAsJsonObject();
        JsonElement allowedTypes = pageAccess.get(pageId);
        String accountType = sessions.getAccountType(sessionId);
        if (!isAllowed(allowedTypes, accountType)) {
            exchange.getResponseHeaders().set("X-Session-Redirect", "access_denied");
            JsonObject response = ApiRouter.error("Access denied for this page");
            response.addProperty("redirect", "access_denied");
            ApiRouter.sendJson(exchange, 200, response);
            return;
        }

        JsonObject payload = new JsonObject();
        payload.addProperty("ok", true);
        payload.addProperty("email", email);
        payload.addProperty("account_type", accountType);
        ApiRouter.sendJson(exchange, 200, payload);
    }

    private static String readPageId(HttpExchange exchange) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) return null;

        String pageId = null;
        boolean found = false;
        for (String parameter : query.split("&")) {
            String[] parts = parameter.split("=", 2);
            String name = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            if (!"pageId".equals(name)) continue;
            if (found) return null;
            found = true;
            pageId = URLDecoder.decode(parts.length == 2 ? parts[1] : "", StandardCharsets.UTF_8);
        }

        return pageId == null || pageId.isBlank() ? null : pageId;
    }

    private static boolean isAllowed(JsonElement allowedTypes, String accountType) {
        if (allowedTypes == null || !allowedTypes.isJsonArray() || accountType == null) {
            return false;
        }

        JsonArray types = allowedTypes.getAsJsonArray();
        for (JsonElement type : types) {
            if (type.isJsonPrimitive() && accountType.equalsIgnoreCase(type.getAsString())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getMethod() {
        return "GET";
    }

    @Override
    public String getPath() {
        return "/api/session";
    }

}
