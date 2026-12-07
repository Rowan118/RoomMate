package com.roommate;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roommate.Databases.PreferencesDatabase;
import com.roommate.Models.Student;
import com.roommate.Services.MatchingService;

public class MatchingTest {
    public static void main(String configurationPath) throws Exception {
        // 1. Load your actual preferences.json schema
        String jsonContent = new String(Files.readAllBytes(Paths.get(configurationPath + "/preferences.json")));
        JsonObject schema = JsonParser.parseString(jsonContent).getAsJsonObject();
        System.out.println("Reading json at " + configurationPath + "/preferences.json");

        // 2. Set up a dummy database (in-memory) just so MatchingService has the schema
        PreferencesDatabase db = new PreferencesDatabase(":memory:", schema);
        db.init();

        MatchingService matcher = new MatchingService(db);

        // 3. Create some dummy Students
        Student alice = new Student(1, "alice@wsu.edu");
        Student bob = new Student(2, "bob@wsu.edu");
        Student charlie = new Student(3, "charlie@wsu.edu");

        // Alice and Bob are a perfect match
        alice.getPreferences().put("dorm", "Regents");
        alice.getPreferences().put("gender", "Woman");
        alice.getPreferences().put("room_type", "Double"); // <-- ADD THIS
        alice.getPreferences().put("sleep_time", "Before 9PM");

        bob.getPreferences().put("dorm", "Regents");
        bob.getPreferences().put("gender", "Woman");
        bob.getPreferences().put("room_type", "Double"); // <-- ADD THIS
        bob.getPreferences().put("sleep_time", "Before 9PM");

        // Charlie is in a different dorm (Hard Constraint failure)
        charlie.getPreferences().put("dorm", "Orton");
        charlie.getPreferences().put("gender", "Man");
        charlie.getPreferences().put("room_type", "Double"); // <-- ADD THIS
        charlie.getPreferences().put("sleep_time", "Before 9PM");

        // 4. Run the matching algorithm
        List<Student> students = Arrays.asList(alice, bob, charlie);
        List<String> results = matcher.matchStudents(students);

        // 5. Print the results
        System.out.println("--- MATCHING RESULTS ---");
        for (String result : results) {
            System.out.println(result);
        }
    }
}