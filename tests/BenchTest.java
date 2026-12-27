package io.github.gavin1802.summittv.preview;

public final class BenchTest {
    private BenchTest() {}
    private static void check(boolean valid) { if (!valid) throw new AssertionError(); }
    public static void main(String[] args) {
        Bench.Samples s = new Bench.Samples();
        check(s.percentile(95) == -1);
        s.record(-1, 3, 60);
        check(s.size == 0 && s.missedReports == 3);
        for (int i = 1000; i >= 1; i--) s.record(i * 20000L, 0, 60);
        check(s.percentile(95) == 19000000 && s.percentile(50) == 10000000);
        check(s.overBudget == 167);
        s.sampleHeap(100);
        s.sampleHeap(80);
        check(s.peakHeap == 100);
        s = new Bench.Samples();
        s.record(10000000, 1, 120);
        check(s.overBudget == 1 && s.percentile(95) == 10000000);
        int ms = 0;
        for (Bench.Stage stage : Bench.Stage.values()) ms += stage.count * stage.intervalMs;
        check(ms == 156250);
        System.out.println("Benchmark timing, heap and frame metrics passed.");
    }
}
