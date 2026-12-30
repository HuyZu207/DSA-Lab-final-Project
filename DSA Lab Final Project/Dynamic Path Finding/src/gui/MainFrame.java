package gui;

import model.Algorithm;
import model.GridMap;
import model.SearchResult;
import simulation.SimulationEngine;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Locale;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;

public final class MainFrame extends JFrame {
    private enum EditMode {
        WALLS("Obstacles"), START("Set start"), GOAL("Set goal");

        private final String label;
        EditMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private final GridMap grid = new GridMap(30, 30);
    private final SimulationEngine simulation = new SimulationEngine(grid);
    private final JComboBox<EditMode> editMode = new JComboBox<>(EditMode.values());
    private final JButton movement = new JButton("Start moving");
    private final JLabel algorithmValue = new JLabel();
    private final JLabel timeValue = new JLabel();
    private final JLabel expandedValue = new JLabel();
    private final JLabel lengthValue = new JLabel();
    private final JLabel replanCountValue = new JLabel();
    private final JLabel replanTimeValue = new JLabel();
    private final JLabel status = new JLabel();
    private final GridPanel gridPanel = new GridPanel(grid, this::editCell);
    private final Timer timer = new Timer(125, event -> move());
    private boolean playing;

    public MainFrame() {
        super("Dynamic Pathfinding");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildControls(), BorderLayout.NORTH);
        add(gridPanel, BorderLayout.CENTER);
        add(buildSidebar(), BorderLayout.EAST);
        status.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(status, BorderLayout.SOUTH);
        refresh();
        pack();
        setMinimumSize(new Dimension(860, 620));
        setLocationRelativeTo(null);
    }

    private JPanel buildControls() {
        JPanel firstRow = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JComboBox<Algorithm> algorithms = new JComboBox<>(Algorithm.values());
        algorithms.setSelectedItem(simulation.algorithm());
        algorithms.addActionListener(event -> {
            pause();
            simulation.setAlgorithm((Algorithm) algorithms.getSelectedItem());
            refresh();
        });
        firstRow.add(new JLabel("Algorithm"));
        firstRow.add(algorithms);
        firstRow.add(new JLabel("Mouse mode"));
        firstRow.add(editMode);
        firstRow.add(button("Run search", () -> updateAfter(simulation::run)));
        movement.addActionListener(event -> toggleMovement());
        firstRow.add(movement);

        JPanel secondRow = new JPanel(new FlowLayout(FlowLayout.LEADING));
        secondRow.add(button("Reset simulation", () -> updateAfter(simulation::reset)));
        secondRow.add(button("Clear map", () -> updateAfter(simulation::clearMap)));
        Random random = new Random();
        secondRow.add(button("Random obstacles",
                () -> updateAfter(() -> simulation.randomize(random, 0.25))));
        secondRow.add(new JLabel("Steps/s"));
        JSlider speed = new JSlider(1, 25, 8);
        JLabel speedValue = new JLabel("8");
        speed.setPreferredSize(new Dimension(125, speed.getPreferredSize().height));
        speed.addChangeListener(event -> {
            speedValue.setText(Integer.toString(speed.getValue()));
            timer.setDelay(1000 / speed.getValue());
            timer.setInitialDelay(timer.getDelay());
        });
        secondRow.add(speed);
        secondRow.add(speedValue);

        JPanel controls = new JPanel(new GridLayout(2, 1));
        controls.add(firstRow);
        controls.add(secondRow);
        return controls;
    }

    private JPanel buildSidebar() {
        JPanel metrics = new JPanel(new GridLayout(0, 1, 0, 5));
        metrics.setBorder(BorderFactory.createTitledBorder("Search metrics"));
        metrics.add(algorithmValue);
        metrics.add(timeValue);
        metrics.add(expandedValue);
        metrics.add(lengthValue);
        metrics.add(replanCountValue);
        metrics.add(replanTimeValue);

        JPanel legend = new JPanel(new GridLayout(0, 1, 0, 4));
        legend.setBorder(BorderFactory.createTitledBorder("Grid legend"));
        addLegendItem(legend, GridPanel.START, "Start");
        addLegendItem(legend, GridPanel.GOAL, "Goal");
        addLegendItem(legend, GridPanel.OBSTACLE, "Obstacle");
        addLegendItem(legend, GridPanel.EXPANDED, "Expanded cell");
        addLegendItem(legend, GridPanel.PATH, "Remaining path");
        addLegendItem(legend, GridPanel.AGENT, "Agent");

        JPanel sections = new JPanel(new BorderLayout(0, 10));
        sections.add(metrics, BorderLayout.NORTH);
        sections.add(legend, BorderLayout.CENTER);
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(205, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        sidebar.add(sections, BorderLayout.NORTH);
        return sidebar;
    }

    private static void addLegendItem(JPanel legend, Color color, String label) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        JPanel swatch = new JPanel();
        swatch.setBackground(color);
        swatch.setPreferredSize(new Dimension(13, 13));
        item.add(swatch);
        item.add(new JLabel(label));
        legend.add(item);
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        return button;
    }

    private void editCell(int cell, boolean erase) {
        switch ((EditMode) editMode.getSelectedItem()) {
            case WALLS -> {
                if (simulation.setObstacle(cell, !erase)) refresh();
            }
            case START -> {
                if (!erase) updateAfter(() -> simulation.setStart(cell));
            }
            case GOAL -> {
                if (!erase) updateAfter(() -> simulation.setGoal(cell));
            }
        }
    }

    private void updateAfter(Runnable action) {
        pause();
        action.run();
        refresh();
    }

    private void toggleMovement() {
        if (playing) {
            pause();
        } else {
            if (simulation.result() == null) simulation.run();
            playing = simulation.agent() != simulation.goal();
        }
        refresh();
    }

    private void move() {
        if (playing && (!simulation.step() || simulation.agent() == simulation.goal())) pause();
        refresh();
    }

    private void pause() {
        playing = false;
        timer.stop();
    }

    private void refresh() {
        SearchResult result = simulation.result();
        gridPanel.showState(simulation.start(), simulation.goal(), result == null ? -1 : simulation.agent(),
                result, simulation.remainingPath());
        algorithmValue.setText("Algorithm: " + simulation.algorithm());
        timeValue.setText("Latest search: " + (result == null ? "—" : millis(result.elapsedNanos())));
        expandedValue.setText("Latest expansions: " + (result == null ? "—" : result.expanded().size()));
        lengthValue.setText("Latest path length: " + (result == null || !result.found() ? "—" : result.pathLength()));
        replanCountValue.setText("Replans: " + simulation.replans());
        replanTimeValue.setText("Total replan time: " + millis(simulation.replanNanos()));

        if (playing && simulation.canStep()) {
            if (!timer.isRunning()) timer.start();
        } else {
            timer.stop();
        }
        movement.setText(playing ? "Pause movement" : "Start moving");
        movement.setEnabled(result == null || simulation.agent() != simulation.goal());
        if (result == null) {
            status.setText("Left-drag to paint obstacles and right-drag to erase in Obstacles mode.");
        } else if (simulation.agent() == simulation.goal()) {
            status.setText("Agent reached the goal.");
        } else if (!result.found()) {
            status.setText(playing ? "No path. Movement will resume when a route opens."
                    : "No path. Edit obstacles to replan.");
        } else {
            status.setText(playing ? "Agent is moving." : "Path ready. Add or remove obstacles to replan.");
        }
    }

    private static String millis(long nanos) {
        return String.format(Locale.ROOT, "%.3f ms", nanos / 1_000_000.0);
    }
}

