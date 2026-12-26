package io.github.gavin1802.summittv.preview;

/** Stable scene IDs allow old settings files to keep their opening photograph. */
final class Album {
    final String id, title;
    private final int[] order;

    Album(String id, String title, int... order) {
        this.id=id;
        this.title=title;
        this.order=order;
    }

    static Album find(String id) {
        for (Album album : Albums.ALL) if (album.id.equals(id)) return album;
        return null;
    }

    int first() { return order[0]; }
    int size() { return order.length; }

    int indexOf(int scene) {
        for (int i=0; i<order.length; i++) if (order[i]==scene) return i;
        return -1;
    }

    int next(int scene) {
        return order[(indexOf(scene)+1)%order.length];
    }
}
