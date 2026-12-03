package com.fridge.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.fridge.dto.UserDTO;
import com.fridge.util.DBConnection;

/**
 * Database access for the users table.
 * Every SQL uses PreparedStatement (prevents SQL injection) and
 * every connection is closed with try-with-resources.
 */
public class UserDAO {

    /** True if the username is already used. */
    public boolean existsByUsername(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserts a new member and returns the generated user_id.
     * Throws SQLIntegrityConstraintViolationException when the username is already used.
     */
    public int insert(UserDTO user) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, salt, nickname) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPasswordHash());
            pstmt.setString(3, user.getSalt());
            pstmt.setString(4, user.getNickname());
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Could not get the generated user_id.");
    }

    /** Finds a member by username (with passwordHash and salt). Returns null if there is none. */
    public UserDTO findByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, salt, nickname, created_at "
                + "FROM users WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    UserDTO user = new UserDTO();
                    user.setUserId(rs.getInt("user_id"));
                    user.setUsername(rs.getString("username"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setSalt(rs.getString("salt"));
                    user.setNickname(rs.getString("nickname"));
                    user.setCreatedAt(rs.getTimestamp("created_at"));
                    return user;
                }
                return null;
            }
        }
    }

    /** Finds a member by number (with passwordHash and salt, for checking a password). Null if there is none. */
    public UserDTO findById(int userId) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, salt, nickname, created_at "
                + "FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    UserDTO user = new UserDTO();
                    user.setUserId(rs.getInt("user_id"));
                    user.setUsername(rs.getString("username"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setSalt(rs.getString("salt"));
                    user.setNickname(rs.getString("nickname"));
                    user.setCreatedAt(rs.getTimestamp("created_at"));
                    return user;
                }
                return null;
            }
        }
    }

    /** Changes the nickname. Returns false if the member does not exist. */
    public boolean updateNickname(int userId, String nickname) throws SQLException {
        String sql = "UPDATE users SET nickname = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, nickname);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }

    /** Stores a new password (hash and salt). Returns false if the member does not exist. */
    public boolean updatePassword(int userId, String passwordHash, String salt) throws SQLException {
        String sql = "UPDATE users SET password_hash = ?, salt = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, passwordHash);
            pstmt.setString(2, salt);
            pstmt.setInt(3, userId);
            return pstmt.executeUpdate() > 0;
        }
    }

    /**
     * Deletes the member. The fridge and the favorites of the member are deleted by the database
     * (ON DELETE CASCADE). Returns false if the member does not exist.
     */
    public boolean delete(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
}
