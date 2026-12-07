package com.roommate.Models;

public abstract class User {
    private long id;
    private String email;
    private String accountType;

    public User(long id, String email, String accountType) {
        this.id = id;
        this.email = email;
        this.accountType = accountType;
    }

    public long getId() {
        return this.id;
    }

    public String getEmail() {
        return this.email;
    }

    public String getAccountType() {
        return this.accountType;
    }
}
