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

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        bindings = getSharedPreferences("bindings", MODE_PRIVATE);
        unit = getResources().getDisplayMetrics().widthPixels / 1280f;
        LinearLayout root = stack(LinearLayout.VERTICAL);
        root.setBackground(new Ridge());
        root.setPadding(px(62),px(42),px(62),px(44));
        LinearLayout top = stack(LinearLayout.HORIZONTAL);
        top.addView(text("SummitTV", 27), weight(48));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("EEE, MMM d     h:mm a");
        clock.setFormat24Hour("EEE, MMM d     HH:mm");
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(22));
        clock.setTextColor(0xffffffff);
        clock.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(clock, -2, px(48));
        root.addView(top);
        root.addView(new Space(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        status = text("Finding apps and HDMI inputs…", 17);
        root.addView(status, -1, px(55));
        LinearLayout first = stack(LinearLayout.HORIZONTAL);
        for (int i = 0; i < favorites.length; ++i) {
            final int slot = i;
            TextView tile = button(Shelf.NAMES[i], COLORS[i]);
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
        String[] titles = {"All apps", "HDMI inputs", "TV settings"};
        for (int i = 0; i < titles.length; ++i) {
            final int index = i;
            TextView tile = button(titles[i], 0xff22304a);
            tile.setOnClickListener(v -> {
                if (index == 2) open(new Intent(Settings.ACTION_SETTINGS), "Open settings using the remote.");
                else choose(index == 0 ? -1 : -2);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(px(172),px(54));
            params.setMargins(px(9),0,px(9),0);
            tools.addView(tile,params);
        }
        root.addView(tools);
        setContentView(root);
        favorites[0].requestFocus();
    }

    @Override protected void onResume() {
        super.onResume();
        int request = ++generation;
        worker.execute(() -> {
            Catalog next = new Catalog(getApplicationContext());
            runOnUiThread(() -> {
                if (request != generation || isDestroyed() || isFinishing()) return;
                catalog = next;
                explain();
            });
        });
    }
    @Override protected void onDestroy() {
        ++generation;
        worker.shutdownNow();
        super.onDestroy();
    }

    private Catalog.Target find(int i) {
        return catalog.lookup(i, bindings.getString("slot" + i,null));
    }
    private void explain() {
        if (catalog == null) return;
        for (int i = 0; i < favorites.length; i++) {
            if (!favorites[i].hasFocus()) continue;
            Catalog.Target t = find(i);
            String caption = t == null ? "Select to choose " + (i < 4 ? "an app" : "an HDMI input")
                    : t.label + "     ·     Hold OK to change";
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
                    explain();
                    message("Saved. Press OK to open.");
                }
            }).setNegativeButton("Cancel",null);
        if (slot >= 0) builder.setNeutralButton("Reset", (dialog,i) -> {
            bindings.edit().remove("slot"+slot).apply();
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
        button.setId(View.generateViewId());
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(px(14));
        button.setBackground(fill);
        button.setOnFocusChangeListener((v,on) -> {
            fill.setStroke(px(3),on ? 0xffffffff : 0);
            float scale = on ? 1.065f : 1f;
            v.animate().scaleX(scale).scaleY(scale).setDuration(115).start();
            if (on) explain();
        });
        return button;
    }
}
