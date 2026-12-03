package com.fridge.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Checks how the cooking steps are turned into a list for the detail page. */
class RecipeDTOTest {

    private static RecipeDTO withSteps(String manualSteps) {
        RecipeDTO recipe = new RecipeDTO();
        recipe.setManualSteps(manualSteps);
        return recipe;
    }

    @Test
    void stepsAreSplitAndTheirOwnNumbersAreRemoved() {
        // shortened from a real recipe: every step starts with "N. "
        RecipeDTO recipe = withSteps("1. 새송이버섯은 굵게 채썬 후 노릇하게 볶는다.||2. 소스 팬에 두유, 생크림을 넣고 졸인다.||3. 접시에 담는다.");
        assertEquals(List.of("새송이버섯은 굵게 채썬 후 노릇하게 볶는다.", "소스 팬에 두유, 생크림을 넣고 졸인다.", "접시에 담는다."),
                recipe.getManualStepList());
    }

    @Test
    void stepsWithoutNumbersStayAsTheyAre() {
        assertEquals(List.of("양파를 썬다.", "볶는다."), withSteps("양파를 썬다.||볶는다.").getManualStepList());
    }

    @Test
    void otherNumberFormsAndNumbersInsideTheTextAreHandled() {
        assertEquals(List.of("양파를 썬다."), withSteps("2) 양파를 썬다.").getManualStepList());
        assertEquals(List.of("물 200ml를 붓는다."), withSteps("1. 물 200ml를 붓는다.").getManualStepList()); // only the leading number goes
        assertEquals(List.of("5분간 끓인다."), withSteps("5분간 끓인다.").getManualStepList());               // no dot: not a step number
    }

    @Test
    void emptyPartsAreSkipped() {
        assertEquals(List.of("끓인다.", "담는다."), withSteps("1. 끓인다.|| ||2. 담는다.||").getManualStepList());
    }

    @Test
    void noStepsGiveAnEmptyList() {
        assertTrue(withSteps(null).getManualStepList().isEmpty());
        assertTrue(withSteps("").getManualStepList().isEmpty());
        assertTrue(withSteps("   ").getManualStepList().isEmpty());
    }
}
