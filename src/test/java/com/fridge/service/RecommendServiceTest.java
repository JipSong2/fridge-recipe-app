package com.fridge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.fridge.dto.RecipeDTO;
import com.fridge.dto.RecipeIngredientDTO;
import com.fridge.dto.RecommendResultDTO;

/** Checks the match rate, hiding, sorting and paging without a database. */
class RecommendServiceTest {

    /** Ingredient names ending with "*" are basic seasonings. */
    private static RecipeDTO recipe(int id, String name, int calories, String... ingredients) {
        RecipeDTO recipe = new RecipeDTO();
        recipe.setRecipeId(id);
        recipe.setName(name);
        recipe.setCalories(calories);
        List<RecipeIngredientDTO> list = new ArrayList<>();
        for (String ingredient : ingredients) {
            boolean basic = ingredient.endsWith("*");
            list.add(new RecipeIngredientDTO(basic ? ingredient.substring(0, ingredient.length() - 1) : ingredient, basic));
        }
        recipe.setIngredients(list);
        return recipe;
    }

    private static RecommendService.Options options(boolean assumeBasic, int minRate, String sort, int page, int size) {
        return new RecommendService.Options(assumeBasic, minRate, sort, page, size);
    }

    private static RecommendService.Options defaults() {
        return options(true, 0, RecommendService.SORT_MATCH, 1, 10);
    }

