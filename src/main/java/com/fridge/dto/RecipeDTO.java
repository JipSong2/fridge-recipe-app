package com.fridge.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Recipe information (recipes table + cleaned ingredients).
 * Stage 5 will add the calculated fields (match rate, owned/missing ingredients, favorite flag).
 */
public class RecipeDTO {

    private static final Pattern STEP_NUMBER = Pattern.compile("^[0-9]+\\s*[.)]\\s*");

    private int recipeId;
    private String name;
    private String category;
    private String cookingMethod;
    private int calories;
    private String ingredientsRaw;
    private String thumbnailUrl;
    private String manualSteps;
    private List<RecipeIngredientDTO> ingredients = new ArrayList<>();

    // ---- calculated for one member's fridge (see RecommendService.evaluate); not stored in the database
    private int matchRate;                                              // 0..100 (%)
    private int requiredCount;                                          // ingredients that count (basic seasonings excluded when assumed)
    private List<String> ownedIngredients = new ArrayList<>();          // required and in the fridge
    private List<String> missingIngredients = new ArrayList<>();        // required and NOT in the fridge
    private List<String> assumedBasicIngredients = new ArrayList<>();   // basic seasonings assumed to be at home

    public int getRecipeId() {
        return recipeId;
    }

    public void setRecipeId(int recipeId) {
        this.recipeId = recipeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCookingMethod() {
        return cookingMethod;
    }

    public void setCookingMethod(String cookingMethod) {
        this.cookingMethod = cookingMethod;
    }

    public int getCalories() {
        return calories;
    }

    public void setCalories(int calories) {
        this.calories = calories;
    }

    public String getIngredientsRaw() {
        return ingredientsRaw;
    }

    public void setIngredientsRaw(String ingredientsRaw) {
        this.ingredientsRaw = ingredientsRaw;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getManualSteps() {
        return manualSteps;
    }

    public void setManualSteps(String manualSteps) {
        this.manualSteps = manualSteps;
    }

    /**
     * The cooking steps as a list (manual_steps is joined with "||").
     * The data often starts a step with its own number ("1. 양파를 썬다."); that number is removed here,
     * because the screen numbers the steps itself ("1단계", "2단계", ...). Empty steps are skipped.
     */
    public List<String> getManualStepList() {
        List<String> steps = new ArrayList<>();
        if (manualSteps == null || manualSteps.isBlank()) {
            return steps;
        }
        for (String step : manualSteps.split("\\|\\|")) {
            String cleaned = STEP_NUMBER.matcher(step.trim()).replaceFirst("").trim();
            if (!cleaned.isEmpty()) {
                steps.add(cleaned);
            }
        }
        return steps;
    }

    public List<RecipeIngredientDTO> getIngredients() {
        return ingredients;
    }

    public void setIngredients(List<RecipeIngredientDTO> ingredients) {
        this.ingredients = ingredients;
    }

    public int getMatchRate() {
        return matchRate;
    }

    public void setMatchRate(int matchRate) {
        this.matchRate = matchRate;
    }

    public int getRequiredCount() {
        return requiredCount;
    }

    public void setRequiredCount(int requiredCount) {
        this.requiredCount = requiredCount;
    }

    public List<String> getOwnedIngredients() {
        return ownedIngredients;
    }

    public void setOwnedIngredients(List<String> ownedIngredients) {
        this.ownedIngredients = ownedIngredients;
    }

    public List<String> getMissingIngredients() {
        return missingIngredients;
    }

    public void setMissingIngredients(List<String> missingIngredients) {
        this.missingIngredients = missingIngredients;
    }

    public List<String> getAssumedBasicIngredients() {
        return assumedBasicIngredients;
    }

    public void setAssumedBasicIngredients(List<String> assumedBasicIngredients) {
        this.assumedBasicIngredients = assumedBasicIngredients;
    }
}
