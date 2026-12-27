package io.github.gavin1802.summittv.preview;

enum RenderMode {
    PERFORMANCE("Performance"), BALANCED("Balanced"), ULTRA("Ultra");
    final String title;
    RenderMode(String label) { title=label; }

    static RenderMode parse(String value) {
        for(RenderMode m:values()) if(m.name().equals(value)) return m;
        return PERFORMANCE;
    }
    RenderMode resolve(int screenW,int screenH,int appW,int appH) {
        if (this==ULTRA && (screenW<3840 || screenH<2160 || appW<3840 || appH<2160))
            return BALANCED;
        return this;
    }
    int uiWidth(int width) { return Math.min(width,this==ULTRA ? 3840 : 1920); }
    boolean useUhd(int id) { return this!=PERFORMANCE && Albums.UHD.indexOf(id)>=0; }
}
