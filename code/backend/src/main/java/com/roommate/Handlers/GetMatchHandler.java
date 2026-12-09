package com.roommate.Handlers;

import com.google.gson.JsonObject;
import com.roommate.Models.Match;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

public class GetMatchHandler implements ApiEndpoint {
    private final UserDao users;
    private final SessionStore sessions;

    public GetMatchHandler(UserDao users, SessionStore sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        Long userId = ApiRouter.getAuthenticatedUserId(exchange, sessions, users);
        if (userId == null)
            return;

        Match match = users.getMatchByStudentId(userId);

        if (match == null) {
            ApiRouter.sendJson(exchange, 404, ApiRouter
                    .error("You are currently not assigned to anyone right now. Please wait for your assigned roommate to be found."));
            return;
        }

        JsonObject matchJson = new JsonObject();
        matchJson.addProperty("status", match.getStatus());
        matchJson.addProperty("score", match.getScore());

        if ("MATCHED".equals(match.getStatus())) {
            matchJson.addProperty("roommate_email", match.getRoommateEmail());
        }

        JsonObject response = ApiRouter.success("Match retrieved");
        response.add("match", matchJson);
        ApiRouter.sendJson(exchange, 200, response);
    }

    @Override
    public String getMethod() {
        return "GET";
    }

    @Override
    public String getPath() {
        return "/api/getMatch";
    }
}