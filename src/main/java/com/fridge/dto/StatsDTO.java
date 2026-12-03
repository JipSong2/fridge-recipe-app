package com.fridge.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The numbers shown on the dashboard. */
public class StatsDTO {

    /** The label shown for recipes without a category / cooking method. */
    public static final String UNKNOWN_LABEL = "기타";

    /** One bar of a distribution: a label, how many recipes, and the share of all recipes in %. */
    public static class Item {
        private final String label;
        private final int count;
        private final int percent;

        public Item(String label, int count, int percent) {
            this.label = label;
            this.count = count;
            this.percent = percent;
        }

        public String getLabel() {
            return label;
        }

        public int getCount() {
            return count;
        }

        public int getPercent() {
            return percent;
        }
    }

    private int totalRecipes;
    private int averageCalories;     // average of the recipes that have calorie information (0 = none known)
    private List<Item> byCategory = new ArrayList<>();
    private List<Item> byCookingMethod = new ArrayList<>();
    private int fridgeCount;         // ingredients in the member's fridge
    private int favoriteCount;       // favorites of the member

    /**
     * Turns the rows of a "GROUP BY" query into bars.
     * A null or blank label means "unknown": those rows are added together under UNKNOWN_LABEL.
     * The biggest group comes first (same size: by label).
     *
     * @param rows  (label, number of recipes) pairs
     * @param total number of all recipes, the base of the percentages
     */
    public static List<Item> buildItems(List<Map.Entry<String, Integer>> rows, int total) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> row : rows) {
            String label = (row.getKey() == null || row.getKey().isBlank()) ? UNKNOWN_LABEL : row.getKey().trim();
            counts.merge(label, row.getValue(), Integer::sum);
        }

        List<Item> items = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int percent = total <= 0 ? 0 : (int) Math.round(entry.getValue() * 100.0 / total);
            items.add(new Item(entry.getKey(), entry.getValue(), percent));
        }
        items.sort((a, b) -> a.count != b.count ? Integer.compare(b.count, a.count) : a.label.compareTo(b.label));
        return items;
    }

    public int getTotalRecipes() {
        return totalRecipes;
    }

    public void setTotalRecipes(int totalRecipes) {
        this.totalRecipes = totalRecipes;
    }

    public int getAverageCalories() {
        return averageCalories;
    }

    public void setAverageCalories(int averageCalories) {
        this.averageCalories = averageCalories;
    }

    public List<Item> getByCategory() {
        return byCategory;
    }

    public void setByCategory(List<Item> byCategory) {
        this.byCategory = byCategory;
    }

    public List<Item> getByCookingMethod() {
        return byCookingMethod;
    }

    public void setByCookingMethod(List<Item> byCookingMethod) {
        this.byCookingMethod = byCookingMethod;
    }

    public int getFridgeCount() {
        return fridgeCount;
    }

    public void setFridgeCount(int fridgeCount) {
        this.fridgeCount = fridgeCount;
    }

    public int getFavoriteCount() {
        return favoriteCount;
    }

    public void setFavoriteCount(int favoriteCount) {
        this.favoriteCount = favoriteCount;
    }
}
