package com.gemscout.rok;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class MapSweepPlannerTest {
    @Test public void producesSnakeOrderWithoutLeavingViewport() {
        List<MapSweepPlanner.Point> points = MapSweepPlanner.create(1000, 600, 3, 2, .1f);
        assertEquals(6, points.size());
        assertEquals(100, points.get(0).x);
        assertEquals(500, points.get(1).x);
        assertEquals(900, points.get(2).x);
        assertEquals(900, points.get(3).x);
        assertEquals(500, points.get(4).x);
        assertEquals(100, points.get(5).x);
        for (MapSweepPlanner.Point point : points) {
            assertTrue(point.x >= 100 && point.x <= 900);
            assertTrue(point.y >= 60 && point.y <= 540);
        }
    }

    @Test public void handlesSingleCellAndRejectsUnsafeParameters() {
        List<MapSweepPlanner.Point> one = MapSweepPlanner.create(800, 400, 1, 1, .1f);
        assertEquals(1, one.size());
        assertEquals(400, one.get(0).x);
        assertEquals(200, one.get(0).y);
        assertTrue(MapSweepPlanner.create(0, 400, 2, 2, .1f).isEmpty());
        assertTrue(MapSweepPlanner.create(800, 400, 21, 2, .1f).isEmpty());
        assertTrue(MapSweepPlanner.create(800, 400, 2, 2, .4f).isEmpty());
    }

    @Test public void rowAndColumnMetadataMatchesSnakeTraversal() {
        List<MapSweepPlanner.Point> points = MapSweepPlanner.create(900, 500, 4, 2, .1f);
        assertEquals(0, points.get(0).row);
        assertEquals(0, points.get(0).column);
        assertEquals(3, points.get(3).column);
        assertEquals(1, points.get(4).row);
        assertEquals(3, points.get(4).column);
        assertEquals(0, points.get(7).column);
    }

    @Test public void createsBoundedOverlappingCameraSwipes() {
        List<MapSweepPlanner.Swipe> swipes =
                MapSweepPlanner.createSwipes(1000, 600, 3, 2, .1f, .25f);
        assertEquals(5, swipes.size());
        for (MapSweepPlanner.Swipe swipe : swipes) {
            assertTrue(swipe.startX >= 100 && swipe.startX <= 900);
            assertTrue(swipe.endX >= 100 && swipe.endX <= 900);
            assertTrue(swipe.startY >= 60 && swipe.startY <= 540);
            assertTrue(swipe.endY >= 60 && swipe.endY <= 540);
            assertTrue(swipe.startX != swipe.endX || swipe.startY != swipe.endY);
        }
        assertTrue(swipes.get(0).startX > swipes.get(0).endX);
        assertTrue(swipes.get(2).startY > swipes.get(2).endY);
        assertEquals(600, swipes.get(0).startX - swipes.get(0).endX);
        assertEquals(360, swipes.get(2).startY - swipes.get(2).endY);
    }

    @Test public void validatesObservedCameraTranslationDirection() {
        MapSweepPlanner.Swipe left = new MapSweepPlanner.Swipe(800, 300, 200, 300);
        MapSweepPlanner.Swipe up = new MapSweepPlanner.Swipe(500, 500, 500, 100);
        assertTrue(MapSweepPlanner.matchesSwipeDirection(left, -4, 1));
        assertFalse(MapSweepPlanner.matchesSwipeDirection(left, 4, 0));
        assertTrue(MapSweepPlanner.matchesSwipeDirection(up, 1, -3));
        assertFalse(MapSweepPlanner.matchesSwipeDirection(up, 0, 3));
        assertFalse(MapSweepPlanner.matchesSwipeDirection(up, 0, 0));
    }

    @Test public void rejectsUnsafeSweepDimensionsAndOverlap() {
        assertTrue(MapSweepPlanner.createSwipes(1000, 600, 11, 2, .1f, .25f).isEmpty());
        assertTrue(MapSweepPlanner.createSwipes(1000, 600, 2, 2, .1f, .05f).isEmpty());
        assertTrue(MapSweepPlanner.createSwipes(1000, 600, 2, 2, .1f, .75f).isEmpty());
    }

}
