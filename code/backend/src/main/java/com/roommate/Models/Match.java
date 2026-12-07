package com.roommate.Models;

public class Match {
    private long studentId;
    private long roommateId; // -1 if no roommate (single/waitlist)
    private String roommateEmail; // null if no roommate
    private int score;
    private String status; // "MATCHED", "SINGLE", "WAITLIST"

    public Match(long studentId, long roommateId, String roommateEmail, int score, String status) {
        this.studentId = studentId;
        this.roommateId = roommateId;
        this.roommateEmail = roommateEmail;
        this.score = score;
        this.status = status;
    }

    public long getStudentId() {
        return studentId;
    }

    public long getRoommateId() {
        return roommateId;
    }

    public String getRoommateEmail() {
        return roommateEmail;
    }

    public int getScore() {
        return score;
    }

    public String getStatus() {
        return status;
    }
}