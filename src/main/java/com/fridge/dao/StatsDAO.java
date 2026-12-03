package com.fridge.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fridge.dto.StatsDTO;
import com.fridge.util.DBConnection;

/** Statistics queries for the dashboard (GROUP BY, AVG, COUNT). */
public class StatsDAO {

    /**
     * Everything the dashboard shows, read with one connection:
     * recipe totals and distributions, plus the fridge and favorite counts of one member.
     */
    public StatsDTO load(int userId) throws SQLException {
        StatsDTO stats = new StatsDTO();
        try (Connection conn = DBConnection.getConnection()) {

            // total, and the average of the calories that are known (0 means "no information")
            String totalSql = "SELECT COUNT(*), AVG(NULLIF(calories, 0)) FROM recipes";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(totalSql)) {
                if (rs.next()) {
                    stats.setTotalRecipes(rs.getInt(1));
                    double average = rs.getDouble(2);
                    stats.setAverageCalories(rs.wasNull() ? 0 : (int) Math.round(average));
                }
            }

            stats.setByCategory(StatsDTO.buildItems(groupCounts(conn, "category"), stats.getTotalRecipes()));
            stats.setByCookingMethod(StatsDTO.buildItems(groupCounts(conn, "cooking_method"), stats.getTotalRecipes()));
            stats.setFridgeCount(count(conn, "SELECT COUNT(*) FROM my_fridge WHERE user_id = ?", userId));
            stats.setFavoriteCount(count(conn, "SELECT COUNT(*) FROM favorite_recipes WHERE user_id = ?", userId));
        }
        return stats;
    }

    /** (value, number of recipes) for every value of a column. The column is one of our own constants. */
    private List<Map.Entry<String, Integer>> groupCounts(Connection conn, String column) throws SQLException {
        String sql = "SELECT " + column + ", COUNT(*) FROM recipes GROUP BY " + column;
        List<Map.Entry<String, Integer>> rows = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(new AbstractMap.SimpleEntry<>(rs.getString(1), rs.getInt(2)));
            }
        }
        return rows;
    }

    private int count(Connection conn, String sql, int userId) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
