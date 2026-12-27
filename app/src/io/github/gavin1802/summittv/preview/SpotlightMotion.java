package io.github.gavin1802.summittv.preview;

/** A single title fades through transparent so two names never overlap.
 * Retarget from the last drawn frame, even during a held D-pad press. */
final class SpotlightMotion {
    static final int DURATION_MS = 140;
    private String previous, target;
    private int from, to;
    private float initialAlpha, swap;
    String title;
    int color;
    float alpha;

    void begin(String label, int rgb, boolean visible) {
        to = 0xea000000 | (rgb & 0xffffff);
        target = label;
        if (!visible || title == null) {
            title = label;
            color = to;
            alpha = 1f;
        }
        previous = title;
        from = color;
        initialAlpha = alpha;
        // Spend at most 42 ms clearing the old title, less if already faint.
        swap = label.equals(previous) ? 0f : .30f * alpha;
    }

    void sample(float t) {
        float weight = t*t*(3f-2f*t);
        color = 0xea000000 | channel(16,weight) | channel(8,weight) | channel(0,weight);
        if (t < swap) {
            title = previous;
            alpha = initialAlpha * (1f - t/swap);
        } else {
            title = target;
            float remaining = (1f-t)/(1f-swap);
            float start = previous.equals(target) ? initialAlpha : 0f;
            alpha = 1f - (1f-start)*remaining*remaining;
        }
    }

    private int channel(int shift, float weight) {
        int a = (from >> shift) & 255;
        int b = (to >> shift) & 255;
        return Math.round(a + (b-a)*weight) << shift;
    }
}
