package io.github.gavin1802.summittv.preview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.graphics.Canvas;
import android.media.AudioManager;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Home extends Activity {
    private static final int[] COLORS = {0xffa40e20,0xff1765bb,0xff005962,0xffbd2330,0xffc13829,0xff384970};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final TextView[] favorites = new TextView[Shelf.NAMES.length];
    private SharedPreferences bindings;
    private Catalog catalog;
    private int generation;
    private TextView status;
    private float unit;
    private Scenery scenery;
    private Diagnostics diagnostics;
    private Profile savedProfile;
    private View savedFocus;
    private int testSlot;
    private boolean suppressBack;
    private Weather weather;
    private Profile profile;
    private boolean resumed;
    private boolean initialFocus = true;
    private int wakeKey = -1, artworkRevision;
    private final TextView[] shortcuts = new TextView[3];
    private Profile loadProfile() {
        try { return new Profile(new JSONObject(bindings.getString("profile","{}"))); }
        catch (JSONException bad) {
            try {return new Profile(new JSONObject());}
            catch (JSONException impossible){throw new IllegalStateException(impossible);}
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        bindings = getSharedPreferences("bindings", MODE_PRIVATE);
        RenderMode requested=RenderMode.parse(bindings.getString("renderMode","PERFORMANCE"));
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
        android.view.Display.Mode display=getWindowManager().getDefaultDisplay().getMode();
        RenderMode active=requested.resolve(display.getPhysicalWidth(),display.getPhysicalHeight(),
            metrics.widthPixels,metrics.heightPixels);
        String failure=bindings.getString("renderFailure","");
        if(!failure.isEmpty())active=RenderMode.PERFORMANCE;
        int layoutWidth=active.uiWidth(metrics.widthPixels);
        unit = layoutWidth / 1280f;
        LinearLayout root = stack(LinearLayout.VERTICAL);
        profile=loadProfile();
        root.setPadding(px(62),px(42),px(62),px(44));
        LinearLayout top = stack(LinearLayout.HORIZONTAL);
        TextView weatherText=text("",17);
        weatherText.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        weather=new Weather(weatherText);
        top.addView(weatherText,weight(48));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("EEE, MMM d     h:mm a");
        clock.setFormat24Hour("EEE, MMM d     HH:mm");
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(22));
        clock.setPadding(px(16),0,0,0);
        clock.setTextColor(0xffffffff);
        clock.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(clock, -2, px(48));
        root.addView(top);
        root.addView(new Space(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        status = text("Finding apps and HDMI inputs…", 17);
        root.addView(status, -1, px(55));
        Typeface displayFace = Typeface.createFromAsset(getAssets(), "fonts/Manrope_700Bold.ttf");
        LinearLayout first = stack(LinearLayout.HORIZONTAL);
        for (int i = 0; i < favorites.length; ++i) {
            final int slot = i;
            TextView tile = button(Shelf.NAMES[i], COLORS[i]);
            tile.setTypeface(displayFace);
            tile.setLetterSpacing(-.02f);
            tile.setMaxLines(1);
            tile.setEllipsize(TextUtils.TruncateAt.END);
            tile.setSoundEffectsEnabled(false);
            favorites[i] = tile;
            tile.setOnClickListener(v -> activate(slot));
            tile.setOnLongClickListener(v -> { choose(slot); return true; });
            tile.setOnKeyListener((v,key,event) -> {
                if (key == KeyEvent.KEYCODE_MENU) {
                    if (event.getAction() == KeyEvent.ACTION_UP) choose(slot);
                    return true;
                }
                if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
                if (event.getAction() == KeyEvent.ACTION_DOWN)
                    favorites[Shelf.next(slot,key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1)].requestFocus();
                return true;
            });
            first.addView(tile, weight(101));
        }
        root.addView(first);
        LinearLayout tools = stack(LinearLayout.HORIZONTAL);
        tools.setPadding(0,px(27),0,0);
        tools.setGravity(Gravity.CENTER);
        String[] titles = {"All apps", "Inputs", "Settings"};
        for (int i = 0; i < titles.length; ++i) {
            final int index = i;
            TextView tile = button(titles[i], 0xbc202d45);
            shortcuts[i]=tile;
            tile.setOnClickListener(v -> {
                if (index == 2) options();
                else choose(index == 0 ? -1 : -2);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(px(172),px(54));
            params.setMargins(px(9),0,px(9),0);
            tools.addView(tile,params);
        }
        root.addView(tools);
        scenery=new Scenery(this,root,profile,unit,displayFace,requested,active,layoutWidth);
        if(!failure.isEmpty())scenery.fallback=failure;
        for (int i=0;i<6;i++) favorites[i].setNextFocusDownId(shortcuts[i/2].getId());
        setContentView(scenery);
        diagnostics=new Diagnostics(this,scenery);
        favorites[0].requestFocus();
        offer(getIntent());
    }

    @Override protected void onResume() {
        super.onResume();
        resumed=true;
        if(hasWindowFocus()) scenery.start();
        weather.start(profile);
        int request = ++generation;
        worker.execute(() -> {
            Catalog next = new Catalog(getApplicationContext());
            runOnUiThread(() -> {
                if (request != generation || isDestroyed() || isFinishing()) return;
                catalog = next;
                banners();
                explain();
            });
        });
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (scenery==null || !resumed) return;
        if (focused) {
            scenery.start();
            if(idleRequested){idleRequested=false;scenery.setIdle(true);}
            diagnostics.onFocus();
        } else {
            if (diagnostics.active()) diagnostics.cancel();
            scenery.stop();
        }
    }
    @Override protected void onPause() {
        resumed=false;
        diagnostics.cancel();
        suppressBack=false;
        scenery.stop();weather.stop();wakeKey=-1;++generation;++artworkRevision;
        super.onPause();
    }
    @Override protected void onStop(){
        scenery.release();
        super.onStop();
    }
    @Override protected void onDestroy() {
        ++generation;
        worker.shutdownNow();scenery.close();weather.close();
        super.onDestroy();
    }

    private Catalog.Target find(int i) {
        return catalog.lookup(i, bindings.getString("slot" + i,null));
    }
    private void explain() {
        if (savedProfile!=null) return;
        if (catalog == null) return;
        for (int i = 0; i < favorites.length; i++) {
            if (!favorites[i].hasFocus()) continue;
            Catalog.Target t = find(i);
            String caption = t == null ? "Select to assign " + Shelf.NAMES[i] : "";
            status.setText(caption + (catalog.warning.isEmpty() ? "" : "     " + catalog.warning));
            return;
        }
        status.setText(catalog.warning);
    }
    private void activate(int i) {
        if (catalog == null) { message("Finding devices…"); return; }
        Catalog.Target t = find(i);
        if (t == null) choose(i);
        else launch(t, i >= Shelf.INPUT_START);
    }

    // -1 and -2 open the full app or HDMI list without changing the shelf.
    private void choose(int slot) {
        if (catalog == null) { message("Finding devices…"); return; }
        boolean hdmi = slot == -2 || slot >= Shelf.INPUT_START;
        List<Catalog.Target> list = hdmi ? catalog.ports : catalog.apps;
        if (list.isEmpty()) {
            message(hdmi ? "No HDMI inputs reported. Use the TV input selector." : "No launchable apps reported.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i=0; i<labels.length; ++i) {
            Catalog.Target item = list.get(i);
            labels[i] = item.label + (hdmi ? "" : "   ·   " + item.id);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
            .setTitle(slot < 0 ? (hdmi ? "HDMI inputs" : "All apps") : "Assign " + Shelf.NAMES[slot])
            .setItems(labels, (dialog,i) -> {
                Catalog.Target item = list.get(i);
                if (slot < 0) launch(item, hdmi);
                else {
                    bindings.edit().putString("slot"+slot, item.id).apply();
                    banners();
                    explain();
                    message("Saved. Press OK to open.");
                }
            }).setNegativeButton("Cancel",null);
        if (slot >= 0) builder.setNeutralButton("Reset", (dialog,i) -> {
            bindings.edit().remove("slot"+slot).apply();
            banners();
            explain();
        });
        builder.show();
    }

    private void launch(Catalog.Target t, boolean hdmi) {
        if (!hdmi) { open(t.intent, "App unavailable. Hold OK to assign a different app."); return; }
        String fallback = "Use the TV input selector for " + t.label + ".";
        List<ResolveInfo> handlers = getPackageManager().queryIntentActivities(t.intent, 0);
        // A generic Amazon Live TV handler may open a channel scan instead of HDMI.
        if (handlers.size() != 1) { message(fallback); return; }
        android.content.pm.ActivityInfo ai = handlers.get(0).activityInfo;
        if (ai == null || !ai.exported || (ai.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                || "com.amazon.tv.livetv".equals(ai.packageName)) { message(fallback); return; }
        open(new Intent(t.intent).setClassName(ai.packageName,ai.name), fallback);
    }
    private void open(Intent intent, String error) {
        try { startActivity(intent); }
        catch (ActivityNotFoundException | SecurityException ex) { message(error); }
    }
    private void message(String text) { Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
    private int px(int value) { return Math.round(value * unit); }
    private LinearLayout stack(int direction) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(direction);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }
    private LinearLayout.LayoutParams weight(int height) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,px(height),1f);
        p.setMargins(px(8),0,px(8),0);
        return p;
    }
    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setText(value);
        t.setTextColor(0xffffffff);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        return t;
    }
    private TextView button(String value,int color) {
        TextView button = text(value,19);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setClickable(true);
        button.setSoundEffectsEnabled(false);
        button.setId(View.generateViewId());
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(px(14));
        button.setBackground(fill);
        button.setOnFocusChangeListener((v,on) -> {
            Drawable current=button.getBackground();
            if(current instanceof LayerDrawable) {
                GradientDrawable stroke=(GradientDrawable)((LayerDrawable)current).getDrawable(1);
                stroke.setStroke(px(4),on?0xffffffff:0);
            } else if(current instanceof GradientDrawable) {
                ((GradientDrawable)current).setStroke(px(3),on ? 0xffffffff : 0);
            }
            float scale = on ? 1.065f : 1f;
            v.animate().scaleX(scale).scaleY(scale).setDuration(115).start();
            if (on) {
                explain();
                if (initialFocus) {
                    initialFocus=false;
                    for(TextView shortcut:shortcuts)shortcut.setNextFocusUpId(v.getId());
                    return;
                }
                if (!resumed||scenery==null||!hasWindowFocus())return;
                if (profile.sound && Settings.System.getInt(getContentResolver(),
                        Settings.System.SOUND_EFFECTS_ENABLED,1)==1) {
                    AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
                    if(am!=null)am.playSoundEffect(AudioManager.FX_KEY_CLICK,.06f);
                }
                for(int i=0;i<favorites.length;i++) if(v==favorites[i]){
                    Catalog.Target t=catalog==null?null:find(i);
                    String name=i<4&&t!=null?t.label:Shelf.NAMES[i];
                    scenery.spotlight(name,COLORS[i]);
                    for(TextView shortcut:shortcuts)shortcut.setNextFocusUpId(v.getId());
                    return;
                }
                scenery.fade();
            }
        });
        return button;
    }

    private void banners() {
        if (catalog==null) return;
        int request=++artworkRevision;
        for (int slot=0;slot<4;slot++){
            final int i=slot;
            Catalog.Target t=find(i);
            TextView tile=favorites[i];
            String label=t==null?Shelf.NAMES[i]:t.label;
            tile.setContentDescription(label);
            tile.setText(label);
            GradientDrawable bg=new GradientDrawable();
            bg.setColor(COLORS[i]);bg.setCornerRadius(px(14));
            bg.setStroke(px(3),tile.hasFocus()?0xffffffff:0);
            tile.setBackground(bg);
            tile.setClipToOutline(true);
            if(t==null) continue;
            worker.execute(()->{
                try {
                    ResolveInfo info=getPackageManager().resolveActivity(t.intent,0);
                    if(info==null||info.activityInfo==null)return;
                    Drawable art=info.activityInfo.loadBanner(getPackageManager());
                    if(art==null || art.getIntrinsicWidth()<art.getIntrinsicHeight()*1.45f) return;
                    int width=unit>1.5f?576:384;
                    Bitmap image=Bitmap.createBitmap(width,width*9/16,Bitmap.Config.ARGB_8888);
                    art.setBounds(0,0,image.getWidth(),image.getHeight());
                    art.draw(new Canvas(image));
                    runOnUiThread(()->{
                        if(request!=artworkRevision||isDestroyed()||!resumed)return;
                        GradientDrawable stroke=new GradientDrawable();
                        stroke.setCornerRadius(px(14));
                        stroke.setStroke(px(4),tile.hasFocus()?0xffffffff:0);
                        tile.setText("");
                        tile.setBackground(new LayerDrawable(new Drawable[]{
                            new BitmapDrawable(getResources(),image),stroke}));
                        tile.setOutlineProvider(new android.view.ViewOutlineProvider(){
                            @Override public void getOutline(View view,android.graphics.Outline outline){
                                outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),px(14));
                            }
                        });
                    });
                } catch(RuntimeException ignored) { /* Keep the title if the app was updated. */ }
            });
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if (key==KeyEvent.KEYCODE_BACK && suppressBack) {
            if (event.getAction()==KeyEvent.ACTION_UP) suppressBack=false;
            return true;
        }
        if (diagnostics!=null && diagnostics.active() && (key==KeyEvent.KEYCODE_BACK || key==KeyEvent.KEYCODE_MENU || !event.isSystem())) {
            if (key==KeyEvent.KEYCODE_BACK) {
                suppressBack=event.getAction()==KeyEvent.ACTION_DOWN;
                diagnostics.cancel();
                message("Benchmark cancelled");
            }
            return true;
        }
        if(key==wakeKey){
            if(event.getAction()==KeyEvent.ACTION_UP)wakeKey=-1;
            return true;
        }
        if(scenery!=null&&event.getAction()==KeyEvent.ACTION_DOWN){
            scenery.touch();
            boolean nav=key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||
                key==KeyEvent.KEYCODE_BACK||key==KeyEvent.KEYCODE_MENU||
                (key>=KeyEvent.KEYCODE_DPAD_UP&&key<=KeyEvent.KEYCODE_DPAD_RIGHT);
            if(nav&&scenery.idle){wakeKey=key;scenery.setIdle(false);return true;}
        }
        return super.dispatchKeyEvent(event);
    }

    void enterTest() {
        savedFocus=getCurrentFocus();
        savedProfile=profile;
        try {
            profile=new Profile(new JSONObject().put("delay",0).put("interval",0).put("sound",false));
        } catch (JSONException impossible) { throw new IllegalStateException(impossible); }
        weather.start(profile);
        scenery.reset(profile,profile.scene);
        testSlot=0;
        favorites[0].requestFocus();
        progress("Preparing benchmark    ·    Back to cancel");
    }
    void progress(String label) { status.setText(label); }
    void moveTestFocus() {
        testSlot=Shelf.next(testSlot,1);
        favorites[testSlot].requestFocus();
    }
    void exitTest(int scene) {
        profile=savedProfile;
        savedProfile=null;
        scenery.reset(profile,scene);
        if (resumed) weather.start(profile);
        if (savedFocus!=null) savedFocus.requestFocus();
        savedFocus=null;
        explain();
    }

    void selectMode(RenderMode mode) {
        bindings.edit().remove("renderFailure").putString("renderMode",mode.name()).apply();
        recreate();
    }

    void recoverRenderer(String reason) {
        if(isFinishing() || isDestroyed())return;
        bindings.edit().putString("renderFailure",reason).apply();
        message(reason+" · Returning to Performance. Select a mode to retry.");
        recreate();
    }

    private void options(){
        String[] actions={"Next scene","Idle view","Photo collection","Appearance and weather","TV settings","Developer Options","Reset appearance"};
        AlertDialog options=new AlertDialog.Builder(this).setTitle("Settings").setItems(actions,(d,i)->{
            if(i==0)scenery.advance();
            else if(i==1)idleRequested=true;
            else if(i==2)chooseCollection();
            else if(i==3)new AlertDialog.Builder(this).setTitle("Appearance and weather")
                .setMessage(profile.description()+"\n\nUse Customize on the computer to export a new profile. Weather data by Open-Meteo (CC BY 4.0).")
                .setPositiveButton("OK",null).show();
            else if(i==4)open(new Intent(Settings.ACTION_SETTINGS),"Use the TV settings button.");
            else if(i==5)diagnostics.menu();
            else new AlertDialog.Builder(this).setMessage("Restore the default photo, timing and sound, and remove weather?")
                .setNegativeButton("Cancel",null).setPositiveButton("Reset",(dlg,which)->apply("{}")).show();
        }).create();
        options.show();
    }
    private void chooseCollection() {
        String[] labels=new String[Albums.ALL.length];
        int current=0;
        for (int i=0; i<labels.length; i++) {
            Album a=Albums.ALL[i];
            labels[i]=a.title+"   ·   "+a.size();
            if (profile.album==a) current=i;
        }
        new AlertDialog.Builder(this).setTitle("Photo collection")
            .setSingleChoiceItems(labels,current,(dialog,i)->{
                dialog.dismiss();
                Album selected=Albums.ALL[i];
                if (selected==profile.album) return;
                try {
                    JSONObject prefs=new JSONObject(bindings.getString("profile","{}"));
                    prefs.put("collection",selected.id);
                    prefs.put("scene",selected.first());
                    apply(prefs.toString());
                } catch (JSONException bad) {
                    message("Could not switch collections. Check your saved appearance.");
                }
            }).setNegativeButton("Cancel",null).show();
    }
    private boolean idleRequested;
    private void apply(String json) {
        bindings.edit().putString("profile",json).apply();
        profile=loadProfile();
        scenery.configure(profile);
        if(resumed)weather.start(profile);
        message("Appearance saved");
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        offer(intent);
    }
    private void offer(Intent intent) {
        if(intent==null||!intent.hasExtra("summitProfile"))return;
        String encoded=intent.getStringExtra("summitProfile");
        intent.removeExtra("summitProfile");
        if(encoded==null||encoded.length()>4096)return;
        try {
            String value=new String(Base64.decode(encoded,Base64.URL_SAFE),StandardCharsets.UTF_8);
            JSONObject raw=new JSONObject(value);
            if(raw.getInt("version")!=2)throw new JSONException("Version");
            Profile candidate=new Profile(raw);
            AlertDialog confirm=new AlertDialog.Builder(this).setTitle("Apply these home settings?")
                .setMessage(candidate.description()+"\n\nAccept only a profile you just sent.")
                .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,i)->apply(value))
                .create();
            confirm.setOnShowListener(dialog->confirm.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus());
            confirm.show();
        } catch(IllegalArgumentException | JSONException invalid) {message("Invalid settings file");}
    }
}
