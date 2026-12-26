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
}
