package com.gemscout.rok;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Conservative five-march scheduler. It only schedules from explicit, fresh
 * observations; UNKNOWN or stale marches are never treated as available.
 * This class does not inspect or control the game UI by itself.
 */
public final class MarchFleetPlanner {
    public static final int MAX_MARCHES = 5;
    public static final long DEFAULT_OBSERVATION_TTL_MS = 30_000L;

    public enum MarchState { AVAILABLE, OUTBOUND, GATHERING, RETURNING, UNKNOWN }

    public static final class MarchObservation {
        public final int marchId;
        public final MarchState state;
        public final long observedAtMs;

        public MarchObservation(int marchId, MarchState state, long observedAtMs) {
            this.marchId = marchId;
            this.state = state == null ? MarchState.UNKNOWN : state;
            this.observedAtMs = observedAtMs;
        }
    }

    public static final class Assignment {
        public final int marchId;
        public final int mineLevel;
        public final int mineIndex;

        Assignment(int marchId, int mineLevel, int mineIndex) {
            this.marchId = marchId;
            this.mineLevel = mineLevel;
            this.mineIndex = mineIndex;
        }
    }

    private MarchFleetPlanner() {}

    /** Returns up to five assignments; level 2 always precedes level 1. */
    public static List<Assignment> plan(List<MarchObservation> marches,
                                        List<MineCandidate> mines,
                                        long nowMs,
                                        long observationTtlMs,
                                        float minimumMineConfidence) {
        if (marches == null || mines == null || observationTtlMs < 0) {
            return Collections.emptyList();
        }

        List<Integer> available = new ArrayList<>();
        Set<Integer> seenMarchIds = new HashSet<>();
        for (MarchObservation march : marches) {
            if (march == null || march.marchId < 1 || march.marchId > MAX_MARCHES
                    || !seenMarchIds.add(march.marchId)) continue;
            boolean fresh = march.observedAtMs <= nowMs
                    && nowMs - march.observedAtMs <= observationTtlMs;
            if (fresh && march.state == MarchState.AVAILABLE) available.add(march.marchId);
        }
        Collections.sort(available);

        List<Integer> mineIndexes = new ArrayList<>();
        for (int i = 0; i < mines.size(); i++) {
            MineCandidate mine = mines.get(i);
            if (mine != null && !mine.occupied
                    && (mine.level == 1 || mine.level == 2)
                    && mine.confidence >= minimumMineConfidence
                    && mine.distance >= 0f) mineIndexes.add(i);
        }
        mineIndexes.sort(Comparator
                .comparingInt((Integer i) -> mines.get(i).level).reversed()
                .thenComparingDouble(i -> mines.get(i).distance)
                .thenComparing(Comparator.comparingDouble(
                        (Integer i) -> mines.get(i).confidence).reversed()));

        List<Assignment> result = new ArrayList<>();
        int count = Math.min(available.size(), mineIndexes.size());
        for (int i = 0; i < count; i++) {
            int mineIndex = mineIndexes.get(i);
            result.add(new Assignment(available.get(i), mines.get(mineIndex).level, mineIndex));
        }
        return result;
    }

    /** Stale or future-dated observations are deliberately downgraded to UNKNOWN. */
    public static MarchState effectiveState(MarchObservation observation,
                                            long nowMs, long observationTtlMs) {
        if (observation == null || observation.state == null
                || observation.observedAtMs > nowMs
                || nowMs - observation.observedAtMs > observationTtlMs) {
            return MarchState.UNKNOWN;
        }
        return observation.state;
    }
}
