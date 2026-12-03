package com.fridge.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Checks "is this the same ingredient?" (design 4.3, rule C).
 * The pairs come from the real ingredient names of the Open API recipes.
 */
class IngredientMatcherTest {

    private static boolean same(String fridge, String recipe) {
        return IngredientMatcher.matches(fridge, recipe);
    }

    @Test
    void canonicalFormRemovesSpacesNotesAndLeadingWords() {
        assertEquals("마늘", IngredientMatcher.canonical(" 다진 마늘 "));
        assertEquals("마늘", IngredientMatcher.canonical("마늘 다진 것"));
        assertEquals("마늘", IngredientMatcher.canonical("마늘다진것"));
        assertEquals("붉은고추", IngredientMatcher.canonical("송송 썬 붉은 고추"));
        assertEquals("", IngredientMatcher.canonical(null));
    }

    @Test
    void synonymsAreTheSameIngredient() {
        assertTrue(same("계란", "달걀"));
        assertTrue(same("달걀", " 달 걀 "));
        assertTrue(same("소고기", "쇠고기"));
        assertTrue(same("전분", "녹말가루"));
        assertTrue(same("후추", "후춧가루"));
        assertTrue(same("표고버섯", "표고"));
        assertTrue(same("올리브유", "엑스트라버진올리브오일"));
    }

    @Test
    void greenOnionFamily() {
        assertTrue(same("파", "대파"));
        assertTrue(same("대파", "쪽파"));
        assertTrue(same("대파", "다진 파"));
        assertFalse(same("파", "양파"));      // 양파 is not a kind of 파
        assertFalse(same("양파", "쪽파"));
        assertFalse(same("파", "파프리카"));
    }

    @Test
    void preparationNotesDoNotMatter() {
        assertTrue(same("마늘", "다진 마늘"));
        assertTrue(same("마늘", "마늘다진것"));
        assertTrue(same("다진마늘", "마늘"));
        assertTrue(same("표고", "표고버섯마른것"));
        assertTrue(same("고추", "송송 썬 붉은 고추"));
    }

    @Test
    void endsWithMatchesButContainsDoesNot() {
        assertTrue(same("고추", "청양고추"));
        assertTrue(same("청양고추", "고추"));
        assertTrue(same("표고버섯", "건표고버섯"));
        assertTrue(same("호박", "애호박"));
        // different ingredients that merely contain the name:
        assertFalse(same("고추", "고추장"));
        assertFalse(same("새우", "새우젓"));
        assertFalse(same("감자", "감자전분"));
        assertFalse(same("감자", "감자녹말가루"));
        assertFalse(same("마늘", "마늘종"));
        assertFalse(same("호박", "호박잎"));
        assertFalse(same("오이", "오이피클"));
        assertFalse(same("표고버섯", "표고버섯가루"));
        // two different kinds of the same family stay different:
        assertFalse(same("청양고추", "홍고추"));
    }

    @Test
    void bodyPartsAreTheSameIngredient() {
        assertTrue(same("새우", "새우살"));
        assertTrue(same("돼지고기", "돼지고기등심"));
        assertTrue(same("쇠고기", "다진 쇠고기 등심"));
        assertTrue(same("계란", "달걀흰자"));
        assertFalse(same("돼지고기", "소고기"));
    }

    @Test
    void oneLetterNamesNeedAnExactMatch() {
        assertTrue(same("무", "무"));
        assertFalse(same("무", "무청"));
        assertFalse(same("배", "배추"));
    }

    @Test
    void emptyNamesNeverMatch() {
        assertFalse(same("", "마늘"));
        assertFalse(same("마늘", ""));
        assertFalse(same(null, null));
    }
}
