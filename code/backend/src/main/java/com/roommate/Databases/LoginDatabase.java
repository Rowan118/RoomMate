package com.roommate.Databases;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * LoginDatabase
 */
public class LoginDatabase extends Database {

    /**
     * Create a new login SQLite database.
     * Contains user e-mail, password hashes, and login attempts.
     * 
     * @param filePath Path to the SQLite database file.
     */
    public LoginDatabase(String filePath) {
        super(filePath);
    }

    /**
     * (non-Javadoc)
     * 
     * @see com.roommate.Databases.Database#init()
     */
    @Override
    public void init() {
        String sqlUsers = """
                CREATE TABLE IF NOT EXISTS users (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    account_type    TEXT NOT NULL,
                    email           TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    password        TEXT NOT NULL,
                    created_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;

        String sqlMatches = """
                CREATE TABLE IF NOT EXISTS matches (
                    student_id      INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
                    roommate_id     INTEGER REFERENCES users(id) ON DELETE CASCADE,
                    roommate_email  TEXT,
                    score           INTEGER NOT NULL,
                    status          TEXT NOT NULL,
                    created_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;

        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sqlUsers);
            st.execute(sqlMatches);
        } catch (SQLException e) {
            throw new RuntimeException("Could not initialize database", e);
        }
    }
}
