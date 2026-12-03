package com.fridge.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

import com.fridge.dto.RecipeDTO;
import com.fridge.dto.RecipeIngredientDTO;
import com.fridge.dto.RecommendResultDTO;
import com.fridge.util.IngredientMatcher;

/**
 * [core logic] Match rate, missing ingredients, hiding, sorting and paging of the recommendation list.
 * It works only on the objects it gets (no database), so it can be tested without MySQL.
 */
public final class RecommendService {

    public static final String SORT_MATCH = "match";     // match rate high to low
    public static final String SORT_CALORIE = "calorie"; // calories low to high

    private static final int PAGE_WINDOW = 10; // number buttons shown at once

    /**
     * What the member asked for.
     *
     * @param assumeBasic true: basic seasonings are assumed to be at home (not required)
     * @param minRate     recipes below this match rate (%) are left out (0 = no limit)
     * @param sort        SORT_MATCH or SORT_CALORIE
     * @param page        wanted page, 1-based (corrected when out of range)
     * @param pageSize    recipes per page
     */
    public record Options(boolean assumeBasic, int minRate, String sort, int page, int pageSize) {
    }

    private RecommendService() {
    }

    /**
     * Evaluates every candidate against the fridge, drops the recipes that do not fit,
     * sorts the rest and returns the wanted page.
     * A recipe is dropped when it has no required ingredient at all, or when the member owns none of them (0 %).
     */
    public static RecommendResultDTO recommend(List<RecipeDTO> candidates, Collection<String> fridgeNames,
            Options options) {
        List<String> fridge = canonicalNames(fridgeNames);

        List<RecipeDTO> fitting = new ArrayList<>();
        if (!fridge.isEmpty()) {
            for (RecipeDTO recipe : candidates) {
                evaluate(recipe, fridge, options.assumeBasic());
                boolean usable = recipe.getRequiredCount() > 0 && !recipe.getOwnedIngredients().isEmpty();
                if (usable && recipe.getMatchRate() >= options.minRate()) {
                    fitting.add(recipe);
                }
            }
        }

        fitting.sort(comparator(options.sort()));
        return paginate(fitting, options.page(), options.pageSize());
    }

    /**
     * Fills the calculated fields of one recipe for one fridge:
     * required count, owned / missing ingredients, assumed basic seasonings and the match rate.
     * Also used by the detail page.
     *
     * @param canonicalFridge fridge names already turned into canonical form (see {@link #canonicalNames})
     */
    public static void evaluate(RecipeDTO recipe, List<String> canonicalFridge, boolean assumeBasic) {
        List<String> owned = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> assumedBasic = new ArrayList<>();

        for (RecipeIngredientDTO ingredient : recipe.getIngredients()) {
            if (assumeBasic && ingredient.isBasic()) {
                assumedBasic.add(ingredient.getName());
            } else if (IngredientMatcher.matchesAny(canonicalFridge, ingredient.getName())) {
                owned.add(ingredient.getName());
            } else {
                missing.add(ingredient.getName());
            }
        }

        int required = owned.size() + missing.size();
        recipe.setRequiredCount(required);
        recipe.setOwnedIngredients(owned);
        recipe.setMissingIngredients(missing);
        recipe.setAssumedBasicIngredients(assumedBasic);
        // required = 0 would divide by zero: such a recipe has no rate (and is never listed)
        recipe.setMatchRate(required == 0 ? 0 : (int) Math.round(owned.size() * 100.0 / required));
    }

    /** Fridge names in canonical form, without empty names and duplicates. */
    public static List<String> canonicalNames(Collection<String> names) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String name : names) {
            String canonical = IngredientMatcher.canonical(name);
            if (!canonical.isEmpty()) {
                result.add(canonical);
            }
        }
        return new ArrayList<>(result);
    }

    // ------------------------------------------------------------------ sorting and paging

    private static Comparator<RecipeDTO> comparator(String sort) {
        Comparator<RecipeDTO> byMatch = Comparator
                .comparingInt(RecipeDTO::getMatchRate).reversed()
                .thenComparingInt(r -> r.getMissingIngredients().size()); // same rate: fewer missing first
        Comparator<RecipeDTO> result;
        if (SORT_CALORIE.equals(sort)) {
            // calories 0 ("no information") are sorted like any other number
            result = Comparator.comparingInt(RecipeDTO::getCalories).thenComparing(byMatch);
        } else {
            result = byMatch;
        }
        return result.thenComparingInt(RecipeDTO::getRecipeId); // stable, repeatable order
    }

    private static RecommendResultDTO paginate(List<RecipeDTO> sorted, int wantedPage, int pageSize) {
        int size = Math.max(1, pageSize);
        int total = sorted.size();
        int totalPages = Math.max(1, (total + size - 1) / size);
        int page = Math.min(Math.max(1, wantedPage), totalPages);

        int from = Math.min((page - 1) * size, total);
        int to = Math.min(from + size, total);
        List<RecipeDTO> pageItems = new ArrayList<>(sorted.subList(from, to));

        // a window of up to 10 number buttons that contains the current page
        int first = Math.max(1, page - PAGE_WINDOW / 2);
        int last = Math.min(totalPages, first + PAGE_WINDOW - 1);
        first = Math.max(1, last - PAGE_WINDOW + 1);

        return new RecommendResultDTO(pageItems, page, totalPages, total, first, last);
    }
}
