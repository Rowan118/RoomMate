package com.roommate.Handlers;

import com.google.gson.JsonObject;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

public class GetAccountTypeHandler implements ApiEndpoint {
    private final UserDao users;
    private final SessionStore sessions;

    public GetAccountTypeHandler(UserDao users, SessionStore sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        // Use the helper to get the email (handles 401 automatically)
        String email = ApiRouter.getAuthenticatedEmail(exchange, sessions);
        if (email == null)
            return;

        String accountType = users.getAccountTypeByEmail(email);
        if (accountType == null) {
            ApiRouter.sendJson(exchange, 404, ApiRouter.error("Could not find account type for this user."));
            return;
        }

        JsonObject response = ApiRouter.success("Account type retrieved");
        response.addProperty("account_type", accountType);
        ApiRouter.sendJson(exchange, 200, response);
    }

    @Override
    public String getMethod() {
        return "GET";
    }

    @Override
    public String getPath() {
        return "/api/getAccountType";
    }
}