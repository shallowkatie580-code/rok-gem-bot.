package com.gemscout.rok;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ranks supplied observations; does not interact with the game UI. */
public final class GemMinePlanner {
    private GemMinePlanner() {}

    public static List<MineCandidate> rank(List<MineCandidate> candidates, float minimumConfidence) {
        List<MineCandidate> eligible = new ArrayList<>();
        if (candidates == null) return eligible;
        for (MineCandidate candidate : candidates) {
            if (candidate == null) continue;
            if ((candidate.level == 1 || candidate.level == 2)
                    && !candidate.occupied
                    && candidate.confidence >= minimumConfidence
                    && candidate.distance >= 0f) eligible.add(candidate);
        }
        eligible.sort(Comparator.comparingInt((MineCandidate m) -> m.level).reversed()
                .thenComparingDouble(m -> m.distance)
                .thenComparing(Comparator.comparingDouble((MineCandidate m) -> m.confidence).reversed()));
        return eligible;
    }
}
