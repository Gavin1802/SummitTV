package io.github.gavin1802.summittv.preview;

public final class ProbeResultTest {
    private ProbeResultTest() {}
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        String emulator=ProbeResult.describe(1920,1080,1920,1080,3840,2160);
        check(emulator.contains("lower-resolution") && emulator.contains("Buffer 3840 × 2160"));
        String scaled=ProbeResult.describe(3840,2160,1920,1080,3840,2160);
        check(scaled.contains("App 1920 × 1080") && scaled.contains("Inspect"));
        check(ProbeResult.describe(3840,2160,3840,2160,3840,2160).contains("Inspect"));
        check(ProbeResult.describe(3840,2160,1920,1080,1920,1080).contains("differs"));
        check(ProbeResult.describe(3840,2160,1920,1080,3840,1080).contains("differs"));
        System.out.println("Surface reporting passed for 1080p, 4K, scaled UI and fallback.");
    }
}
