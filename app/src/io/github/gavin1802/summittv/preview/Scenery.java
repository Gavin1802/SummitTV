package io.github.gavin1802.summittv.preview;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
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
final class Scenery extends FrameLayout {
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
    private final ObjectAnimator drift;
    private final Runnable idleTask=()->setIdle(true);
    private final Runnable rotateTask=()->advance();
    private final Runnable fadeTask=()->fade();
    private final Runnable releaseTask=()->releaseOld();
    private Profile profile;
    private int active=-1, scene, revision, loaded;
    boolean idle;
    private boolean running;
    Scenery(Context context,View controls,Profile initial,float unit,Typeface displayFace) {
        super(context);
        profile=initial;
        scene=initial.scene;
        setBackgroundColor(0xff0c182d);
        photos=new FrameLayout(context);
        addView(photos,-1,-1);
        for (int i=0;i<2;i++) {
            layers[i]=new ImageView(context);
            layers[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
            photos.addView(layers[i],-1,-1);
        }
        shade=new View(context);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x82030a19,0x00040a18,0x0d030b16,0x9e071024,0xe0040a14}));
        addView(shade,-1,-1);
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
        addView(hero,-1,-1);
        chrome=controls;
        addView(controls,-1,-1);
        drift=ObjectAnimator.ofPropertyValuesHolder(photos,
            PropertyValuesHolder.ofFloat(SCALE_X,1f,1.085f),PropertyValuesHolder.ofFloat(SCALE_Y,1f,1.085f));
        drift.setDuration(52000);
        drift.setRepeatMode(ValueAnimator.REVERSE);
        drift.setRepeatCount(ValueAnimator.INFINITE);
    }
    int sceneId() { return scene; }
    int loads() { return loaded; }
    String photoSize() {
        if(active<0) return "Loading";
        android.graphics.drawable.Drawable image=layers[active].getDrawable();
        if(!(image instanceof android.graphics.drawable.BitmapDrawable)) return "Unavailable";
        Bitmap bitmap=((android.graphics.drawable.BitmapDrawable)image).getBitmap();
        return bitmap.getWidth()+" × "+bitmap.getHeight();
    }
    void reset(Profile prefs, int opening) {
        boolean restart=running;
        stop();
        release();
        loaded=0;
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
    private void resetMotion() { drift.cancel(); photos.setScaleX(1);photos.setScaleY(1); }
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
        String path="scenes/"+scene+".webp";
        int width=getResources().getDisplayMetrics().widthPixels;
        decoder.execute(()->{
            try(InputStream in=getResources().getAssets().open(path)){
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inSampleSize=width<=960?2:1;
                Bitmap bitmap=BitmapFactory.decodeStream(in,null,options);
                if(bitmap!=null)handler.post(()->{
                    if(!running||serial!=revision){bitmap.recycle();return;}
                    int next=active==0?1:0;
                    ImageView front=layers[next];
                    handler.removeCallbacks(releaseTask);
                    front.animate().cancel();
                    front.setImageBitmap(bitmap);
                    front.setAlpha(active<0?1f:0f);
                    front.bringToFront();
                    front.animate().alpha(1f).setDuration(1150).start();
                    active=next;
                    loaded++;
                    handler.postDelayed(releaseTask,1300);
                });
            } catch(IOException ignored) { /* Retain the last photo or dark background. */ }
        });
    }
    private void releaseOld(){if(active>=0)layers[1-active].setImageDrawable(null);}
    private void clearPhotos(){for(ImageView layer:layers){layer.animate().cancel();layer.setImageDrawable(null);}}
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
    void release(){clearPhotos();active=-1;}
    void close(){stop();release();decoder.shutdownNow();}
}
