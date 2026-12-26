package com.gemscout.rok;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class MarchDispatchPlannerTest {
    @Test public void assignsAvailableMarchesToLevelTwoFirst() {
        List<MarchDispatchPlanner.Order> orders = MarchDispatchPlanner.plan(
                Arrays.asList(new MarchDispatchPlanner.March(1, MarchDispatchPlanner.MarchState.AVAILABLE),
                        new MarchDispatchPlanner.March(2, MarchDispatchPlanner.MarchState.GATHERING)),
                Arrays.asList(new MarchDispatchPlanner.Mine("l1",1,false,.99f,1f),
                        new MarchDispatchPlanner.Mine("l2",2,false,.90f,8f)), .8f);
        assertEquals(1, orders.size());
        assertEquals(1, orders.get(0).marchId);
        assertEquals("l2", orders.get(0).mineId);
    }
    @Test public void rejectsOccupiedUncertainAndInvalidMines() {
        List<MarchDispatchPlanner.Order> orders = MarchDispatchPlanner.plan(
                Arrays.asList(new MarchDispatchPlanner.March(1, MarchDispatchPlanner.MarchState.AVAILABLE)),
                Arrays.asList(new MarchDispatchPlanner.Mine("busy",2,true,.99f,1f),
                        new MarchDispatchPlanner.Mine("uncertain",2,false,.3f,1f),
                        new MarchDispatchPlanner.Mine("bad-distance",1,false,.99f,-1f)), .8f);
        assertTrue(orders.isEmpty());
    }
    @Test public void doesNotAssignOneMineTwice() {
        List<MarchDispatchPlanner.Order> orders = MarchDispatchPlanner.plan(
                Arrays.asList(new MarchDispatchPlanner.March(1, MarchDispatchPlanner.MarchState.AVAILABLE),
                        new MarchDispatchPlanner.March(2, MarchDispatchPlanner.MarchState.AVAILABLE)),
                Arrays.asList(new MarchDispatchPlanner.Mine("only",2,false,.99f,1f)), .8f);
        assertEquals(1, orders.size());
    }
}
