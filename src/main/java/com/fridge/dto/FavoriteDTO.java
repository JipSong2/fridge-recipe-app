package com.fridge.dto;

import java.sql.Timestamp;

/** One favorite of a member: the saved recipe, the memo and when it was saved. */
public class FavoriteDTO {

    private int favId;
    private int userId;
    private int recipeId;
    private String memo;          // may be null (no memo)
    private Timestamp savedAt;
    private RecipeDTO recipe;     // name, category, cooking method, calories, thumbnail

    public int getFavId() {
        return favId;
    }

    public void setFavId(int favId) {
        this.favId = favId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getRecipeId() {
        return recipeId;
    }

    public void setRecipeId(int recipeId) {
        this.recipeId = recipeId;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo;
    }

    public Timestamp getSavedAt() {
        return savedAt;
    }

    public void setSavedAt(Timestamp savedAt) {
        this.savedAt = savedAt;
    }

    public RecipeDTO getRecipe() {
        return recipe;
    }

    public void setRecipe(RecipeDTO recipe) {
        this.recipe = recipe;
    }
}
