package com.fridge.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.fridge.dto.RecipeIngredientDTO;

/**
 * Checks the ingredient cleaning rules (design 4.1, 4.2).
 * Most samples are shortened copies of REAL recipes from the Open API (the recipe number is given),
 * so these tests also document what the real data looks like.
 */
class IngredientParserTest {

    /** "name" or "name*" (basic seasoning), joined by "|" - easy to compare. */
    private static String show(String raw) {
        List<RecipeIngredientDTO> list = IngredientParser.parse(raw);
        return list.stream()
                .map(i -> i.isBasic() ? i.getName() + "*" : i.getName())
                .collect(Collectors.joining("|"));
    }

    // ------------------------------------------------------------------ quantities, brackets

    @Test
    void removesQuantitiesAndBrackets() {
        assertEquals("두부|달걀|소금*", show("두부 80g(2/5모), 달걀 1개, 소금 약간"));
    }

    @Test
    void doesNotCutUnitLettersInsideNames() {
        // "대" of 대파 and "모" of 모짜렐라치즈 are unit letters, but must stay in the name
        assertEquals("물*|대파|국간장*", show("물 1컵, 대파 1대, 국간장 1큰술"));
        assertEquals("오렌지주스|모짜렐라치즈", show("100% 오렌지주스 1컵, 모짜렐라치즈 50g"));
    }

    @Test
    void commaInsideBracketsDoesNotSplitIngredient() {
        assertEquals("소금*|후추*", show("소금(굵은소금, 약간), 후추 약간"));
        assertEquals("소금*", show("소금(굵은소금"));
        // recipe 294
        assertEquals("돼지고기|무|양파", show("육수 돼지고기(앞다리살, 100g), 무(70g), 양파(40g)"));
    }

    @Test
    void fractionsFillerWordsAndSizes() {
        assertEquals("고춧가루*", show("고춧가루 1/2큰술"));
        assertEquals("삼겹살", show("약 200g 삼겹살"));
        assertEquals("다시마|멸치", show("다시마(5x5cm) 1장, 멸치 10마리"));
        // recipe 431: "10x10cm" is a size, not an ingredient word
        assertEquals("전복|찹쌀|다시마|건조 자른미역",
                show("전복 100g, 찹쌀 70g, 다시마 사방 10x10cm\n건조 자른미역 3g"));
    }

    // ------------------------------------------------------------------ titles and headings

    @Test
    void titleAndHeadingLinesAreSkipped() {
        // recipe 28: the first line is the recipe title, "고명" is a heading
        String raw = "새우두부계란찜\n"
                + "연두부 75g(3/4모), 칵테일새우 20g(5마리), 달걀 30g(1/2개), 생크림 13g(1큰술), "
                + "설탕 5g(1작은술), 무염버터 5g(1작은술)\n"
                + "고명\n"
                + "시금치 10g(3줄기)";
        assertEquals("연두부|칵테일새우|달걀|생크림|설탕*|무염버터|시금치", show(raw));

        // recipe 18
        String raw18 = "버섯볶음\n새송이버섯 100g(3개), 올리브유 10g(2작은술)\n두유 소스\n"
                + "두유 20g(1⅓큰술), 생크림 10g(2작은술), 청양고추 5g(1/2개), 후추 약간\n곁들임\n새싹채소 20g";
        assertEquals("새송이버섯|올리브유*|두유|생크림|청양고추|후추*|새싹채소", show(raw18));
    }

    @Test
    void aBareBasicSeasoningLineIsKept() {
        assertEquals("소금*|후춧가루*", show("소금\n후춧가루"));
    }

    // ------------------------------------------------------------------ group labels

    @Test
    void groupLabelsAtTheStartOfALineAreRemoved() {
        // recipe 219: 볶음밥 / 미나리볶음고추장 are names of parts of the dish, trailing comma at the end
        String raw219 = "볶음밥 쌀(100g), 아스파라거스(5g), 새송이버섯(10g), 달걀(40g)\n"
                + "문어(20g), 새우살(20g), 주꾸미(15g)\n"
                + "미나리볶음고추장 무(20g), 우엉(10g), 미나리(5g),";
        assertEquals("쌀|아스파라거스|새송이버섯|달걀|문어|새우살|주꾸미|무|우엉|미나리", show(raw219));

        // recipe 277: 재료 / 완자 / 육수 / 양념
        String raw277 = "재료 통조림 햄(30g), 우유(100g)\n"
                + "완자 다진 돼지고기(20g), 다진 파(5g), 다진 마늘(5g)\n"
                + "육수 사골육수(300g), 다시마(5g)\n"
                + "양념 들깻가루(15g)";
        assertEquals("통조림 햄|우유|다진 돼지고기|다진 파|다진 마늘*|사골육수|다시마|들깻가루", show(raw277));

        // recipe 300: labels ending with 양념 / 드레싱
        String raw300 = "저염간장양념 저염간장(2.5g), 물(25g), 설탕(3g)\n허브오일드레싱 저염소금(1g), 식초(5g)";
        assertEquals("저염간장*|물*|설탕*|저염소금*|식초*", show(raw300));
    }

