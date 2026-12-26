package com.gemscout.rok;

import org.junit.Test;
import static org.junit.Assert.*;

public class GemMineOcrAnalyzerTest {
    @Test public void recognizesLevelTwoAndReserves() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Level 2 Gem Deposit\\nReserves: 495\\nGatherer: None");
        assertTrue(o.isGemDeposit); assertEquals(2, o.level); assertEquals(495, o.reserves); assertTrue(o.free);
    }
    @Test public void acceptsDifferentLabelOrderAndThousandsSeparators() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Gem Deposit\\nLevel: 2\\nReserves 1,495");
        assertTrue(o.isGemDeposit); assertEquals(2, o.level); assertEquals(1495, o.reserves);
    }
    @Test public void doesNotAssumeUnknownGathererIsFree() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Level 2 Gem Deposit\\nReserves 20");
        assertTrue(o.isGemDeposit); assertFalse(o.gathererKnown); assertFalse(o.free);
    }
    @Test public void recognizesOccupiedMine() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Level 1 Gem Deposit\\nReserves 10\\nGatherer: Player123");
        assertTrue(o.isGemDeposit); assertTrue(o.occupied); assertFalse(o.free);
    }
    @Test public void rejectsUnrelatedText() {
        assertFalse(GemMineOcrAnalyzer.parse("City Hall Upgrade").isGemDeposit);
    }

    @Test public void rejectsNonGemResourceDepositEvenWhenLevelAndReservesArePresent() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Level 2 Food Deposit\\nReserves 500\\nGatherer: None");
        assertFalse(o.isGemDeposit);
    }
    @Test public void rejectsGemMentionWithoutDepositLabel() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse("Gem bonus\\nLevel 2\\nReserves 20");
        assertFalse(o.isGemDeposit);
    }

    @Test public void includesRawOcrWhenRecognitionFails() {
        String s = GemMineOcrAnalyzer.parse("unknown screen").toDisplayText("unknown screen");
        assertTrue(s.contains("unknown screen"));
    }

    @Test public void recognizesArabicGemMineAndFreeGatherer() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "منجم جواهر\nالمستوى: ٢\nالمخزون: ١٬٤٩٥\nالجامع: لا أحد");
        assertTrue(o.isGemDeposit);
        assertEquals(2, o.level);
        assertEquals(1495, o.reserves);
        assertTrue(o.gathererKnown);
        assertTrue(o.free);
    }

    @Test public void recognizesArabicOccupiedGatherer() {
        GemMineOcrAnalyzer.Observation o = GemMineOcrAnalyzer.parse(
                "منجم جواهر\nالمستوى 1\nالمتبقي: 500\nالجامع: لاعب");
        assertTrue(o.isGemDeposit);
        assertTrue(o.occupied);
        assertFalse(o.free);
    }

}
