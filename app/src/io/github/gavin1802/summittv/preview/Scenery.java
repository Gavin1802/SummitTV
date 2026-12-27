package io.github.gavin1802.summittv.preview;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.view.animation.LinearInterpolator;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.InputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Foreground-only artwork. Never retain the entire collection as decoded bitmaps. */
final class Scenery extends FrameLayout implements PhotoSurface.Client {
    final RenderMode requested;
    RenderMode mode;
    String fallback="";
    private PhotoSurface surface;
    private final FrameLayout overlay;
    private final int layoutWidth;
    private final Home owner;
    private final Bitmap[] images=new Bitmap[2];
    private final ValueAnimator dissolve=ValueAnimator.ofFloat(0f,1f);
    private float mix=1f, zoom=1f;
    private int uhdLoads;
    private Bench.Samples measuring;
    private boolean closed;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService decoder=Executors.newSingleThreadExecutor();
    private final FrameLayout photos;
    private final ImageView[] layers=new ImageView[2];
    private final View shade, chrome;
    private final TextView hero;
    private final SpotlightMotion motion=new SpotlightMotion();
    private final ValueAnimator blend=ValueAnimator.ofFloat(0f,1f);
    private final int[] stops={0xe5091426,0xea000000,0xf2060e1c};
    private final GradientDrawable tint=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,stops);
    private final ValueAnimator drift=ValueAnimator.ofFloat(1f,1.085f);
    private final Runnable idleTask=()->setIdle(true);
    private final Runnable rotateTask=()->advance();
    private final Runnable fadeTask=()->fade();
    private final Runnable releaseTask=()->releaseOld();
    private Profile profile;
    private int active=-1, scene, loaded;
    private volatile int revision;
    boolean idle;
    private boolean running;
    Scenery(Home context,View controls,Profile initial,float unit,Typeface displayFace,
            RenderMode selected,RenderMode actual,int width) {
        super(context);
        owner=context;
        requested=selected;
        mode=actual;
        layoutWidth=width;
        if(requested!=mode) fallback="Ultra needs a native 4K display and app window";
        profile=initial;
        scene=initial.scene;
        setBackgroundColor(0xff0c182d);
        photos=new FrameLayout(context);
        if(mode==RenderMode.BALANCED) {
            surface=new PhotoSurface(context,this);
            addView(surface,-1,-1);
            photos.setVisibility(INVISIBLE);
        }
        addView(photos,-1,-1);
        for (int i=0;i<2;i++) {
            layers[i]=new ImageView(context);
            layers[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
            photos.addView(layers[i],-1,-1);
        }
        shade=new View(context);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x82030a19,0x00040a18,0x0d030b16,0x9e071024,0xe0040a14}));
        overlay=new FrameLayout(context);
        overlay.setPivotX(0); overlay.setPivotY(0);
        addView(overlay,-1,-1);
        overlay.addView(shade,-1,-1);
        hero=new TextView(context);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(0,0,0,Math.round(170*unit));
        hero.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,unit*60);
        hero.setTypeface(displayFace);
        hero.setLetterSpacing(-.025f);
        hero.setBackground(tint);
        blend.setDuration(SpotlightMotion.DURATION_MS);
        blend.setInterpolator(new LinearInterpolator());
        blend.addUpdateListener(frame->{
            motion.sample(frame.getAnimatedFraction());
            drawSpotlight();
        });
        hero.setAlpha(0);
        hero.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        overlay.addView(hero,-1,-1);
        chrome=controls;
        overlay.addView(controls,-1,-1);
        dissolve.setDuration(1150);
        dissolve.addUpdateListener(frame->{
            mix=(Float)frame.getAnimatedValue();
            if(surface!=null) drawSurface();
            else if(active>=0) layers[active].setAlpha(mix);
        });
        drift.addUpdateListener(frame->{
            zoom=(Float)frame.getAnimatedValue();
            if(surface!=null) drawSurface();
            else { photos.setScaleX(zoom); photos.setScaleY(zoom); }
        });
        drift.setDuration(52000);
        drift.setRepeatMode(ValueAnimator.REVERSE);
        drift.setRepeatCount(ValueAnimator.INFINITE);
    }
    @Override protected void onMeasure(int w, int h) {
        super.onMeasure(w,h);
        int width=getMeasuredWidth(), height=getMeasuredHeight();
        if(width<=0 || height<=0)return;
        int raster=Math.min(layoutWidth,width);
        float scale=width/(float)raster;
        // Render the capped controls into a real layer before scaling them for a UHD window.
        int layer=scale>1f?LAYER_TYPE_HARDWARE:LAYER_TYPE_NONE;
        if(overlay.getLayerType()!=layer)overlay.setLayerType(layer,null);
        overlay.setScaleX(scale); overlay.setScaleY(scale);
        if(scale>1f) overlay.measure(MeasureSpec.makeMeasureSpec(raster,MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(Math.round(height/scale),MeasureSpec.EXACTLY));
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
        super.onSizeChanged(w,h,oldW,oldH);
        if(mode==RenderMode.ULTRA && w>0 && h>0 && (w<3840 || h<2160))
            post(()->{ if(!closed && mode==RenderMode.ULTRA)surfaceFailed("App window below 4K"); });
    }
    int sceneId() { return scene; }
    int loads() { return loaded; }
    int uhdLoads() { return uhdLoads; }
    String uiSize() { return overlay.getWidth()+" × "+overlay.getHeight(); }
    String buffer() { return surface==null?"App window":surface.confirmed()?"3840 × 2160":"Unconfirmed"; }
    String photoSize() {
        if(active<0)return "Loading";
        return images[active].getWidth()+" × "+images[active].getHeight();
    }
    long bitmapBytes() {
        long sum=0;
        for(Bitmap image:images) if(image!=null)sum+=image.getAllocationByteCount();
        return sum;
    }
    void measureStage(Bench.Samples s) {
        measuring=s;
        if(surface!=null)surface.measure(s);
        if(s!=null)s.samplePhotos(bitmapBytes());
    }
    private void drawSurface() {
        if(surface!=null)surface.submit(active<0?null:images[1-active],
            active<0?null:images[active],mix,zoom);
    }
    @Override public void surfaceReady(){ drawSurface(); }
    @Override public void surfaceFailed(String reason) {
        if(closed || mode==RenderMode.PERFORMANCE)return;
        fallback=reason;
        mode=RenderMode.PERFORMANCE;
        if(surface!=null) {
            PhotoSurface old=surface;
            surface=null;
            old.close();
            removeView(old);
        }
        // Rebuild at the baseline layout width. A failed mode stays off until retried.
        stop();
        release();
        owner.recoverRenderer(reason);
    }
    void reset(Profile prefs, int opening) {
        boolean restart=running;
        stop();
        release();
        loaded=uhdLoads=0;
        profile=prefs;
        scene=opening;
        if(restart) start();
    }
    void configure(Profile prefs) {
        profile=prefs;scene=prefs.scene;
        if (running) { touch(); load(); schedule(); }
        else { active=-1; clearPhotos(); }
    }
    void start(){
        if(running)return;
        running=true;
        if(active<0)load();
        else drawSurface();
        touch();schedule();
    }
    void touch(){
        handler.removeCallbacks(idleTask);
        if (running&&!idle&&profile.delay>0)handler.postDelayed(idleTask,profile.delay*1000L);
    }
    void setIdle(boolean value) {
        if(!running||idle==value)return;
        idle=value;fade();
        chrome.animate().alpha(value?0:1).setDuration(360).start();
        shade.animate().alpha(value?0:1).setDuration(360).start();
        if (value&&profile.drift) drift.start(); else resetMotion();
        touch();schedule();
    }
    private void resetMotion() {
        drift.cancel(); zoom=1f;
        photos.setScaleX(1); photos.setScaleY(1);
        if(surface!=null && running)drawSurface();
    }
    void spotlight(String label,int color) {
        if(!running||idle||profile.duration==0)return;
        handler.removeCallbacks(fadeTask);
        blend.cancel();
        boolean visible=hero.getAlpha()>0f;
        motion.begin(label,color,visible);
        if (visible) blend.start();
        else drawSpotlight();
        hero.animate().cancel();
        if (hero.getAlpha()<1f) hero.animate().alpha(1).setDuration(110).start();
        handler.postDelayed(fadeTask,profile.duration);
    }
    private void drawSpotlight(){
        if (stops[1]!=motion.color) {
            stops[1]=motion.color;
            tint.setColors(stops);
        }
        if (!motion.title.contentEquals(hero.getText())) hero.setText(motion.title);
        hero.setTextColor((Math.round(motion.alpha*255)<<24)|0x00ffffff);
    }
    void fade(){
        handler.removeCallbacks(fadeTask);
        hero.animate().alpha(0).setDuration(350).start();
    }
    void advance(){
        scene=profile.album.next(scene);
        if(running){load();schedule();}else release();
    }
    private void schedule(){
        handler.removeCallbacks(rotateTask);
        if(running&&profile.interval>0)
            handler.postDelayed(rotateTask,1000L*(idle?Math.min(30,profile.interval):profile.interval));
    }
    private void load(){
        final int serial=++revision;
        boolean uhd=mode.useUhd(scene);
        String path=(uhd?"uhd/":"scenes/")+scene+".webp";
        int width=getResources().getDisplayMetrics().widthPixels;
        decoder.execute(()->{
            if(serial!=revision)return;
            try(InputStream in=getResources().getAssets().open(path)){
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inSampleSize=!uhd && width<=960?2:1;
                Bitmap bitmap=BitmapFactory.decodeStream(in,null,options);
                if(bitmap==null)throw new IOException("Photo unavailable");
                handler.post(()->{
                    if(!running||serial!=revision){bitmap.recycle();return;}
                    if(uhd && (bitmap.getWidth()!=3840 || bitmap.getHeight()!=2160)) {
                        bitmap.recycle(); surfaceFailed("Unexpected photo size"); return;
                    }
                    showPhoto(bitmap,uhd);
                });
            } catch(IOException | OutOfMemoryError | RuntimeException e) {
                handler.post(()->{
                    if(running && serial==revision && mode!=RenderMode.PERFORMANCE)
                        surfaceFailed("Photo decode failed");
                });
            }
        });
    }
    private void showPhoto(Bitmap bitmap,boolean uhd) {
        boolean first=active<0;
        dissolve.cancel();
        handler.removeCallbacks(releaseTask);
        if(!first && surface==null)layers[active].setAlpha(1f);
        active=active==0?1:0;
        images[active]=bitmap;
        loaded++;
        if(uhd)uhdLoads++;
        if(measuring!=null)measuring.samplePhotos(bitmapBytes());
        mix=first?1f:0f;
        if(surface==null){
            ImageView front=layers[active];
            front.setImageBitmap(bitmap);
            front.setAlpha(mix);
            front.bringToFront();
        } else drawSurface();
        if(!first) {
            dissolve.start();
            handler.postDelayed(releaseTask,1300);
        }
    }
    private void releaseOld(){
        if(active<0)return;
        dissolve.cancel(); mix=1f;
        layers[active].setAlpha(1f);
        layers[1-active].setImageDrawable(null);
        images[1-active]=null;
        if(surface!=null && running)drawSurface();
    }
    private void clearPhotos(){
        dissolve.cancel();
        handler.removeCallbacks(releaseTask);
        for(int i=0;i<2;i++){layers[i].setImageDrawable(null);images[i]=null;}
        if(surface!=null)surface.clear();
    }
    void stop(){
        running=false;++revision;
        handler.removeCallbacksAndMessages(null);
        resetMotion();idle=false;
        blend.cancel();hero.animate().cancel();hero.setAlpha(0);
        chrome.animate().cancel();chrome.setAlpha(1);
        shade.animate().cancel();shade.setAlpha(1);
        for(ImageView layer:layers)layer.animate().cancel();
        if(active>=0)layers[active].setAlpha(1f);
        releaseOld();
    }
    void release(){++revision;clearPhotos();active=-1;}
    void close(){
        closed=true;
        stop();release();decoder.shutdownNow();
        if(surface!=null)surface.close();
    }
}
