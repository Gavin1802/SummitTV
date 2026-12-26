package io.github.gavin1802.summittv.preview;

public final class ShelfTest {
    private ShelfTest() {}
    public static void main(String[] args) {
        check("Gaming PC".equals(Shelf.NAMES[Shelf.next(0, -1)]));
        check(Shelf.next(5, 1) == 0);
        for (int i = 0; i < Shelf.NAMES.length; ++i) {
            check(Shelf.next(Shelf.next(i, -1), 1) == i);
            check(Shelf.next(Shelf.next(i, 1), -1) == i);
            check(Shelf.appSlot(Shelf.NAMES[i]) == (i < 4 ? i : -1));
        }
        check(Shelf.appSlot("Amazon Prime Video") == 1);
        check(Shelf.appSlot(" Disney Plus ") == 2);
        check(Shelf.appSlot("YouTube Kids") == -1);
        check(Shelf.appSlot("YouTube Music") == -1);
        check(Shelf.appSlot("Netflix Helper") == -1);
        System.out.println("Shelf tests passed");
    }
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
}
