package com.roommate.Models;

public class RA extends User {
    private String assignedDorm;

    public RA(long id, String email) {
        super(id, email, "RA");
    }
    
    public String getAssignedDorm() {
        return assignedDorm;
    }

    public void setAssignedDorm(String assignedDorm) {
        this.assignedDorm = assignedDorm;
    }
}
