package com.gemscout.rok;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Produces a deterministic serpentine grid of viewport sample centers.
 * The caller must verify that the world map is open and perform any camera
 * movement; this class deliberately does not issue screen gestures.
 */
public final class MapSweepPlanner {
    public static final class Point {
        public final int x;
        public final int y;
        public final int row;
        public final int column;

        Point(int x, int y, int row, int column) {
            this.x = x;
            this.y = y;
            this.row = row;
            this.column = column;
        }
    }

    private MapSweepPlanner() {}

    /**
     * Creates a snake-order grid within the usable map rectangle.
     * marginRatio is the fraction reserved at each edge (0.05 to 0.30).
     */
    public static List<Point> create(int width, int height, int columns, int rows,
                                     float marginRatio) {
        if (width <= 0 || height <= 0 || columns <= 0 || rows <= 0
                || columns > 20 || rows > 20
                || Float.isNaN(marginRatio) || Float.isInfinite(marginRatio)
                || marginRatio < 0.05f || marginRatio > 0.30f) {
            return Collections.emptyList();
        }

        int left = Math.round(width * marginRatio);
        int right = width - left;
        int top = Math.round(height * marginRatio);
        int bottom = height - top;
        List<Point> points = new ArrayList<>(columns * rows);

        for (int row = 0; row < rows; row++) {
            float fy = rows == 1 ? 0.5f : row / (float) (rows - 1);
            int y = Math.round(top + fy * (bottom - top));
            for (int step = 0; step < columns; step++) {
                int column = (row % 2 == 0) ? step : columns - 1 - step;
                float fx = columns == 1 ? 0.5f : column / (float) (columns - 1);
                int x = Math.round(left + fx * (right - left));
                points.add(new Point(x, y, row, column));
            }
        }
        return Collections.unmodifiableList(points);
    }

    /**
     * A bounded drag that moves the camera to the next overlapping viewport.
     * Coordinates are screen pixels; caller must verify the game map is open.
     */
    public static final class Swipe {
        public final int startX, startY, endX, endY;
        Swipe(int sx, int sy, int ex, int ey) {
            startX=sx; startY=sy; endX=ex; endY=ey;
        }
    }

    /**
     * Creates a conservative serpentine camera-sweep path. This only plans
     * gestures; it does not prove the game accepted a drag or that the map moved.
     * Overlap reduces the chance of leaving gaps between adjacent viewports.
     */
    public static List<Swipe> createSwipes(int width, int height, int columns, int rows,
                                           float marginRatio, float overlapRatio) {
        if (width <= 0 || height <= 0 || columns <= 0 || rows <= 0
                || columns > 10 || rows > 10
                || Float.isNaN(overlapRatio) || Float.isInfinite(overlapRatio)
                || overlapRatio < 0.10f || overlapRatio > 0.70f) {
            return Collections.emptyList();
        }
        List<Point> points = create(width, height, columns, rows, marginRatio);
        if (points.isEmpty()) return Collections.emptyList();
        // Keep half of the requested overlap at each edge; the resulting drag
        // spans the non-overlapping viewport fraction.
        int dx = Math.max(1, Math.round(width * (1f - 2f * marginRatio) * overlapRatio / 2f));
        int dy = Math.max(1, Math.round(height * (1f - 2f * marginRatio) * overlapRatio / 2f));
        int centerX = width / 2;
        int centerY = height / 2;
        int left = Math.round(width * marginRatio);
        int right = width - left;
        int top = Math.round(height * marginRatio);
        int bottom = height - top;
        List<Swipe> swipes = new ArrayList<>();
        for (int i = 1; i < points.size(); i++) {
            Point previous = points.get(i - 1);
            Point next = points.get(i);
            int sx=centerX, sy=centerY, ex=centerX, ey=centerY;
            if (next.row == previous.row) {
                int direction = next.column > previous.column ? 1 : -1;
                sx = direction > 0 ? right - dx : left + dx;
                ex = direction > 0 ? left + dx : right - dx;
            } else {
                int direction = next.row > previous.row ? 1 : -1;
                sy = direction > 0 ? bottom - dy : top + dy;
                ey = direction > 0 ? top + dy : bottom - dy;
            }
            swipes.add(new Swipe(sx, sy, ex, ey));
        }
        return Collections.unmodifiableList(swipes);
    }

    /** Returns true only when observed image translation follows the drag direction. */
    public static boolean matchesSwipeDirection(Swipe swipe, int dx, int dy) {
        if (swipe == null || (dx == 0 && dy == 0)) return false;
        int expectedX = Integer.compare(swipe.endX, swipe.startX);
        int expectedY = Integer.compare(swipe.endY, swipe.startY);
        return expectedX != 0 ? dx * expectedX > 0 : dy * expectedY > 0;
    }

}
