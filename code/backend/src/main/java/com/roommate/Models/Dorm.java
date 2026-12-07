package com.roommate.Models;

import java.util.List;
import java.util.Map;

public class Dorm {
    private String name;
    private Map<String, List<String>> constraints;

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, List<String>> getConstraints() {
        return this.constraints;
    }

    public void setConstraints(Map<String, List<String>> constraints) {
        this.constraints = constraints;
    }
}
