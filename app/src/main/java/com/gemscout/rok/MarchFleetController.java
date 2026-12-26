package com.gemscout.rok;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stateful five-march coordinator.
 *
 * It separates a proposed assignment from a confirmed dispatch: callers must
 * invoke confirmDispatch only after the game UI has positively acknowledged
 * the dispatch. Unknown/stale observations never become available by default.
 */
public final class MarchFleetController {
    private final Map<Integer, MarchFleetPlanner.MarchObservation> marches = new HashMap<>();
    private final Map<Integer, Integer> reservedMineByMarch = new HashMap<>();

    public synchronized void observeMarch(int marchId, MarchFleetPlanner.MarchState state,
                                          long observedAtMs) {
        if (marchId < 1 || marchId > MarchFleetPlanner.MAX_MARCHES) return;
        marches.put(marchId, new MarchFleetPlanner.MarchObservation(marchId, state, observedAtMs));
        if (state == MarchFleetPlanner.MarchState.AVAILABLE) {
            reservedMineByMarch.remove(marchId);
        }
    }

    /** Creates a fresh plan while excluding mines already reserved by active marches. */
    public synchronized List<MarchFleetPlanner.Assignment> plan(
            List<MineCandidate> mines, long nowMs, long ttlMs, float minimumConfidence) {
        List<MarchFleetPlanner.MarchObservation> snapshot = new ArrayList<>();
        for (int id = 1; id <= MarchFleetPlanner.MAX_MARCHES; id++) {
            MarchFleetPlanner.MarchObservation observation = marches.get(id);
            if (observation != null) snapshot.add(observation);
        }

        Set<Integer> reservedIndexes = new HashSet<>(reservedMineByMarch.values());
        List<MineCandidate> safeMines = new ArrayList<>();
        if (mines != null) {
            for (int i = 0; i < mines.size(); i++) {
                MineCandidate mine = mines.get(i);
                if (mine == null) safeMines.add(null);
                else if (reservedIndexes.contains(i))
                    safeMines.add(new MineCandidate(mine.level, true, mine.confidence, mine.distance));
                else safeMines.add(mine);
            }
        }
        return MarchFleetPlanner.plan(snapshot, safeMines, nowMs, ttlMs, minimumConfidence);
    }

    /**
     * Records a dispatch only after the caller has verified the game's success
     * state. Returns false for stale, duplicate, busy, or invalid assignments.
     */
    public synchronized boolean confirmDispatch(MarchFleetPlanner.Assignment assignment,
                                                long nowMs, long ttlMs) {
        if (assignment == null || assignment.marchId < 1
                || assignment.marchId > MarchFleetPlanner.MAX_MARCHES
                || assignment.mineIndex < 0) return false;
        MarchFleetPlanner.MarchObservation current = marches.get(assignment.marchId);
        if (MarchFleetPlanner.effectiveState(current, nowMs, ttlMs)
                != MarchFleetPlanner.MarchState.AVAILABLE) return false;
        if (reservedMineByMarch.containsValue(assignment.mineIndex)) return false;
        marches.put(assignment.marchId, new MarchFleetPlanner.MarchObservation(
                assignment.marchId, MarchFleetPlanner.MarchState.OUTBOUND, nowMs));
        reservedMineByMarch.put(assignment.marchId, assignment.mineIndex);
        return true;
    }

    /** Updates a march after a fresh game-screen observation. */
    public synchronized void updateState(int marchId, MarchFleetPlanner.MarchState state,
                                          long observedAtMs) {
        observeMarch(marchId, state, observedAtMs);
    }

    public synchronized MarchFleetPlanner.MarchState stateOf(
            int marchId, long nowMs, long ttlMs) {
        return MarchFleetPlanner.effectiveState(marches.get(marchId), nowMs, ttlMs);
    }

    public synchronized int reservedMineForMarch(int marchId) {
        Integer index = reservedMineByMarch.get(marchId);
        return index == null ? -1 : index;
    }

    public synchronized void clear() {
        marches.clear();
        reservedMineByMarch.clear();
    }
}
