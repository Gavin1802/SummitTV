package io.github.gavin1802.summittv.preview;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.view.Display;
import android.view.FrameMetrics;
import android.view.Window;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Foreground-only instrumentation. FrameMetrics reports window work, not panel presentation. */
final class Diagnostics {
    private final Home home;
    private final Scenery scenery;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Bench.Stage[] stages = Bench.Stage.values();
    private Bench.Samples[] samples;
    private Window.OnFrameMetricsAvailableListener listener;
    private boolean pending, running;
    private int stage, step;
    private long started;
    private float hz;
    private int initialScene;
    private final File file;
    private String last;

    Diagnostics(Home owner, Scenery view) {
        home = owner;
        scenery = view;
        File dir = home.getExternalFilesDir(null);
        file = dir == null ? null : new File(dir, "summit-benchmark.json");
    }

    private Display.Mode mode() { return home.getWindowManager().getDefaultDisplay().getMode(); }
    private String display() { return mode().getPhysicalWidth()+" × "+mode().getPhysicalHeight(); }
    private String window() { return scenery.getWidth()+" × "+scenery.getHeight(); }
    private String version() {
        try { return home.getPackageManager().getPackageInfo(home.getPackageName(),0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return "unknown"; }
    }
    private static long mib(long bytes) { return bytes / 1048576; }
    private static long heap() {
        Runtime r = Runtime.getRuntime();
        return r.totalMemory()-r.freeMemory();
    }
    private void show(String title, String value) {
        new AlertDialog.Builder(home).setTitle(title).setMessage(value)
            .setPositiveButton("Close",null).show();
    }
    void menu() {
        new AlertDialog.Builder(home).setTitle("Developer Options")
            .setItems(new String[]{"Device and rendering", "Run benchmark  ·  ~2 min 40 s",
                "Last result this session", "Pixel detail test", "4K surface test"}, (d,i)->{
                if (i==0) info();
                else if (i==4) SurfaceProbe.show(home);
                else if (i==3) PixelTest.show(home);
                else if (i==2) show("Last benchmark",last==null?"No completed run this session.":last);
                else new AlertDialog.Builder(home).setTitle("Run benchmark?")
                    .setMessage("Moves focus, changes photos and tests idle motion. Back cancels. "
                        +"No apps or inputs will open. A completed run replaces the local report.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Start",(dialog,which)->{
                        pending=true;
                        timer.post(this::onFocus);
                    }).show();
            }).show();
    }
    private void info() {
        ActivityManager am=(ActivityManager)home.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory=new ActivityManager.MemoryInfo();
        am.getMemoryInfo(memory);
        show("Device and rendering", "SummitTV "+version()+"   ·   Android API "+Build.VERSION.SDK_INT+
            "\n"+Build.MANUFACTURER+" "+Build.MODEL+"   ·   "+Build.HARDWARE+
            "\nDisplay mode   "+display()+"   ·   "+mode().getRefreshRate()+" Hz"+
            "\nApp view   "+window()+"   ·   "+scenery.getResources().getDisplayMetrics().densityDpi+" dpi"+
            "\nDecoded photo   "+scenery.photoSize()+
            "\nStandard Android views   ·   "+(scenery.isHardwareAccelerated()?"Accelerated":"Software")+
            "\nRAM available / total   "+mib(memory.availMem)+" / "+mib(memory.totalMem)+" MiB"+
            "\nJava heap used / limit   "+mib(heap())+" / "+mib(Runtime.getRuntime().maxMemory())+
            " MiB\n\nThese dimensions alone cannot verify native panel detail.");
    }

    boolean active() { return running; }
    void onFocus() {
        if (!pending || !home.hasWindowFocus() || home.isFinishing() || home.isDestroyed()) return;
        pending=false;
        running=true;
        initialScene=scenery.sceneId();
        home.enterTest();
        samples=new Bench.Samples[stages.length];
        for (int i=0;i<samples.length;i++) samples[i]=new Bench.Samples();
        stage=step=0;
        hz=mode().getRefreshRate();
        timer.postDelayed(this::begin,2000);
    }
    private void begin() {
        if (!running) return;
        started=SystemClock.elapsedRealtime();
        listener=(w,frame,lost)->{
            if (running && stage<samples.length)
                samples[stage].record(frame.getMetric(FrameMetrics.TOTAL_DURATION),lost,hz);
        };
        home.getWindow().addOnFrameMetricsAvailableListener(listener,timer);
        tick();
    }
    private void tick() {
        if (!running) return;
        if (step==stages[stage].count) {
            step=0;
            if (++stage==stages.length) { finish(); return; }
        }
        Bench.Stage phase=stages[stage];
        if (step==0) home.progress(phase.name()+"    "+(stage+1)+" / "+stages.length+"    ·    Back to cancel");
        switch (phase) {
            case IDLE: scenery.setIdle(true); break;
            case WAKE: scenery.setIdle(false); break;
            case WALLPAPERS: scenery.advance(); break;
            default: home.moveTestFocus();
        }
        samples[stage].sampleHeap(heap());
        step++;
        timer.postDelayed(this::tick,phase.intervalMs);
    }

    void cancel() {
        pending=false;
        timer.removeCallbacksAndMessages(null);
        if (!running) return;
        running=false;
        if (listener!=null) {
            home.getWindow().removeOnFrameMetricsAvailableListener(listener);
            listener=null;
        }
        home.exitTest(initialScene);
    }

    private void finish() {
        last=null;
        long elapsed=SystemClock.elapsedRealtime()-started;
        boolean changed=hz!=mode().getRefreshRate();
        int loads=scenery.loads();
        cancel();
        try {
            StringBuilder summary=new StringBuilder("P95 frame time  ·  frames over budget\n");
            JSONArray rows=new JSONArray();
            for(int i=0;i<samples.length;i++){
                Bench.Samples s=samples[i];
                long p95=s.percentile(95);
                summary.append("\n").append(stages[i].name()).append("   ");
                if (s.size==0) summary.append("No frames reported");
                else summary.append(String.format(Locale.US,"%.1f ms   ·   %d/%d",p95/1e6,s.overBudget,s.size));
                if(s.missedReports>0)summary.append("   (incomplete)");
                rows.put(new JSONObject().put("stage",stages[i].name()).put("frames",s.size)
                    .put("missedReports",s.missedReports).put("overBudget",s.overBudget)
                    .put("p95Ns",s.size==0?JSONObject.NULL:p95)
                    .put("p50Ns",s.size==0?JSONObject.NULL:s.percentile(50))
                    .put("sampledHeapBytes",s.peakHeap));
            }
            if (changed || loads!=11) summary.append("\nCheck run conditions before comparing.");
            JSONObject report=new JSONObject().put("workload",Bench.ID).put("version",version())
                .put("device",Build.MANUFACTURER+" "+Build.MODEL).put("api",Build.VERSION.SDK_INT)
                .put("display",display()).put("view",window()).put("hz",hz)
                .put("endRateChanged",changed).put("loadedPhotos",loads).put("elapsedMs",elapsed)
                .put("timestamp",System.currentTimeMillis()).put("stages",rows);
            last=summary.toString();
            if (file==null) throw new IOException("No external storage");
            AtomicFile out=new AtomicFile(file);
            FileOutputStream stream=out.startWrite();
            try {
                stream.write(report.toString(2).getBytes(StandardCharsets.UTF_8));
                out.finishWrite(stream);
            } catch (IOException|JSONException e) {
                out.failWrite(stream);
                throw e;
            }
            last+="\n\nSaved summit-benchmark.json";
        } catch(IOException|JSONException|SecurityException e) {
            last=(last==null?"":last)+"\nReport unavailable. Check storage.";
        }
        show("Benchmark complete",last);
    }
}
