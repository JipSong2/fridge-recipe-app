package com.fridge.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fridge.dto.FavoriteDTO;
import com.fridge.dto.RecipeDTO;
import com.fridge.util.DBConnection;

/**
 * Database access for the favorite_recipes table.
 * Every query contains the user_id (from the session), so a member only sees and changes his or her own favorites.
 */
public class FavoriteDAO {

    /** The favorites of one member with the recipe data, newest first. */
    public List<FavoriteDTO> findByUser(int userId) throws SQLException {
        String sql = "SELECT f.fav_id, f.user_id, f.recipe_id, f.memo, f.saved_at, "
                + "r.name, r.category, r.cooking_method, r.calories, r.thumbnail_url "
                + "FROM favorite_recipes f JOIN recipes r ON r.recipe_id = f.recipe_id "
                + "WHERE f.user_id = ? ORDER BY f.saved_at DESC, f.fav_id DESC";
        List<FavoriteDTO> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    RecipeDTO recipe = new RecipeDTO();
                    recipe.setRecipeId(rs.getInt("recipe_id"));
                    recipe.setName(rs.getString("name"));
                    recipe.setCategory(rs.getString("category"));
                    recipe.setCookingMethod(rs.getString("cooking_method"));
                    recipe.setCalories(rs.getInt("calories"));
                    recipe.setThumbnailUrl(rs.getString("thumbnail_url"));

                    FavoriteDTO favorite = new FavoriteDTO();
                    favorite.setFavId(rs.getInt("fav_id"));
                    favorite.setUserId(rs.getInt("user_id"));
                    favorite.setRecipeId(rs.getInt("recipe_id"));
                    favorite.setMemo(rs.getString("memo"));
                    favorite.setSavedAt(rs.getTimestamp("saved_at"));
                    favorite.setRecipe(recipe);
                    list.add(favorite);
                }
            }
        }
        return list;
    }

    /** The numbers of all recipes this member has saved (to show the right button on the list page). */
    public Set<Integer> findRecipeIdsByUser(int userId) throws SQLException {
        String sql = "SELECT recipe_id FROM favorite_recipes WHERE user_id = ?";
        Set<Integer> ids = new HashSet<>();
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    /** True if this member has saved this recipe. */
    public boolean isFavorite(int userId, int recipeId) throws SQLException {
        String sql = "SELECT 1 FROM favorite_recipes WHERE user_id = ? AND recipe_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, recipeId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Saves a recipe as favorite.
     * Throws SQLIntegrityConstraintViolationException when the member already saved it
     * (UNIQUE user_id + recipe_id).
     */
    public void insert(int userId, int recipeId) throws SQLException {
        String sql = "INSERT INTO favorite_recipes (user_id, recipe_id) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, recipeId);
            pstmt.executeUpdate();
        }
    }

    /**
     * Removes a favorite (and its memo).
     *
     * @return true if a row was deleted, false if this member had not saved the recipe
     */
    public boolean delete(int userId, int recipeId) throws SQLException {
        String sql = "DELETE FROM favorite_recipes WHERE user_id = ? AND recipe_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, recipeId);
            return pstmt.executeUpdate() > 0;
        }
    }

    /**
     * Writes the memo of a favorite; null removes the memo (the favorite stays).
     *
     * @return true if the member has this favorite, false otherwise
     */
    public boolean updateMemo(int userId, int recipeId, String memo) throws SQLException {
        String sql = "UPDATE favorite_recipes SET memo = ? WHERE user_id = ? AND recipe_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (memo == null) {
                pstmt.setNull(1, Types.VARCHAR);
            } else {
                pstmt.setString(1, memo);
            }
            pstmt.setInt(2, userId);
            pstmt.setInt(3, recipeId);
            return pstmt.executeUpdate() > 0;
        }
    }
}
