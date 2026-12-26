package com.gemscout.rok;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class MarchFleetControllerTest {
    @Test public void plansFiveMarchesWithLevelTwoFirst() {
        MarchFleetController controller = new MarchFleetController();
        for (int id = 1; id <= 5; id++)
            controller.observeMarch(id, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        List<MineCandidate> mines = Arrays.asList(
                new MineCandidate(1, false, .99f, 1),
                new MineCandidate(2, false, .95f, 8),
                new MineCandidate(2, false, .94f, 4),
                new MineCandidate(2, false, .93f, 2),
                new MineCandidate(1, false, .99f, 3));
        List<MarchFleetPlanner.Assignment> plan = controller.plan(mines, 1000, 30000, .8f);
        assertEquals(5, plan.size());
        assertEquals(2, plan.get(0).mineLevel);
        assertEquals(2, plan.get(1).mineLevel);
        assertEquals(2, plan.get(2).mineLevel);
        assertEquals(1, plan.get(3).mineLevel);
    }

    @Test public void confirmedDispatchReservesMineAndMarch() {
        MarchFleetController controller = new MarchFleetController();
        controller.observeMarch(1, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        controller.observeMarch(2, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        List<MineCandidate> mines = Arrays.asList(
                new MineCandidate(2, false, .99f, 1),
                new MineCandidate(2, false, .98f, 2));
        MarchFleetPlanner.Assignment first = controller.plan(mines, 1000, 30000, .8f).get(0);
        assertTrue(controller.confirmDispatch(first, 1000, 30000));
        assertEquals(MarchFleetPlanner.MarchState.OUTBOUND, controller.stateOf(1, 1000, 30000));
        assertEquals(first.mineIndex, controller.reservedMineForMarch(1));
        assertFalse(controller.confirmDispatch(first, 1001, 30000));
        List<MarchFleetPlanner.Assignment> next = controller.plan(mines, 1001, 30000, .8f);
        assertEquals(1, next.size());
        assertEquals(2, next.get(0).marchId);
        assertNotEquals(first.mineIndex, next.get(0).mineIndex);
    }

    @Test public void staleOrUnknownMarchCannotBeDispatched() {
        MarchFleetController controller = new MarchFleetController();
        controller.observeMarch(1, MarchFleetPlanner.MarchState.AVAILABLE, 1);
        MarchFleetPlanner.Assignment assignment = new MarchFleetPlanner.Assignment(1, 2, 0);
        assertFalse(controller.confirmDispatch(assignment, 40000, 30000));
        assertEquals(MarchFleetPlanner.MarchState.UNKNOWN, controller.stateOf(1, 40000, 30000));
    }

    @Test public void returningMarchIsNotAvailableUntilObservedAvailable() {
        MarchFleetController controller = new MarchFleetController();
        controller.observeMarch(1, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        MarchFleetPlanner.Assignment assignment = new MarchFleetPlanner.Assignment(1, 2, 0);
        assertTrue(controller.confirmDispatch(assignment, 1000, 30000));
        controller.updateState(1, MarchFleetPlanner.MarchState.RETURNING, 2000);
        assertTrue(controller.plan(Arrays.asList(new MineCandidate(2, false, .99f, 1),
                new MineCandidate(2, false, .99f, 2)), 2000, 30000, .8f).isEmpty());
        controller.updateState(1, MarchFleetPlanner.MarchState.AVAILABLE, 3000);
        assertEquals(1, controller.plan(Arrays.asList(new MineCandidate(2, false, .99f, 1),
                new MineCandidate(2, false, .99f, 2)), 3000, 30000, .8f).size());
    }

    @Test public void clearDropsAllReservationsAndObservations() {
        MarchFleetController controller = new MarchFleetController();
        controller.observeMarch(1, MarchFleetPlanner.MarchState.AVAILABLE, 1000);
        assertTrue(controller.confirmDispatch(
                new MarchFleetPlanner.Assignment(1, 2, 0), 1000, 30000));
        controller.clear();
        assertEquals(-1, controller.reservedMineForMarch(1));
        assertEquals(MarchFleetPlanner.MarchState.UNKNOWN, controller.stateOf(1, 1000, 30000));
    }
}
