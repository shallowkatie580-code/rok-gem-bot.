package com.gemscout.rok;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class MarchFleetPlannerTest {
    @Test public void assignsOnlyFreshAvailableMarchesAndPrefersLevelTwo() {
        List<MarchFleetPlanner.MarchObservation> marches = Arrays.asList(
                new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.AVAILABLE, 99000),
                new MarchFleetPlanner.MarchObservation(2, MarchFleetPlanner.MarchState.GATHERING, 99000),
                new MarchFleetPlanner.MarchObservation(3, MarchFleetPlanner.MarchState.AVAILABLE, 50000),
                new MarchFleetPlanner.MarchObservation(4, MarchFleetPlanner.MarchState.AVAILABLE, 99000),
                new MarchFleetPlanner.MarchObservation(5, MarchFleetPlanner.MarchState.RETURNING, 99000));
        List<MineCandidate> mines = Arrays.asList(
                new MineCandidate(1, false, .99f, 1f),
                new MineCandidate(2, false, .90f, 8f),
                new MineCandidate(2, false, .95f, 3f));
        List<MarchFleetPlanner.Assignment> plan =
                MarchFleetPlanner.plan(marches, mines, 100000, 30000, .8f);
        assertEquals(2, plan.size());
        assertEquals(1, plan.get(0).marchId);
        assertEquals(2, plan.get(0).mineLevel);
        assertEquals(4, plan.get(1).marchId);
        assertEquals(2, plan.get(1).mineLevel);
    }

    @Test public void neverAssignsUnknownDuplicateOrInvalidMarchIds() {
        List<MarchFleetPlanner.MarchObservation> marches = Arrays.asList(
                new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.UNKNOWN, 1000),
                new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.AVAILABLE, 1000),
                new MarchFleetPlanner.MarchObservation(6, MarchFleetPlanner.MarchState.AVAILABLE, 1000));
        List<MarchFleetPlanner.Assignment> plan = MarchFleetPlanner.plan(
                marches, Arrays.asList(new MineCandidate(2, false, .99f, 1f)),
                1000, 30000, .8f);
        assertTrue(plan.isEmpty());
    }

    @Test public void neverAssignsSameMineTwiceOrOccupiedMine() {
        List<MarchFleetPlanner.MarchObservation> marches = Arrays.asList(
                new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.AVAILABLE, 1000),
                new MarchFleetPlanner.MarchObservation(2, MarchFleetPlanner.MarchState.AVAILABLE, 1000),
                new MarchFleetPlanner.MarchObservation(3, MarchFleetPlanner.MarchState.AVAILABLE, 1000));
        List<MineCandidate> mines = Arrays.asList(
                new MineCandidate(2, true, .99f, 0f),
                new MineCandidate(2, false, .99f, 2f));
        List<MarchFleetPlanner.Assignment> plan =
                MarchFleetPlanner.plan(marches, mines, 1000, 30000, .8f);
        assertEquals(1, plan.size());
        assertEquals(1, plan.get(0).mineIndex);
    }

    @Test public void staleAndFutureObservationsAreUnknown() {
        assertEquals(MarchFleetPlanner.MarchState.UNKNOWN,
                MarchFleetPlanner.effectiveState(
                        new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.AVAILABLE, 1),
                        40000, 30000));
        assertEquals(MarchFleetPlanner.MarchState.UNKNOWN,
                MarchFleetPlanner.effectiveState(
                        new MarchFleetPlanner.MarchObservation(1, MarchFleetPlanner.MarchState.AVAILABLE, 2000),
                        1000, 30000));
    }

    @Test public void capsFleetAtFive() {
        MarchFleetPlanner.MarchObservation[] observations = new MarchFleetPlanner.MarchObservation[7];
        for (int i = 0; i < 7; i++) observations[i] = new MarchFleetPlanner.MarchObservation(
                i + 1, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        List<MarchFleetPlanner.Assignment> plan = MarchFleetPlanner.plan(
                Arrays.asList(observations),
                Arrays.asList(new MineCandidate(2, false, .99f, 1),
                        new MineCandidate(2, false, .99f, 2),
                        new MineCandidate(2, false, .99f, 3),
                        new MineCandidate(2, false, .99f, 4),
                        new MineCandidate(2, false, .99f, 5),
                        new MineCandidate(2, false, .99f, 6)),
                1000, 30000, .8f);
        assertEquals(5, plan.size());
    }
}
