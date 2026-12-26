package io.github.gavin1802.summittv.preview;

import java.util.Locale;

/** Stable slots keep the D-pad path predictable as devices and apps come and go. */
final class Shelf {
    static final String[] NAMES = {"Netflix", "Prime Video", "Disney+", "YouTube",
                                   "Nintendo Switch", "Gaming PC"};
    static final int INPUT_START = 4;
    private static final String[][] LABELS = {
        {"netflix"}, {"primevideo", "amazonprimevideo"}, {"disney+", "disneyplus"}, {"youtube"}
    };

    private Shelf() {}
    static int appSlot(String label) {
        String key = label.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        for (int i = 0; i < LABELS.length; i++)
            for (String alias : LABELS[i]) if (alias.equals(key)) return i;
        return -1;
    }
    static int next(int from, int delta) {
        return Math.floorMod(from + delta, NAMES.length);
    }
}
