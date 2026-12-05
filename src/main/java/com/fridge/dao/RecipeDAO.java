package com.fridge.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fridge.dto.RecipeDTO;
import com.fridge.dto.RecipeIngredientDTO;
import com.fridge.util.DBConnection;

/**
 * Database access for recipes and recipe_ingredients.
 * Stage 3: saving (one recipe = one transaction) and counting.
 * Search queries are added in stage 5.
 */
public class RecipeDAO {

    private static final String UPSERT_RECIPE =
            "INSERT INTO recipes (recipe_id, name, category, cooking_method, calories, "
            + "ingredients_raw, thumbnail_url, manual_steps) VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE name = VALUES(name), category = VALUES(category), "
            + "cooking_method = VALUES(cooking_method), calories = VALUES(calories), "
            + "ingredients_raw = VALUES(ingredients_raw), thumbnail_url = VALUES(thumbnail_url), "
            + "manual_steps = VALUES(manual_steps)";

    private static final String DELETE_INGREDIENTS =
            "DELETE FROM recipe_ingredients WHERE recipe_id = ?";

    private static final String INSERT_INGREDIENT =
            "INSERT INTO recipe_ingredients (recipe_id, ingredient_name, is_basic) VALUES (?, ?, ?)";

    /**
     * Saves one recipe and its ingredients using the given connection.
     * It does NOT commit: the caller commits after success and rolls back after an error,
     * so that "one recipe = one transaction" while a single connection is reused for all recipes.
     *
     * An existing recipe is updated (not deleted and re-inserted), so favorites that point to it stay.
     * Its ingredients are replaced by the new ones.
     */
    public void save(Connection conn, RecipeDTO recipe) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(UPSERT_RECIPE)) {
            pstmt.setInt(1, recipe.getRecipeId());
            pstmt.setString(2, recipe.getName());
            pstmt.setString(3, recipe.getCategory());
            pstmt.setString(4, recipe.getCookingMethod());
            pstmt.setInt(5, recipe.getCalories());
            pstmt.setString(6, recipe.getIngredientsRaw());
            pstmt.setString(7, recipe.getThumbnailUrl());
            pstmt.setString(8, recipe.getManualSteps());
            pstmt.executeUpdate();
        }
        try (PreparedStatement pstmt = conn.prepareStatement(DELETE_INGREDIENTS)) {
            pstmt.setInt(1, recipe.getRecipeId());
            pstmt.executeUpdate();
        }
        List<RecipeIngredientDTO> ingredients = recipe.getIngredients();
        if (ingredients != null && !ingredients.isEmpty()) {
            try (PreparedStatement pstmt = conn.prepareStatement(INSERT_INGREDIENT)) {
                for (RecipeIngredientDTO ingredient : ingredients) {
                    pstmt.setInt(1, recipe.getRecipeId());
                    pstmt.setString(2, ingredient.getName());
                    pstmt.setBoolean(3, ingredient.isBasic());
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
            }
        }
    }

    /**
     * Recipes (with their ingredients) that match the conditions. A condition that is null or blank is ignored.
     * Only what the list needs is loaded (no ingredient text, no cooking steps).
     * Every value is bound with PreparedStatement.
     *
     * @param keyword       part of the recipe name
     * @param category      exact category (RCP_PAT2), e.g. 반찬
     * @param cookingMethod exact cooking method (RCP_WAY2), e.g. 끓이기
     */
    public List<RecipeDTO> search(String keyword, String category, String cookingMethod) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<String> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND r.name LIKE ?");
            params.add("%" + escapeLike(keyword.trim()) + "%");
        }
        if (category != null && !category.isBlank()) {
            where.append(" AND r.category = ?");
            params.add(category);
        }
        if (cookingMethod != null && !cookingMethod.isBlank()) {
            where.append(" AND r.cooking_method = ?");
            params.add(cookingMethod);
        }

        String recipeSql = "SELECT r.recipe_id, r.name, r.category, r.cooking_method, r.calories, r.thumbnail_url "
                + "FROM recipes r" + where + " ORDER BY r.recipe_id";
        String ingredientSql = "SELECT ri.recipe_id, ri.ingredient_name, ri.is_basic "
                + "FROM recipe_ingredients ri JOIN recipes r ON r.recipe_id = ri.recipe_id"
                + where + " ORDER BY ri.recipe_id, ri.ri_id";

        Map<Integer, RecipeDTO> byId = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement pstmt = conn.prepareStatement(recipeSql)) {
                bind(pstmt, params);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        RecipeDTO recipe = new RecipeDTO();
                        recipe.setRecipeId(rs.getInt("recipe_id"));
                        recipe.setName(rs.getString("name"));
                        recipe.setCategory(rs.getString("category"));
                        recipe.setCookingMethod(rs.getString("cooking_method"));
                        recipe.setCalories(rs.getInt("calories"));
                        recipe.setThumbnailUrl(rs.getString("thumbnail_url"));
                        byId.put(recipe.getRecipeId(), recipe);
                    }
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement(ingredientSql)) {
                bind(pstmt, params);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        RecipeDTO recipe = byId.get(rs.getInt("recipe_id"));
                        if (recipe != null) {
                            recipe.getIngredients().add(
                                    new RecipeIngredientDTO(rs.getString("ingredient_name"), rs.getBoolean("is_basic")));
                        }
                    }
                }
            }
        }
        return new ArrayList<>(byId.values());
    }

    /**
     * One recipe with every field (ingredient text, cooking steps) and its ingredients in the original order.
     *
     * @return the recipe, or null if there is no recipe with this number
     */
    public RecipeDTO findById(int recipeId) throws SQLException {
        String recipeSql = "SELECT recipe_id, name, category, cooking_method, calories, ingredients_raw, "
                + "thumbnail_url, manual_steps FROM recipes WHERE recipe_id = ?";
        String ingredientSql = "SELECT ingredient_name, is_basic FROM recipe_ingredients "
                + "WHERE recipe_id = ? ORDER BY ri_id";

        try (Connection conn = DBConnection.getConnection()) {
            RecipeDTO recipe;
            try (PreparedStatement pstmt = conn.prepareStatement(recipeSql)) {
                pstmt.setInt(1, recipeId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    recipe = new RecipeDTO();
                    recipe.setRecipeId(rs.getInt("recipe_id"));
                    recipe.setName(rs.getString("name"));
                    recipe.setCategory(rs.getString("category"));
                    recipe.setCookingMethod(rs.getString("cooking_method"));
                    recipe.setCalories(rs.getInt("calories"));
                    recipe.setIngredientsRaw(rs.getString("ingredients_raw"));
                    recipe.setThumbnailUrl(rs.getString("thumbnail_url"));
                    recipe.setManualSteps(rs.getString("manual_steps"));
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement(ingredientSql)) {
                pstmt.setInt(1, recipeId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        recipe.getIngredients().add(
                                new RecipeIngredientDTO(rs.getString("ingredient_name"), rs.getBoolean("is_basic")));
                    }
                }
            }
            return recipe;
        }
    }

    /** The name of a recipe, or null if there is no recipe with this number. */
    public String findName(int recipeId) throws SQLException {
        String sql = "SELECT name FROM recipes WHERE recipe_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, recipeId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** The categories that really exist in the data (for the filter list). */
    public List<String> findCategories() throws SQLException {
        return findDistinct("category");
    }

    /** The cooking methods that really exist in the data (for the filter list). */
    public List<String> findCookingMethods() throws SQLException {
        return findDistinct("cooking_method");
    }

    private List<String> findDistinct(String column) throws SQLException {
        // the column name is one of our own two constants, never user input
        String sql = "SELECT DISTINCT " + column + " FROM recipes WHERE " + column + " IS NOT NULL AND "
                + column + " <> '' ORDER BY " + column;
        List<String> values = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                values.add(rs.getString(1));
            }
        }
        return values;
    }

    private static void bind(PreparedStatement pstmt, List<String> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            pstmt.setString(i + 1, params.get(i));
        }
    }

    /** Makes %, _ and \ in a search word ordinary characters for LIKE. */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** Every distinct ingredient name used by the saved recipes (to check whether a fridge ingredient is known). */
    public List<String> findDistinctIngredientNames() throws SQLException {
        String sql = "SELECT DISTINCT ingredient_name FROM recipe_ingredients";
        List<String> names = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                names.add(rs.getString(1));
            }
        }
        return names;
    }

    /** Number of saved recipes. */
    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM recipes";
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
