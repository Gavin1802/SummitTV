package io.github.gavin1802.summittv.preview;

import java.util.Arrays;

/** Version the workload independently of the application. Change the ID when timings change. */
final class Bench {
    static final String ID = "shelf-1";
    enum Stage {
        NAVIGATION(100, 200), RAPID(50, 65), SPOTLIGHT(20, 2600),
        WALLPAPERS(10, 2000), IDLE(1, 60000), WAKE(1, 1000);
        final int count, intervalMs;
        Stage(int count, int intervalMs) {
            this.count = count;
            this.intervalMs = intervalMs;
        }
    }
    static final class Samples {
        private long[] durations = new long[512];
        int size, missedReports, overBudget;
        long peakPhotos;
        volatile long peakHeap;
        volatile long peakPss;
        private int posts;
        private long maxPostNs;
        void samplePhotos(long bytes) { peakPhotos=Math.max(peakPhotos,bytes); }
        void samplePss(long bytes) { peakPss=Math.max(peakPss,bytes); }
        synchronized void surfacePost(long durationNs) {
            posts++;
            maxPostNs=Math.max(maxPostNs,durationNs);
        }
        synchronized int postCount() { return posts; }
        synchronized long maxPost() { return maxPostNs; }
        void record(long ns, int missed, double hz) {
            missedReports += missed;
            if (ns < 0) return;
            if (size == durations.length) durations = Arrays.copyOf(durations, size * 2);
            durations[size++] = ns;
            if (hz > 0 && ns > Math.round(1e9 / hz)) overBudget++;
        }
        synchronized void sampleHeap(long bytes) { peakHeap = Math.max(peakHeap, bytes); }
        long percentile(int p) {
            if (size == 0) return -1;
            long[] sorted = Arrays.copyOf(durations, size);
            Arrays.sort(sorted);
            return sorted[(p * size + 99) / 100 - 1];
        }
    }
    private Bench() {}
}
