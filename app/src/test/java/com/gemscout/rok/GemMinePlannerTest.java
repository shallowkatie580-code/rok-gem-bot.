package com.gemscout.rok;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class GemMinePlannerTest {
    @Test public void prefersFreeLevelTwoThenNearestLevelOne() {
        List<MineCandidate> ranked = GemMinePlanner.rank(Arrays.asList(
                new MineCandidate(1, false, .99f, 1f),
                new MineCandidate(2, false, .90f, 9f),
                new MineCandidate(2, true, .99f, .1f),
                new MineCandidate(1, false, .99f, 3f)), .8f);
        assertEquals(3, ranked.size());
        assertEquals(2, ranked.get(0).level);
        assertEquals(1, ranked.get(1).level);
        assertEquals(1f, ranked.get(1).distance, 0f);
        assertEquals(1, ranked.get(2).level);
        assertEquals(3f, ranked.get(2).distance, 0f);
    }

    @Test public void rejectsLowConfidenceAndUnsupportedLevels() {
        List<MineCandidate> ranked = GemMinePlanner.rank(Arrays.asList(
                new MineCandidate(3, false, .99f, 1f),
                new MineCandidate(2, false, .2f, 1f),
                new MineCandidate(1, false, .95f, 1f)), .8f);
        assertEquals(1, ranked.size());
        assertEquals(1, ranked.get(0).level);
    }

    @Test public void handlesNullInputAndInvalidDistance() {
        assertTrue(GemMinePlanner.rank(null, .8f).isEmpty());
        List<MineCandidate> ranked = GemMinePlanner.rank(Arrays.asList(
                new MineCandidate(2, false, .99f, -1f),
                new MineCandidate(2, false, .99f, 0f)), .8f);
        assertEquals(1, ranked.size());
        assertEquals(0f, ranked.get(0).distance, 0f);
    }
}
