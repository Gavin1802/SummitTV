package io.github.gavin1802.summittv.preview;

import static io.github.gavin1802.summittv.preview.RenderMode.*;

final class RenderModeTest {
    private RenderModeTest() {}
    private static void check(boolean ok) { if(!ok)throw new AssertionError(); }
    public static void main(String[] args) {
        check(parse(null)==PERFORMANCE && parse("invalid")==PERFORMANCE);
        for(RenderMode m:values())check(parse(m.name())==m);
        check(ULTRA.resolve(1920,1080,3840,2160)==BALANCED);
        check(ULTRA.resolve(3840,2160,1920,1080)==BALANCED);
        check(ULTRA.resolve(3840,2160,3840,2160)==ULTRA);
        check(PERFORMANCE.uiWidth(3840)==1920 && BALANCED.uiWidth(3840)==1920);
        check(ULTRA.uiWidth(3840)==3840 && PERFORMANCE.uiWidth(1280)==1280);
        check(Albums.UHD==Album.find("uhd") && Albums.UHD.size()==14);
        check(!PERFORMANCE.useUhd(16) && BALANCED.useUhd(16) && ULTRA.useUhd(16));
        check(!BALANCED.useUhd(20) && !ULTRA.useUhd(23));
        Bench.Samples samples=new Bench.Samples();
        samples.samplePhotos(66355200); samples.samplePhotos(33177600);
        samples.samplePss(402653184); samples.samplePss(65536);
        samples.surfacePost(7700000); samples.surfacePost(1200000);
        check(samples.peakPhotos==66355200 && samples.peakPss==402653184);
        check(samples.postCount()==2 && samples.maxPost()==7700000);
        System.out.println("Mode selection, photo variants, fallbacks and memory tracking passed.");
    }
}
