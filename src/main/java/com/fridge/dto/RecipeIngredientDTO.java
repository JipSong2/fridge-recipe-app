package com.fridge.dto;

/** One cleaned ingredient of a recipe (a row of recipe_ingredients). */
public class RecipeIngredientDTO {

    private final String name;
    private final boolean basic;

    public RecipeIngredientDTO(String name, boolean basic) {
        this.name = name;
        this.basic = basic;
    }

    /** Cleaned ingredient name (words are separated by single spaces, e.g. "다진 마늘"). */
    public String getName() {
        return name;
    }

    /** True if this ingredient is a basic seasoning (is_basic = 1). */
    public boolean isBasic() {
        return basic;
    }

    @Override
    public String toString() {
        return basic ? name + "(basic)" : name;
    }
}
