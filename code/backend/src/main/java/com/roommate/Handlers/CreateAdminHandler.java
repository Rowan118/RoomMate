package com.roommate.Handlers;

import java.sql.SQLException;

import com.google.gson.JsonObject;
import com.roommate.Services.PasswordService;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

/**
 * Handler for creating an admin user.
 * The first admin comes from the ADMIN_EMAIL / ADMIN_PASSWORD seeding in Main.
 * After that,
 * admins are created here, by an existing admin, so the public registration
 * form never
 * has to allow the admin account type.
 */

public class CreateAdminHandler implements ApiEndpoint {
    private final UserDao users;
    private final SessionStore sessions;

    /**
     * Create a new CreateAdminHandler instance.
     * 
     * @param users    used for the admin to check and create the new admin user.
     * @param sessions used to find the current user using the cookie.
     */
    public CreateAdminHandler(UserDao users, SessionStore sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    /**
     * Validate the request and create a new admin user if valid.
     * Responds with 401/403 if the caller is not an admin, 400 if the request is
     * invalid, 409 if the email already exists, and 201 if the new admin was
     * created.
     * 
     * @param exchange the http request
     * @throws Exception May throw an exception if an unexpected network error
     *                   occurs.
     */
    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String callerEmail = ApiRouter.getAuthenticatedAdmin(exchange, sessions, users);
        if (callerEmail == null)
            return; // the helper already sent 401 or 403

        JsonObject body = ApiRouter.readBody(exchange);
        String email = ApiRouter.optString(body, "email");
        String password = ApiRouter.optString(body, "password");

        if (email == null || !email.trim().toLowerCase().endsWith("@wsu.edu")) {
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
            users.createUser(email, password, "admin");
        } catch (SQLException e) {
            // Most likely the unique constraint, if another request created this email
            // first.
            e.printStackTrace();
            ApiRouter.sendJson(exchange, 409, ApiRouter.error("An account with that email already exists"));
            return;
        }

        // A simple audit trail; the password is never logged.
        System.out.println("Admin " + callerEmail + " created admin account " + email.trim().toLowerCase());
        ApiRouter.sendJson(exchange, 201, ApiRouter.success("Admin account created"));
    }

    @Override
    public String getMethod() {
        return "POST";
    }

    @Override
    public String getPath() {
        return "/api/createAdmin";
    }
}