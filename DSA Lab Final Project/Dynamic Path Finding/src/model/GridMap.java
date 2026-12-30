package model;

import java.util.Arrays;

/** A cell ID is row * columns + column. Neighbors include blocked cells. */
public final class GridMap {
    private final int rows;
    private final int columns;
    private final boolean[] blocked;
    private final int[][] neighbors;

    public GridMap(int rows, int columns) {
        if (rows < 1 || columns < 1) {
            throw new IllegalArgumentException("Grid dimensions must be positive");
        }
        this.rows = rows;
        this.columns = columns;
        blocked = new boolean[Math.multiplyExact(rows, columns)];
        neighbors = new int[blocked.length][];
        for (int cell = 0; cell < size(); cell++) {
            int row = row(cell);
            int column = column(cell);
            int[] adjacent = new int[4];
            int count = 0;
            if (row > 0) adjacent[count++] = cell - columns;
            if (column + 1 < columns) adjacent[count++] = cell + 1;
            if (row + 1 < rows) adjacent[count++] = cell + columns;
            if (column > 0) adjacent[count++] = cell - 1;
            neighbors[cell] = Arrays.copyOf(adjacent, count);
        }
    }

    private GridMap(GridMap original) {
        rows = original.rows;
        columns = original.columns;
        blocked = original.blocked.clone();
        neighbors = original.neighbors;
    }

    public GridMap copy() { return new GridMap(this); }
    public int rows() { return rows; }
    public int columns() { return columns; }
    public int size() { return blocked.length; }
    public int row(int cell) { return cell / columns; }
    public int column(int cell) { return cell % columns; }
    public int cell(int row, int column) { return row * columns + column; }
    public boolean isBlocked(int cell) { return blocked[cell]; }
    public void setBlocked(int cell, boolean value) { blocked[cell] = value; }
    public void clear() { Arrays.fill(blocked, false); }

    /** Returns the adjacency array for reading only. */
    public int[] neighbors(int cell) { return neighbors[cell]; }

    public int manhattan(int first, int second) {
        return Math.abs(row(first) - row(second)) + Math.abs(column(first) - column(second));
    }
}

