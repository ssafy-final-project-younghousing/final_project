package com.youthhousing.housingsupport.application;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MedianIncomeServiceTest {
    private static final String TABLE = """
        <table><caption>연도별 기준중위소득</caption><tr><th>2026년</th>
        <td>2,564,238</td><td>4,199,292</td><td>5,359,036</td><td>6,494,738</td>
        <td>7,556,719</td><td>8,555,952</td><td>9,515,150</td></tr></table>
        """;

    @Test
    void yearAndHouseholdAmountsRemainWonAndPercentagesRoundToOneWon() {
        var result = MedianIncomeService.parse(TABLE).get(2026);
        assertEquals(7, result.items().size());
        assertEquals(2564238L, result.items().getFirst().medianMonthlyWon());
        assertEquals(1282119L, result.items().getFirst().pct50Won());
        assertEquals(6494738L, result.items().get(3).pct100Won());
        assertEquals(11335079L, result.items().get(4).pct150Won());
    }

    @Test
    void changedColumnsOrMissingOfficialTableNeverProducePartialIncomeRows() {
        assertThrows(IllegalStateException.class, () -> MedianIncomeService.parse(TABLE.replace("<td>9,515,150</td>", "")));
        assertThrows(IllegalStateException.class, () -> MedianIncomeService.parse("<table><tr><td>2026</td></tr></table>"));
    }
}
