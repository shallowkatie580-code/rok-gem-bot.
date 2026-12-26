package com.gemscout.rok;

import org.junit.Test;
import static org.junit.Assert.*;

public class GemMineOcrAnalyzerTest {
    @Test public void recognizesFreeLevelTwoDeposit() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "Level 2 Gem Deposit\\nReserves 20\\nGatherer None\\nOwner [ABC]\\nGATHER");
        assertTrue(o.isGemDeposit);
        assertEquals(2, o.level);
        assertEquals(20, o.reserves);
        assertTrue(o.free);
        assertFalse(o.occupied);
    }

    @Test public void recognizesOccupiedLevelOneDeposit() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "Level 1 Gem Deposit\\nReserves 10\\nGatherer Player123");
        assertTrue(o.isGemDeposit);
        assertEquals(1, o.level);
        assertTrue(o.occupied);
        assertFalse(o.free);
    }

    @Test public void doesNotAssumeUnknownGathererIsFree() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "Level 2 Gem Deposit\\nReserves 20");
        assertTrue(o.isGemDeposit);
        assertFalse(o.gathererKnown);
        assertFalse(o.free);
    }

    @Test public void rejectsUnrelatedText() {
        assertFalse(GemMineOcrAnalyzer.parse("City Hall Upgrade").isGemDeposit);
    }
    @Test public void formatsAnalysisAsReadableMultipleLines() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "Level 2 Gem Deposit\\nReserves 20\\nGatherer None");
        String display = o.toDisplayText("sample");
        assertTrue(display.contains("\\nالمستوى: 2"));
        assertTrue(display.contains("\\nالحالة:"));
        assertFalse(display.contains("\\\\n"));
    }

}
