package com.fridge.dto;

import java.util.List;

/** One page of the recommendation list plus what the page buttons need. */
public class RecommendResultDTO {

    private final List<RecipeDTO> recipes;   // the recipes of the current page
    private final int page;                  // current page (1-based, already corrected to a valid number)
    private final int totalPages;            // at least 1
    private final int totalCount;            // recipes of all pages
    private final int firstPage;             // first number button (a window of up to 10 numbers)
    private final int lastPage;              // last number button

    public RecommendResultDTO(List<RecipeDTO> recipes, int page, int totalPages, int totalCount,
            int firstPage, int lastPage) {
        this.recipes = recipes;
        this.page = page;
        this.totalPages = totalPages;
        this.totalCount = totalCount;
        this.firstPage = firstPage;
        this.lastPage = lastPage;
    }

    public List<RecipeDTO> getRecipes() {
        return recipes;
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getFirstPage() {
        return firstPage;
    }

    public int getLastPage() {
        return lastPage;
    }
}
