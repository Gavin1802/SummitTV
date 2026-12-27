package io.github.gavin1802.summittv.preview;

/** Report measured dimensions. A successful allocation never proves panel resolution. */
final class ProbeResult {
    static final int WIDTH=3840, HEIGHT=2160;
    private ProbeResult() {}

    static String describe(int dw, int dh, int vw, int vh, int bw, int bh) {
        String result;
        if (bw!=WIDTH || bh!=HEIGHT)
            result="Buffer differs from the 3840 × 2160 request";
        else if (dw<WIDTH || dh<HEIGHT)
            result="4K buffer on a lower-resolution display mode";
        else
            result="4K buffer allocated. Inspect the stripes on the physical display.";
        return "Display "+dw+" × "+dh+"     ·     App "+vw+" × "+vh+
               "     ·     Buffer "+bw+" × "+bh+"\n"+result;
    }
}