    @Test
    void labelsWithMoreWordsAreRemovedUpToTheLastLabelWord() {
        assertEquals("된장", show("닭고기 삶는 재료 된장 1큰술"));
        assertEquals("다진 파", show("고기 밑간 다진 파 5g"));
        assertEquals("물*", show("육수 재료 물 1컵"));
    }

    @Test
    void aLabelIsRemovedInTheMiddleOfALineToo() {
        assertEquals("양파|통계피", show("양파 10g, 소스 통계피 1g"));
    }

    @Test
    void riskyLabelShapesAreOnlyTrustedAtTheStartOfALine() {
        // 일식된장 미소 is one ingredient (recipe 713); at a line start the same shape would be a label
        assertEquals("무|일식된장 미소", show("무(10g), 일식된장 미소(10g)"));
        // a word alone is never removed
        assertEquals("통조림 햄", show("통조림 햄 30g"));
        assertEquals("사골육수", show("사골육수 300g"));
    }

    @Test
    void labelWithColonAndMarks() {
        assertEquals("닭고기", show("주재료 : 닭고기 300g"));
        assertEquals("돼지고기|간장*", show("[주재료] 돼지고기 200g, [양념] 간장 2큰술"));
        assertEquals("닭살|소금*|후춧가루*", show("- 닭가슴살 : 닭살(100g), 소금(0.2g), 후춧가루(0.02g)"));
        assertEquals("간장*|사과식초*", show("●소스 : 간장 1큰술, 사과식초 1큰술"));
    }

    @Test
    void groupWordAloneIsNotAnIngredient() {
        // recipe 774: the line starts with "재료 1인분 ..."
        assertEquals("봄동|깻잎", show("재료 1인분 봄동 10g, 깻잎 6g"));
    }

    // ------------------------------------------------------------------ broken data

    @Test
    void htmlTagsAreLineBreaks() {
        // recipe 791 (shortened): <br /> between two groups, a [heading] in brackets without a comma before it
        String raw791 = "밥 140g, 오징어 10g [소스 소개] 저나트륨 양념간장:간장 6g, 물 30g<br />"
                + "저나트륨 초고추장:고추장 1g, 식초 0.5g,설탕 0.5g";
        assertEquals("밥|오징어|간장*|물*|고추장|식초*|설탕*", show(raw791));

        // recipe 986 (shortened)
        String raw986 = "홍고추 2g, 캔참치 20g<strong>[드래싱]</strong> 올리브오일 2g, 레드와인식초 2g";
        assertEquals("홍고추|캔참치|올리브오일*|레드와인식초*", show(raw986));
    }

    @Test
    void missingCommaAfterAQuantityIsRepaired() {
        // recipe 125: "표고버섯 30g(2개) 근대 10g"
        assertEquals("현미|무|표고버섯|근대|올리브오일*",
                show("●주재료 : 현미 140g(2/3컵), 무 35g(1/20개), 표고버섯 30g(2개) 근대 10g, 올리브오일 15g(1큰술)"));
        // recipe 1005 (shortened): a bracket ends an ingredient too
        assertEquals("참기름*|소금*|팥|설탕*|당근",
                show("참기름적당량, 소금적당량 [팥소]팥 15g, 설탕 10g [당근조림] 당근 20g"));
    }

    @Test
    void circledNumbersSeparateIngredients() {
        assertEquals("양파|당근", show("①양파 1개 ②당근 1개"));
    }

    @Test
    void removesDuplicates() {
        assertEquals("양파", show("양파 1/2개, 양파 약간"));
        assertEquals("다진 마늘*", show("다진 마늘 5g, 다진마늘 약간"));
    }

    @Test
    void emptyInputGivesEmptyList() {
        assertTrue(IngredientParser.parse(null).isEmpty());
        assertTrue(IngredientParser.parse("").isEmpty());
        assertTrue(IngredientParser.parse("   ").isEmpty());
        assertTrue(IngredientParser.parse(".").isEmpty()); // recipe 799
    }

    // ------------------------------------------------------------------ basic seasonings

    @Test
    void basicSeasoningRules() {
        assertTrue(IngredientParser.isBasic("소금"));
        assertTrue(IngredientParser.isBasic("국간장"));        // contains 간장
        assertTrue(IngredientParser.isBasic("다진 마늘"));     // spaces are ignored
        assertTrue(IngredientParser.isBasic("물"));
        assertTrue(IngredientParser.isBasic("올리브오일"));
        assertTrue(IngredientParser.isBasic("정종"));
        assertTrue(IngredientParser.isBasic("튀김기름"));
        assertTrue(IngredientParser.isBasic("마늘 다진것"));
        assertTrue(IngredientParser.isBasic("참깨"));
        assertFalse(IngredientParser.isBasic("물엿"));         // one-letter entries need an exact match
        assertFalse(IngredientParser.isBasic("마늘"));
        assertFalse(IngredientParser.isBasic("굴소스"));
    }
}
