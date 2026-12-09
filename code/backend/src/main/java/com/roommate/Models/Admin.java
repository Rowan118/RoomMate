package com.roommate.Models;

public class Admin extends User {
    private String assignedDorm;

    public Admin(long id, String email) {
        super(id, email, "Admin");
    }
    
    public String getAssignedDorm() {
        return assignedDorm;
    }

    public void setAssignedDorm(String assignedDorm) {
        this.assignedDorm = assignedDorm;
    }
}
