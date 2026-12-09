package com.Services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roommate.Databases.PreferencesDatabase;
import com.roommate.Models.Match;
import com.roommate.Models.Student;
import com.roommate.Services.MatchingService;

/**
 * Tests the matching algorithm on in-memory students.
 * <p>
 * Most tests use a small schema defined here, so the expected scores don't change when
 * conf/preferences.json is edited. One test at the end runs against the real file.
 * No database file is opened: PreferencesDatabase only stores the path until init() runs.
 */
class MatchingServiceTest {

    /** dorm, room_type and gender are hard; sleep (40) and wake (20) are soft; first_name is ignored. */
    private static final String TEST_SCHEMA = """
        {
          "first_name": { "type": "text", "required": true },
          "dorm":       { "type": "select", "matching": { "type": "hard" } },
          "room_type":  { "type": "select", "matching": { "type": "hard" } },
          "gender":     { "type": "select", "matching": { "type": "hard" } },
          "sleep_time": { "type": "select", "matching": { "type": "soft", "weight": 40 } },
          "wake_time":  { "type": "select", "matching": { "type": "soft", "weight": 20 } }
        }
        """;
    private MatchingService service;

    @BeforeEach
    void setUp() {
        service = serviceFor(JsonParser.parseString(TEST_SCHEMA).getAsJsonObject());
    }

    private static MatchingService serviceFor(JsonObject schema) {
        return new MatchingService(new PreferencesDatabase("unused-by-tests.db", schema));
    }

    private static Map<String, String> basePrefs() {
        Map<String, String> prefs = new HashMap<>();
        prefs.put("first_name", "Test");
        prefs.put("dorm", "Orton");
        prefs.put("room_type", "Double");
        prefs.put("gender", "Woman");
        prefs.put("sleep_time", "Between 11PM-1AM");
        prefs.put("wake_time", "Between 7AM-9AM");
        return prefs;
    }

    private static Student student(long id, Map<String, String> prefs) {
        Student s = new Student(id, "student" + id + "@wsu.edu");
        s.setPreferences(new HashMap<>(prefs));
        return s;
    }

    private static Map<String, String> prefsWith(String... keysAndValues) {
        Map<String, String> prefs = basePrefs();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            if (keysAndValues[i + 1] == null) {
                prefs.remove(keysAndValues[i]);
            } else {
                prefs.put(keysAndValues[i], keysAndValues[i + 1]);
            }
        }
        return prefs;
    }

    private static Match resultFor(List<Match> results, long studentId) {
        List<Match> rows = results.stream().filter(m -> m.getStudentId() == studentId).toList();
        assertEquals(1, rows.size(), "student " + studentId + " should appear exactly once in the results");
        return rows.get(0);
    }

    @Test
    void emptyListGivesNoResults() {
        assertTrue(service.matchStudents(new ArrayList<>()).isEmpty());
    }
}
