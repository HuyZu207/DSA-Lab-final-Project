package gui;

import model.GridMap;
import model.SearchResult;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

final class GridPanel extends JPanel {
    static final Color START = new Color(39, 152, 94);
    static final Color GOAL = new Color(213, 60, 76);
    static final Color OBSTACLE = new Color(44, 54, 65);
    static final Color EXPANDED = new Color(144, 195, 245);
    static final Color PATH = new Color(255, 213, 87);
    static final Color AGENT = new Color(242, 120, 43);
    private static final Color EMPTY = Color.WHITE;
    private static final Color GRID_LINE = new Color(219, 226, 233);

    interface CellEditor {
        void edit(int cell, boolean erase);
    }

    private final GridMap grid;
    private final boolean[] expanded;
    private final boolean[] path;
    private int start;
    private int goal;
    private int agent;

    GridPanel(GridMap grid, CellEditor editor) {
        this.grid = grid;
        expanded = new boolean[grid.size()];
        path = new boolean[grid.size()];
        setBackground(new Color(241, 245, 249));
        setPreferredSize(new Dimension(640, 640));
        MouseAdapter mouse = new MouseAdapter() {
            private int lastCell = -1;
            private boolean erase;
            private boolean editing;

            @Override public void mousePressed(MouseEvent event) {
                lastCell = -1;
                erase = SwingUtilities.isRightMouseButton(event);
                editing = erase || SwingUtilities.isLeftMouseButton(event);
                if (editing) edit(event);
            }

            @Override public void mouseDragged(MouseEvent event) {
                if (editing) edit(event);
            }

            @Override public void mouseReleased(MouseEvent event) {
                editing = false;
            }

            private void edit(MouseEvent event) {
                int scale = cellSize();
                int x = event.getX() - left(scale);
                int y = event.getY() - top(scale);
                if (x < 0 || y < 0 || x >= scale * grid.columns() || y >= scale * grid.rows()) {
                    return;
                }
                int cell = grid.cell(y / scale, x / scale);
                if (cell != lastCell) {
                    lastCell = cell;
                    editor.edit(cell, erase);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void showState(int start, int goal, int agent, SearchResult result, List<Integer> remaining) {
        this.start = start;
        this.goal = goal;
        this.agent = agent;
        java.util.Arrays.fill(expanded, false);
        java.util.Arrays.fill(path, false);
        if (result != null) {
            for (int cell : result.expanded()) expanded[cell] = true;
        }
        for (int cell : remaining) path[cell] = true;
        repaint();
    }

    private int cellSize() {
        return Math.max(1, Math.min((getWidth() - 16) / grid.columns(),
                (getHeight() - 16) / grid.rows()));
    }

    private int left(int scale) { return (getWidth() - grid.columns() * scale) / 2; }
    private int top(int scale) { return (getHeight() - grid.rows() * scale) / 2; }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int scale = cellSize();
        int left = left(scale);
        int top = top(scale);
        for (int cell = 0; cell < grid.size(); cell++) {
            int x = left + grid.column(cell) * scale;
            int y = top + grid.row(cell) * scale;
            Color color = EMPTY;
            if (expanded[cell]) color = EXPANDED;
            if (path[cell]) color = PATH;
            if (grid.isBlocked(cell)) color = OBSTACLE;
            if (cell == start) color = START;
            if (cell == goal) color = GOAL;
            graphics.setColor(color);
            graphics.fillRect(x, y, scale, scale);
            graphics.setColor(GRID_LINE);
            graphics.drawRect(x, y, scale, scale);
        }
        if (agent >= 0) {
            int inset = Math.max(1, scale / 5);
            graphics.setColor(AGENT);
            graphics.fillOval(left + grid.column(agent) * scale + inset,
                    top + grid.row(agent) * scale + inset, scale - 2 * inset, scale - 2 * inset);
        }
    }
}

