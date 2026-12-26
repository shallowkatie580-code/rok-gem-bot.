package com.gemscout.rok;

import org.junit.Test;
import java.util.HashSet;
import java.util.List;
import static org.junit.Assert.*;

public class MapScanPlannerTest {
    @Test public void plansEveryCellOnce() {
        List<MapScanPlanner.Cell> cells = MapScanPlanner.plan(3, 2, null);
        assertEquals(6, cells.size());
        assertEquals(cells.size(), new HashSet<>(cells).size());
    }
    @Test public void resumesBySkippingCompletedCells() {
        HashSet<MapScanPlanner.Cell> done = new HashSet<>();
        done.add(new MapScanPlanner.Cell(1, 1));
        List<MapScanPlanner.Cell> cells = MapScanPlanner.plan(3, 2, done);
        assertEquals(5, cells.size());
        assertFalse(cells.contains(new MapScanPlanner.Cell(1, 1)));
    }
    @Test public void invalidGridReturnsNoCells() {
        assertTrue(MapScanPlanner.plan(0, 4, null).isEmpty());
    }
}
