package com.roommate.Handlers;

import java.sql.SQLException;

import com.google.gson.JsonObject;
import com.roommate.Services.PasswordService;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

/**
 * RegisterHandler
 */
final class RegisterHandler implements ApiEndpoint {

    private final UserDao users;
    private static final java.util.Set<String> SELF_REGISTER_TYPES = java.util.Set.of("student", "ra");

    /**
     * A RegisterHandler instance
     * @param users UserDao of users
     */
    RegisterHandler(UserDao users) {
        this.users = users;
    }

    /**
     * Handle API requests regarding signing up.
     * @param api ApiHandler instance
     * @param exchange Http request
     * @throws Exception May throw an exception if an unexpected network error occurs.
     */
    @Override
    public void handle(HttpExchange exchange) throws Exception {
        JsonObject body = ApiRouter.readBody(exchange);
        String email = ApiRouter.optString(body, "email");
        String password = ApiRouter.optString(body, "password");
        String accountType = ApiRouter.optString(body, "account");

        if (accountType == null || accountType.toLowerCase().equals("none")) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Please select an account type"));
            return;
        }

        if (!SELF_REGISTER_TYPES.contains(accountType.trim().toLowerCase())) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Invalid account type"));
            return;
        }

        if (email == null || !email.toLowerCase().endsWith("@wsu.edu")) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Not a valid WSU email"));
            return;
        }

        String passwordProblem = PasswordService.validatePassword(password);
        if (passwordProblem != null) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error(passwordProblem));
            return;
        }

        if (users.emailExists(email)) {
            ApiRouter.sendJson(exchange, 409, ApiRouter.error("An account with that email already exists"));
            return;
        }

        try {
            users.createUser(email, password, accountType);
        } catch (SQLException e) {
            // The unique constraint may fire if another request registers this email concurrently.
            ApiRouter.sendJson(exchange, 409, ApiRouter.error("An account with that email already exists"));
            return;
        }

        ApiRouter.sendJson(exchange, 201, ApiRouter.success("Account created"));
    }


    @Override
    public String getMethod() {
        return "POST";
    }

    @Override 
    public String getPath() {
        return "/api/register";
    }

}
