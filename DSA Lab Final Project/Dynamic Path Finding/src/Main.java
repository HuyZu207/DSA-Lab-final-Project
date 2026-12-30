import evaluation.Benchmark;
import gui.MainFrame;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
        } else if ("--benchmark".equals(args[0]) && args.length <= 2) {
            Benchmark.run(Path.of(args.length == 2 ? args[1] : "results/benchmark.csv"));
        } else if ("--test".equals(args[0]) && args.length == 1) {
            evaluation.CorrectnessTests.run();
        } else {
            System.err.println("Usage: java -cp out Main [--benchmark [csv-path] | --test]");
            System.exit(2);
        }
    }
}

