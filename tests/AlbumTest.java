package io.github.gavin1802.summittv.preview;

final class AlbumTest {
    public static void main(String[] args) {
        for (Album a : Albums.ALL) {
            int scene=a.first();
            for (int i=0; i<a.size(); i++) {
                if (a.indexOf(scene)!=i || Albums.TITLES[scene].isEmpty())
                    throw new AssertionError(a.id);
                scene=a.next(scene);
            }
            if (scene!=a.first()) throw new AssertionError("Does not wrap");
        }
        if (Album.find("night").first()!=16 || Album.find("all").size()!=Albums.TITLES.length
                || Album.find("sky").indexOf(16)!=-1 || Album.find("invalid")!=null)
            throw new AssertionError("Collection membership");
        System.out.println("Verified " + Albums.ALL.length + " photo collections and wraparound.");
    }
}
