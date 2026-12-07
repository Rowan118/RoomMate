package com.roommate.Services;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.roommate.Databases.PreferencesDatabase;
import com.roommate.Models.Student;

public class MatchingService {

    private final PreferencesDatabase preferencesDb;

    public MatchingService(PreferencesDatabase preferencesDb) {
        this.preferencesDb = preferencesDb;
    }

    /**
     * The main entry point to match a list of students.
     * 
     * @param students All students who have submitted preferences.
     * @return A list of matched pairs. (You can create a MatchResult class later).
     */
    public List<String> matchStudents(List<Student> students) {
        JsonObject schema = preferencesDb.getSchema();
        List<MatchPair> allPairs = new ArrayList<>();

        // 1. Calculate scores for every possible pair
        for (int i = 0; i < students.size(); i++) {
            for (int j = i + 1; j < students.size(); j++) {
                Student a = students.get(i);
                Student b = students.get(j);

                // Check if they are eligible (Hard Constraints)
                if (!passesHardConstraints(a, b, schema)) {
                    continue; // Score is 0, they cannot match. Skip.
                }

                // Calculate Soft Constraints
                int score = calculateScore(a, b, schema);
                allPairs.add(new MatchPair(a, b, score));
            }
        }

        // 2. Sort pairs by highest score first
        allPairs.sort((p1, p2) -> Integer.compare(p2.score, p1.score));

        // 3. Greedily pair them up
        Set<Long> matchedStudentIds = new HashSet<>();
        List<String> finalMatches = new ArrayList<>();

        for (MatchPair pair : allPairs) {
            // If neither student has been matched yet...
            if (!matchedStudentIds.contains(pair.a.getId()) && !matchedStudentIds.contains(pair.b.getId())) {
                matchedStudentIds.add(pair.a.getId());
                matchedStudentIds.add(pair.b.getId());

                // For now, just formatting a string output. Later, you can return a Match
                // model.
                finalMatches.add(pair.a.getEmail() + " <--> " + pair.b.getEmail() + " (Score: " + pair.score + ")");
            }
        }

        // 4. Handle anyone left over (odd number of students)
        for (Student s : students) {
            if (!matchedStudentIds.contains(s.getId())) {
                finalMatches.add(s.getEmail() + " <--> [WAITLIST]");
            }
        }

        return finalMatches;
    }

    /**
     * Checks if two students fail any "hard" constraints.
     */
    private boolean passesHardConstraints(Student a, Student b, JsonObject schema) {
        for (String key : schema.keySet()) {
            JsonObject config = schema.getAsJsonObject(key);
            if (!config.has("matching"))
                continue;

            JsonObject matching = config.getAsJsonObject("matching");
            String type = matching.get("type").getAsString();

            if ("hard".equals(type)) {
                String valA = a.getPreference(key);
                String valB = b.getPreference(key);
                if (!valA.equals(valB)) {
                    return false; // They differ on a hard constraint (e.g., Dorm or Gender)
                }
            }
        }
        return true;
    }

    /**
     * Calculates the compatibility score based on "soft" constraints.
     */
    private int calculateScore(Student a, Student b, JsonObject schema) {
        int totalScore = 0;

        for (String key : schema.keySet()) {
            JsonObject config = schema.getAsJsonObject(key);
            if (!config.has("matching"))
                continue;

            JsonObject matching = config.getAsJsonObject("matching");
            String type = matching.get("type").getAsString();

            if ("soft".equals(type)) {
                String valA = a.getPreference(key);
                String valB = b.getPreference(key);

                // If they match on a soft constraint, add the weight from the JSON
                if (valA.equals(valB)) {
                    totalScore += matching.get("weight").getAsInt();
                }
            }
        }
        return totalScore;
    }

    /**
     * Helper class to hold a pair and their score before matching.
     */
    private static class MatchPair {
        Student a;
        Student b;
        int score;

        MatchPair(Student a, Student b, int score) {
            this.a = a;
            this.b = b;
            this.score = score;
        }
    }
}