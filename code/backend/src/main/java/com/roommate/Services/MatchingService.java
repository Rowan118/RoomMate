package com.roommate.Services;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.roommate.Databases.PreferencesDatabase;
import com.roommate.Models.Match;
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
    public List<Match> matchStudents(List<Student> students) {
        JsonObject schema = preferencesDb.getSchema();
        List<MatchPair> allPairs = new ArrayList<>();
        Set<Long> matchedStudentIds = new HashSet<>();
        List<Match> finalMatches = new ArrayList<>();

        // 1. PRE-PROCESSING: Handle Single Rooms immediately
        List<Student> studentsLookingForRoommates = new ArrayList<>();
        for (Student s : students) {
            if ("Single".equals(s.getPreference("room_type"))) {
                matchedStudentIds.add(s.getId());
                finalMatches.add(new Match(s.getId(), -1, null, 0, "SINGLE"));
            } else {
                studentsLookingForRoommates.add(s);
            }
        }

        // 2. Calculate scores
        for (int i = 0; i < studentsLookingForRoommates.size(); i++) {
            for (int j = i + 1; j < studentsLookingForRoommates.size(); j++) {
                Student a = studentsLookingForRoommates.get(i);
                Student b = studentsLookingForRoommates.get(j);

                if (!passesHardConstraints(a, b, schema))
                    continue;

                int score = calculateScore(a, b, schema);
                allPairs.add(new MatchPair(a, b, score));
            }
        }

        // 3. Sort and pair up
        allPairs.sort((p1, p2) -> Integer.compare(p2.score, p1.score));

        for (MatchPair pair : allPairs) {
            if (!matchedStudentIds.contains(pair.a.getId()) && !matchedStudentIds.contains(pair.b.getId())) {
                matchedStudentIds.add(pair.a.getId());
                matchedStudentIds.add(pair.b.getId());
                // Add a match for both A and B
                finalMatches.add(new Match(pair.a.getId(), pair.b.getId(), pair.b.getEmail(), pair.score, "MATCHED"));
                finalMatches.add(new Match(pair.b.getId(), pair.a.getId(), pair.a.getEmail(), pair.score, "MATCHED"));
            }
        }

        // 4. Handle leftover students
        for (Student s : students) {
            if (!matchedStudentIds.contains(s.getId())) {
                finalMatches.add(new Match(s.getId(), -1, null, 0, "WAITLIST"));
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

                // If either is blank, they haven't finished their profile.
                // Reject the match.
                if (valA.isEmpty() || valB.isEmpty()) {
                    return false;
                }

                if (!valA.equals(valB)) {
                    return false;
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

                // NEW: If either student left it blank, don't award points!
                if (valA.isEmpty() || valB.isEmpty()) {
                    continue;
                }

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