package com.fridge.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.fridge.dto.FridgeItemDTO;
import com.fridge.util.DBConnection;

/**
 * Database access for the my_fridge table.
 * Every query contains the user_id, so a member can only see and change his or her own ingredients.
 * The user_id always comes from the session, never from the request.
 */
public class FridgeDAO {

    /** The ingredients of one member, newest first. */
    public List<FridgeItemDTO> findByUser(int userId) throws SQLException {
        String sql = "SELECT fridge_id, user_id, ingredient_name, reg_date FROM my_fridge "
                + "WHERE user_id = ? ORDER BY reg_date DESC, fridge_id DESC";
        List<FridgeItemDTO> items = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    FridgeItemDTO item = new FridgeItemDTO();
                    item.setFridgeId(rs.getInt("fridge_id"));
                    item.setUserId(rs.getInt("user_id"));
                    item.setIngredientName(rs.getString("ingredient_name"));
                    item.setRegDate(rs.getTimestamp("reg_date"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    /** Only the ingredient names of one member (for matching). */
    public List<String> findNamesByUser(int userId) throws SQLException {
        String sql = "SELECT ingredient_name FROM my_fridge WHERE user_id = ?";
        List<String> names = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString(1));
                }
            }
        }
        return names;
    }

    /**
     * Adds an ingredient to the fridge of a member and returns the new fridge_id.
     * Throws SQLIntegrityConstraintViolationException when the member already has this ingredient
     * (UNIQUE user_id + ingredient_name).
     */
    public int insert(int userId, String ingredientName) throws SQLException {
        String sql = "INSERT INTO my_fridge (user_id, ingredient_name) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, ingredientName);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Could not get the generated fridge_id.");
    }

    
    
    /**
     * Removes an ingredient of this member.
     *
     * @return true if a row was deleted, 
     * false if there was no such ingredient for this member
     * (already deleted, or it belongs to somebody else)
     */
    public boolean delete(int userId, int fridgeId) throws SQLException {
        String sql = "DELETE FROM my_fridge WHERE fridge_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, fridgeId);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }

    
    
    
    /**
     * Removes several ingredients of this member at once.
     * Ids that belong to somebody else (or do not exist) are simply not deleted.
     *
     * @return how many rows were deleted
     */
    public int deleteSelected(int userId, List<Integer> fridgeIds) throws SQLException {
        if (fridgeIds.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder("DELETE FROM my_fridge WHERE user_id = ? AND fridge_id IN (");
        for (int i = 0; i < fridgeIds.size(); i++) {
            sql.append(i == 0 ? "?" : ", ?");   // only placeholders: every value is bound
        }
        sql.append(")");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            pstmt.setInt(1, userId);
            for (int i = 0; i < fridgeIds.size(); i++) {
                pstmt.setInt(i + 2, fridgeIds.get(i));
            }
            return pstmt.executeUpdate();
        }
    }

    /**
     * Empties the fridge of this member.
     *
     * @return how many rows were deleted
     */
    public int deleteAll(int userId) throws SQLException {
        String sql = "DELETE FROM my_fridge WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate();
        }
    }
}
