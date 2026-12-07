package com.roommate.Handlers;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
        // 1. Securely verify the user is an Admin or RA
        String adminEmail = ApiRouter.getAuthenticatedAdmin(exchange, sessions, users);
        if (adminEmail == null)
            return; // Error (401/403) already sent

        // 2. Fetch all students
        List<Student> allStudents = users.getAllStudents();

        // 3. Load their preferences
        for (Student s : allStudents) {
            Student fullStudent = preferencesService.getPreferences(s.getId(), s.getEmail());
            if (fullStudent != null) {
                s.setPreferences(fullStudent.getPreferences());
            }
        }

        // 4. Run the matching algorithm
        List<String> results = matchingService.matchStudents(allStudents);

        // 5. Format the response
        JsonArray resultsArray = new JsonArray();
        for (String result : results) {
            resultsArray.add(result);
        }

        JsonObject response = ApiRouter.success("Matching complete. Run by: " + adminEmail);
        response.add("matches", resultsArray);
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