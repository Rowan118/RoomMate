package com.roommate.Models;

import java.util.HashMap;
import java.util.Map;

public class Student extends User {
    private Map<String, String> preferences;

    public Student(long id, String email) {
        super(id, email, "student");
        this.preferences = new HashMap<>();
    }

    public Map<String, String> getPreferences() {
        return this.preferences;
    }

    public void setPreferences(Map<String, String> preferences) {
        this.preferences = preferences;
    }

    public String getPreference(String key) {
        String value = this.preferences.get(key);
        // If the value is null (or missing), return an empty string
        return value == null ? "" : value;
    }

}
