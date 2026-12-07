package com.roommate.Handlers;

import java.util.List;

import com.google.gson.JsonObject;
import com.roommate.Models.Match;
import com.roommate.Models.Student;
import com.roommate.Services.MatchingService;
import com.roommate.Services.PreferencesService;
import com.roommate.Services.SessionStore;
import com.roommate.Services.UserDao;
import com.sun.net.httpserver.HttpExchange;

public class AdminRunMatchingHandler implements ApiEndpoint {
    private final UserDao users;
    private final SessionStore sessions;
    private final PreferencesService preferencesService;
    private final MatchingService matchingService;

    public AdminRunMatchingHandler(UserDao users, SessionStore sessions, PreferencesService preferencesService,
            MatchingService matchingService) {
        this.users = users;
        this.sessions = sessions;
        this.preferencesService = preferencesService;
        this.matchingService = matchingService;
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String adminEmail = ApiRouter.getAuthenticatedAdmin(exchange, sessions, users);
        if (adminEmail == null)
            return;

        List<Student> allStudents = users.getAllStudents();
        for (Student s : allStudents) {
            Student fullStudent = preferencesService.getPreferences(s.getId(), s.getEmail());
            if (fullStudent != null)
                s.setPreferences(fullStudent.getPreferences());
        }

        // 1. Run the algorithm
        List<Match> results = matchingService.matchStudents(allStudents);

        // 2. Save to database
        users.clearMatches(); // Clear old results if re-running
        users.saveMatches(results);

        // 3. Return a summary
        JsonObject response = ApiRouter.success("Matching complete and saved to database. Run by: " + adminEmail);
        response.addProperty("total_matches_processed", results.size());
        ApiRouter.sendJson(exchange, 200, response);
    }

    @Override
    public String getMethod() {
        return "POST";
    }

    @Override
    public String getPath() {
        return "/api/runMatching";
    }
}