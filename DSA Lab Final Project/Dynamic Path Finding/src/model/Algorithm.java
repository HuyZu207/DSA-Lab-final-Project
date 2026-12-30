package model;

public enum Algorithm {
    BFS("BFS"), DIJKSTRA("Dijkstra"), A_STAR("A*"),
    REPEATED_A_STAR("Repeated A*"), D_STAR_LITE("D* Lite");

    private final String label;
    Algorithm(String label) { this.label = label; }
    @Override public String toString() { return label; }
}

