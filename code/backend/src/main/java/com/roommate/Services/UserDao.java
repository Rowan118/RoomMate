package com.roommate.Services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.roommate.Databases.Database;
import com.roommate.Models.Match;
import com.roommate.Models.Student;

/**
 * Create an abstraction between the user credentials database to separate
 * database management from server logic.
 * It's a service to manage login information by establishing a connection to
 * the login database.
 * It has features for checking and getting account information as well as
 * adding logins.
 */
public class UserDao {

    private final Database db;
    private final PasswordService passwords;

    /**
     * Create a UserDao instance that abstracts the PasswordService and login
     * database away.
     * 
     * @param db        Database object.
     * @param passwords PasswordService object.
     */
    public UserDao(Database db, PasswordService passwords) {
        this.db = db;
        this.passwords = passwords;
    }

    /**
     * Check if a user's e-mail exists within the database.
     * 
     * @param email User e-mail String (eg. test@wsu.edu).
     * @return True if the e-mail address exists in the database.
     * @throws SQLException May throw an SQLException if the database unexpectedly
     *                      fails.
     */
    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection conn = db.connect();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizeEmail(email));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * True if at least one admin account exists in the database.
     */
    public boolean adminExists() throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(account_type) = 'admin' LIMIT 1";
        try (Connection conn = db.connect();
             PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }
    /**
     * Get the account type of a user based on their e-mail address.
     * 
     * @return Account type String. May return null if the e-mail address doesn't
     *         exist.
     * @throws SQLException May throw an SQLException if the database unexpectedly
     *                      fails.
     */
    public String getAccountTypeByEmail(String email) throws SQLException {
        if (emailExists(email)) {
            String sql = "SELECT account_type FROM users WHERE email = ?";
            try (Connection conn = db.connect();
                    PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, normalizeEmail(email));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString("account_type") : null;
                }
            }
        } else {
            return null;
        }
    }

    /**
     * Get the user's ID from their e-mail address.
     * 
     * @param email Email address
     * @return The user's ID
     * @throws SQLException May occur if the SQL operation fails.
     */
    public Long findUserIdByEmail(String email) throws SQLException {
        String sql = "SELECT id FROM users WHERE email = ?";
        try (Connection conn = db.connect();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizeEmail(email));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("id") : null;
            }
        }
    }

    /**
     * Create a new user row in the database.
     * 
     * @param email       The new user's e-mail address.
     * @param rawPassword The new user's raw password text (this will then be stored
     *                    as a hash).
     * @param accountType Specifies whether a user is a student or RA.
     * @throws SQLException May throw an SQLException if the database unexpectedly
     *                      fails.
     */
    public void createUser(String email, String rawPassword, String accountType) throws SQLException {
        String sql = "INSERT INTO users (email, password, account_type) VALUES (?, ?, ?)";
        try (Connection conn = db.connect();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizeEmail(email));
            ps.setString(2, passwords.hash(rawPassword));
            ps.setString(3, accountType);
            ps.executeUpdate();
        }
    }

    /**
     * Check to see if a user's e-mail address exists and if their password matches.
     * 
     * @param email       The user's e-mail address String.
     * @param rawPassword The password the user provides (eg. in the login screen).
     * @return True if the e-mail exists and the password matches.
     * @throws SQLException May throw an SQLException if the database unexpectedly
     *                      fails.
     */
    public boolean credentialsMatch(String email, String rawPassword) throws SQLException {
        String sql = "SELECT password FROM users WHERE email = ?";
        try (Connection conn = db.connect();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizeEmail(email));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false; // unknown email
                }
                return passwords.verify(rawPassword, rs.getString("password"));
            }
        }
    }

    /**
     * Trim e-mail address and make it case insensitive.
     * 
     * @param email E-mail String text.
     * @return Normalized e-mail address String.
     */
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    public List<Student> getAllStudents() throws SQLException {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT id, email FROM users WHERE account_type = 'student'";
        try (Connection conn = db.connect();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                students.add(new Student(rs.getLong("id"), rs.getString("email")));
            }
        }
        return students;
    }

    /**
     * Clears previous matches (useful if an admin runs the algorithm again).
     */
    public void clearMatches() throws SQLException {
        String sql = "DELETE FROM matches";
        try (Connection conn = db.connect(); Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    /**
     * Saves a list of calculated matches to the database.
     */
    public void saveMatches(List<Match> matches) throws SQLException {
        String sql = "INSERT INTO matches (student_id, roommate_id, roommate_email, score, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = db.connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Match m : matches) {
                    ps.setLong(1, m.getStudentId());
                    ps.setLong(2, m.getRoommateId());
                    ps.setString(3, m.getRoommateEmail());
                    ps.setInt(4, m.getScore());
                    ps.setString(5, m.getStatus());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Fetches the match result for a specific student.
     */
    public Match getMatchByStudentId(long studentId) throws SQLException {
        String sql = "SELECT * FROM matches WHERE student_id = ?";
        try (Connection conn = db.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Match(
                            rs.getLong("student_id"),
                            rs.getLong("roommate_id"),
                            rs.getString("roommate_email"),
                            rs.getInt("score"),
                            rs.getString("status"));
                }
            }
        }
        return null;
    }
}
