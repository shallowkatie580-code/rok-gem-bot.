package com.gemscout.rok;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Plans a repeatable sweep of the visible world-map grid.
 * Does not identify mines in pixels or move the game camera; those require
 * a validated visual detector and a camera controller.
 */
public final class MapScanPlanner {
    private MapScanPlanner() {}

    public static final class Cell {
        public final int column;
        public final int row;
        public Cell(int column, int row) { this.column = column; this.row = row; }
        @Override public boolean equals(Object other) {
            if (!(other instanceof Cell)) return false;
            Cell cell = (Cell) other;
            return column == cell.column && row == cell.row;
        }
        @Override public int hashCode() { return 31 * column + row; }
        @Override public String toString() { return column + ":" + row; }
    }

    /** Center-out scan order, excluding cells already inspected. */
    public static List<Cell> plan(int columns, int rows, Set<Cell> completed) {
        if (columns <= 0 || rows <= 0) return Collections.emptyList();
        Set<Cell> done = completed == null ? new HashSet<>() : completed;
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < rows; y++) for (int x = 0; x < columns; x++) {
            Cell cell = new Cell(x, y);
            if (!done.contains(cell)) cells.add(cell);
        }
        final double cx = (columns - 1) / 2.0, cy = (rows - 1) / 2.0;
        cells.sort(Comparator.comparingDouble((Cell c) -> {
            double dx = c.column - cx, dy = c.row - cy;
            return dx * dx + dy * dy;
        }).thenComparingInt(c -> c.row).thenComparingInt(c -> c.column));
        return cells;
    }
}