    private static List<Integer> ids(RecommendResultDTO result) {
        return result.getRecipes().stream().map(RecipeDTO::getRecipeId).collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ match rate

    @Test
    void matchRateAndMissingIngredientsWhenBasicSeasoningsAreAssumed() {
        RecipeDTO tofu = recipe(1, "두부조림", 100, "두부", "대파", "양파", "고추장", "소금*");
        RecommendResultDTO result = RecommendService.recommend(List.of(tofu), List.of("두부", "대파", "양파"), defaults());

        assertEquals(1, result.getTotalCount());
        RecipeDTO r = result.getRecipes().get(0);
        assertEquals(4, r.getRequiredCount());                         // 소금 is not required
        assertEquals(75, r.getMatchRate());                            // 3 / 4
        assertEquals(List.of("두부", "대파", "양파"), r.getOwnedIngredients());
        assertEquals(List.of("고추장"), r.getMissingIngredients());
        assertEquals(List.of("소금"), r.getAssumedBasicIngredients());
    }

    @Test
    void basicSeasoningsCountWhenNotAssumed() {
        RecipeDTO tofu = recipe(1, "두부조림", 100, "두부", "대파", "양파", "고추장", "소금*");
        RecommendResultDTO result = RecommendService.recommend(List.of(tofu), List.of("두부", "대파", "양파"),
                options(false, 0, RecommendService.SORT_MATCH, 1, 10));

        RecipeDTO r = result.getRecipes().get(0);
        assertEquals(5, r.getRequiredCount());
        assertEquals(60, r.getMatchRate());                            // 3 / 5
        assertEquals(List.of("고추장", "소금"), r.getMissingIngredients());
        assertTrue(r.getAssumedBasicIngredients().isEmpty());
    }

    @Test
    void ownedBasicSeasoningCountsWhenNotAssumed() {
        RecipeDTO r1 = recipe(1, "달걀찜", 100, "달걀", "소금*");
        RecommendResultDTO result = RecommendService.recommend(List.of(r1), List.of("계란", "소금"),
                options(false, 0, RecommendService.SORT_MATCH, 1, 10));
        assertEquals(100, result.getRecipes().get(0).getMatchRate());
    }

    @Test
    void rateIsRounded() {
        RecipeDTO twoOfThree = recipe(1, "a", 0, "두부", "대파", "양파");
        RecipeDTO oneOfEight = recipe(2, "b", 0, "두부", "a1", "a2", "a3", "a4", "a5", "a6", "a7");
        RecommendResultDTO result = RecommendService.recommend(List.of(twoOfThree, oneOfEight),
                List.of("두부", "대파"), defaults());
        assertEquals(67, result.getRecipes().stream().filter(r -> r.getRecipeId() == 1).findFirst().get().getMatchRate());
        assertEquals(13, result.getRecipes().stream().filter(r -> r.getRecipeId() == 2).findFirst().get().getMatchRate()); // 12.5 -> 13
    }

    @Test
    void synonymsAndPreparationNotesCountAsOwned() {
        RecipeDTO r1 = recipe(1, "볶음", 0, "달걀", "마늘다진것", "고추장");
        RecommendResultDTO result = RecommendService.recommend(List.of(r1), List.of("계란", "다진마늘"), defaults());
        assertEquals(List.of("달걀", "마늘다진것"), result.getRecipes().get(0).getOwnedIngredients());
        assertEquals(67, result.getRecipes().get(0).getMatchRate());
    }

    @Test
    void similarSoundingIngredientsAreNotCounted() {
        RecipeDTO r1 = recipe(1, "무침", 0, "고추장", "새우젓", "감자전분");
        assertEquals(0, RecommendService.recommend(List.of(r1), List.of("고추", "새우", "감자"), defaults()).getTotalCount());
    }

    // ------------------------------------------------------------------ hiding

    @Test
    void recipesWithoutAnyOwnedIngredientAreHidden() {
        RecipeDTO none = recipe(1, "x", 0, "소고기", "무");
        RecipeDTO some = recipe(2, "y", 0, "두부", "무");
        RecommendResultDTO result = RecommendService.recommend(List.of(none, some), List.of("두부"), defaults());
        assertEquals(List.of(2), ids(result));
    }

    @Test
    void recipesWithoutRequiredIngredientsAreSkipped() {
        RecipeDTO onlyBasic = recipe(1, "물", 0, "소금*", "물*");   // nothing required when basics are assumed
        RecipeDTO noIngredients = recipe(2, "빈 레시피", 0);
        RecommendResultDTO result = RecommendService.recommend(List.of(onlyBasic, noIngredients),
                List.of("소금", "물"), defaults());
        assertEquals(0, result.getTotalCount());
    }

    @Test
    void emptyFridgeGivesNoRecommendations() {
        RecipeDTO r1 = recipe(1, "x", 0, "두부");
        RecommendResultDTO result = RecommendService.recommend(List.of(r1), List.of(), defaults());
        assertEquals(0, result.getTotalCount());
        assertEquals(1, result.getTotalPages());
        assertTrue(result.getRecipes().isEmpty());
    }

    @Test
    void minimumRateFilter() {
        List<RecipeDTO> recipes = List.of(
                recipe(1, "100", 0, "두부", "대파"),                     // 100
                recipe(2, "75", 0, "두부", "대파", "양파", "무"),          // 75
                recipe(3, "50", 0, "두부", "소고기"),                    // 50
                recipe(4, "25", 0, "두부", "소고기", "무", "감자"));       // 25
        List<String> fridge = List.of("두부", "대파", "양파");
        assertEquals(List.of(1, 2, 3), ids(RecommendService.recommend(recipes, fridge,
                options(true, 50, RecommendService.SORT_MATCH, 1, 10))));
        assertEquals(List.of(1), ids(RecommendService.recommend(recipes, fridge,
                options(true, 100, RecommendService.SORT_MATCH, 1, 10))));
    }

    // ------------------------------------------------------------------ sorting

    @Test
    void sortByMatchRateThenFewerMissing() {
        List<RecipeDTO> recipes = List.of(
                recipe(1, "A", 0, "두부", "대파", "무"),                              // 67 %, 1 missing
                recipe(2, "B", 0, "두부", "대파", "양파", "무", "감자", "소고기"),        // 2/6 = 33 %, 4 missing
                recipe(3, "C", 0, "두부", "대파"));                                  // 100 %
        // fridge owns 두부, 대파; recipe 2 has 4 missing of 6 (33 %)
        RecommendResultDTO result = RecommendService.recommend(recipes, List.of("두부", "대파"), defaults());
        assertEquals(List.of(3, 1, 2), ids(result));

        // same rate, fewer missing first: 2/3 (missing 1) before 4/6 (missing 2)
        List<RecipeDTO> tie = List.of(
                recipe(10, "more missing", 0, "두부", "대파", "양파", "무", "감자", "소고기"),  // 3/6 = 50 %, 3 missing
                recipe(11, "fewer missing", 0, "두부", "소고기"));                          // 1/2 = 50 %, 1 missing
        assertEquals(List.of(11, 10), ids(RecommendService.recommend(tie, List.of("두부", "대파", "양파"), defaults())));
    }

    @Test
    void sortByCalories() {
        List<RecipeDTO> recipes = List.of(
                recipe(1, "high", 500, "두부"),
                recipe(2, "zero calories", 0, "두부", "무"),     // 0 = "no information", sorted like any number
                recipe(3, "low, good match", 100, "두부"),
                recipe(4, "low, worse match", 100, "두부", "무"));
        RecommendResultDTO result = RecommendService.recommend(recipes, List.of("두부"),
                options(true, 0, RecommendService.SORT_CALORIE, 1, 10));
        assertEquals(List.of(2, 3, 4, 1), ids(result));   // 0, then 100 (better match first), then 500
    }

    // ------------------------------------------------------------------ paging

    private static List<RecipeDTO> many(int count) {
        List<RecipeDTO> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            list.add(recipe(i, "r" + i, 0, "두부"));
        }
        return list;
    }

