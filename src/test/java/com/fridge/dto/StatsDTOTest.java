package com.fridge.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Checks how the rows of a GROUP BY query become the bars of the dashboard. */
class StatsDTOTest {

    private static Map.Entry<String, Integer> row(String label, int count) {
        return new AbstractMap.SimpleEntry<>(label, count);
    }

    @Test
    void percentagesAreRoundedAndTheBiggestGroupComesFirst() {
        List<StatsDTO.Item> items = StatsDTO.buildItems(
                List.of(row("후식", 100), row("반찬", 600), row("국&찌개", 300)), 1000);

        assertEquals(List.of("반찬", "국&찌개", "후식"), items.stream().map(StatsDTO.Item::getLabel).toList());
        assertEquals(List.of(60, 30, 10), items.stream().map(StatsDTO.Item::getPercent).toList());
        assertEquals(List.of(600, 300, 100), items.stream().map(StatsDTO.Item::getCount).toList());
    }

    @Test
    void roundingUsesTheNearestWholePercent() {
        List<StatsDTO.Item> items = StatsDTO.buildItems(List.of(row("a", 1), row("b", 2)), 3);
        assertEquals(67, items.get(0).getPercent());   // b: 66.67
        assertEquals(33, items.get(1).getPercent());   // a: 33.33
    }

    @Test
    void emptyOrMissingLabelsAreAddedTogetherAsOther() {
        List<StatsDTO.Item> items = StatsDTO.buildItems(
                List.of(row(null, 5), row("", 3), row("  ", 2), row("반찬", 20)), 30);

        assertEquals(2, items.size());
        assertEquals("반찬", items.get(0).getLabel());
        assertEquals(StatsDTO.UNKNOWN_LABEL, items.get(1).getLabel());
        assertEquals(10, items.get(1).getCount());      // 5 + 3 + 2
        assertEquals(33, items.get(1).getPercent());
    }

    @Test
    void sameSizeGroupsAreSortedByLabel() {
        List<StatsDTO.Item> items = StatsDTO.buildItems(List.of(row("찌기", 4), row("굽기", 4), row("볶기", 4)), 12);
        assertEquals(List.of("굽기", "볶기", "찌기"), items.stream().map(StatsDTO.Item::getLabel).toList());
    }

    @Test
    void noRecipesGiveNoDivisionByZero() {
        assertTrue(StatsDTO.buildItems(List.of(), 0).isEmpty());
        List<StatsDTO.Item> items = StatsDTO.buildItems(List.of(row("반찬", 0)), 0);
        assertEquals(0, items.get(0).getPercent());
    }
}
