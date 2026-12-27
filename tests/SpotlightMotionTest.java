package io.github.gavin1802.summittv.preview;

public final class SpotlightMotionTest {
    private SpotlightMotionTest() {}
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        SpotlightMotion m = new SpotlightMotion();
        m.begin("Netflix", 0xffa40e20, false);
        check(m.title.equals("Netflix") && m.alpha == 1 && m.color == 0xeaa40e20);
        m.begin("Prime Video", 0xff1765bb, true);
        m.sample(.15f);
        check(m.title.equals("Netflix") && Math.abs(m.alpha-.5f)<.001f);
        m.sample(.30f);
        check(m.title.equals("Prime Video") && m.alpha == 0);
        m.sample(.5f);
        check(m.color == 0xea5e3a6e && m.alpha>0 && m.alpha<1);
        // Retarget before, during and after a title swap, including rapid repeat.
        for (int i=0; i<50; i++) {
            String last=m.title;
            int tint=m.color;
            float alpha=m.alpha;
            m.begin(Shelf.NAMES[i%6], i*279401, true);
            m.sample(0f);
            check(m.color==tint && Math.abs(alpha-m.alpha)<.001f);
            check(alpha==0 || last.equals(m.title));
            m.sample((i%3==0?16f:65f)/SpotlightMotion.DURATION_MS);
            check(m.alpha>=0 && m.alpha<=1);
        }
        m.sample(1f);
        check(m.title.equals("Prime Video") && m.alpha==1 && m.color==(0xea000000 | 49*279401));
        m.begin("Prime Video", 0xff1765bb, true);
        m.sample(.2f);
        check(m.alpha==1);
        m.begin("Disney+", 0xff005962, false);
        check(m.title.equals("Disney+") && m.alpha==1 && m.color==0xea005962);
        System.out.println("Spotlight entry, blend, interruptions and rapid repeat passed.");
    }
}