    @Test
    void pagingCutsThePages() {
        List<RecipeDTO> recipes = many(25);
        RecommendResultDTO p1 = RecommendService.recommend(recipes, List.of("두부"), options(true, 0, "match", 1, 10));
        RecommendResultDTO p3 = RecommendService.recommend(recipes, List.of("두부"), options(true, 0, "match", 3, 10));
        assertEquals(10, p1.getRecipes().size());
        assertEquals(5, p3.getRecipes().size());
        assertEquals(3, p1.getTotalPages());
        assertEquals(25, p1.getTotalCount());
        assertEquals(List.of(21, 22, 23, 24, 25), ids(p3));
    }

    @Test
    void invalidPageNumbersAreCorrected() {
        List<RecipeDTO> recipes = many(25);
        assertEquals(3, RecommendService.recommend(recipes, List.of("두부"), options(true, 0, "match", 9, 10)).getPage());
        assertEquals(1, RecommendService.recommend(recipes, List.of("두부"), options(true, 0, "match", 0, 10)).getPage());
        assertEquals(1, RecommendService.recommend(recipes, List.of("두부"), options(true, 0, "match", -5, 10)).getPage());
    }

    @Test
    void pageNumberWindowHasTenButtons() {
        List<RecipeDTO> recipes = many(300); // 30 pages of 10
        List<String> fridge = List.of("두부");
        assertEquals(List.of(1, 10), window(recipes, fridge, 1));
        assertEquals(List.of(1, 10), window(recipes, fridge, 5));
        assertEquals(List.of(1, 10), window(recipes, fridge, 6));    // the current page is always inside the window
        assertEquals(List.of(2, 11), window(recipes, fridge, 7));
        assertEquals(List.of(10, 19), window(recipes, fridge, 15));
        assertEquals(List.of(21, 30), window(recipes, fridge, 30));  // the last window is full again

        // fewer pages than buttons: only the existing pages
        assertEquals(List.of(1, 3), window(many(25), fridge, 2));
        assertEquals(List.of(3, 12), window(many(120), fridge, 12));  // 12 pages: the last window is 3..12 (10 buttons)
        assertEquals(List.of(1, 10), window(many(120), fridge, 1));
        assertEquals(List.of(1, 1), window(many(5), fridge, 1));
    }

    private static List<Integer> window(List<RecipeDTO> recipes, List<String> fridge, int page) {
        RecommendResultDTO result = RecommendService.recommend(recipes, fridge, options(true, 0, "match", page, 10));
        return List.of(result.getFirstPage(), result.getLastPage());
    }

    // ------------------------------------------------------------------ detail page use

    @Test
    void evaluateFillsTheFieldsEvenWhenNothingIsOwned() {
        RecipeDTO r = recipe(1, "x", 0, "소고기", "무", "소금*");
        RecommendService.evaluate(r, RecommendService.canonicalNames(List.of("두부")), true);
        assertEquals(0, r.getMatchRate());
        assertEquals(List.of("소고기", "무"), r.getMissingIngredients());
        assertEquals(List.of("소금"), r.getAssumedBasicIngredients());
    }

    @Test
    void evaluatingTwiceDoesNotAddUp() {
        RecipeDTO r = recipe(1, "x", 0, "두부", "무");
        List<String> fridge = RecommendService.canonicalNames(List.of("두부"));
        RecommendService.evaluate(r, fridge, true);
        RecommendService.evaluate(r, fridge, true);
        assertEquals(1, r.getOwnedIngredients().size());
        assertEquals(1, r.getMissingIngredients().size());
        assertEquals(50, r.getMatchRate());
    }
}
