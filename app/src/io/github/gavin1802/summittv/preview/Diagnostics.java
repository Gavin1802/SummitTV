package io.github.gavin1802.summittv.preview;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.os.Debug;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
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
    private volatile Bench.Samples current;
    private ScheduledExecutorService memorySampler;
    private RenderMode startedMode;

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
    private String modeLabel() {
        return scenery.requested==scenery.mode ? scenery.mode.title :
            scenery.requested.title+" → "+scenery.mode.title;
    }
    private void renderMenu() {
        String[] labels={"Performance   ·   1080p photos and controls",
            "Balanced   ·   4K surface, 1080p controls",
            "Ultra   ·   native 4K window or Balanced"};
        new AlertDialog.Builder(home).setTitle("Rendering mode   ·   "+scenery.mode.title+" active")
            .setSingleChoiceItems(labels,scenery.requested.ordinal(),(dialog,index)->{
                dialog.dismiss();
                RenderMode choice=RenderMode.values()[index];
                if(choice!=scenery.requested || choice!=scenery.mode)home.selectMode(choice);
            }).setNegativeButton("Cancel",null).show();
    }

    void menu() {
        new AlertDialog.Builder(home).setTitle("Developer Options")
            .setItems(new String[]{"Device and rendering", "Run benchmark  ·  ~2 min 40 s",
                "Last result this session", "Pixel detail test", "4K surface test",
                "Rendering mode   ·   "+modeLabel()}, (d,i)->{
                if (i==0) info();
                else if (i==5) renderMenu();
                else if (i==4) SurfaceProbe.show(home);
                else if (i==3) PixelTest.show(home);
                else if (i==2) show("Last benchmark",last==null?"No completed run this session.":last);
                else new AlertDialog.Builder(home).setTitle("Run benchmark?")
                    .setMessage("Moves focus, changes photos and tests idle motion. Back cancels. "
                        +"Mode   "+modeLabel()+". No apps or inputs will open. A completed run replaces the local report.")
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
            "\nMode   "+modeLabel()+"   ·   Controls   "+scenery.uiSize()+
            "\nPhoto surface   "+scenery.buffer()+
            "\nDecoded photo   "+scenery.photoSize()+"   ·   "+mib(scenery.bitmapBytes())+" MiB held"+
            (scenery.fallback.isEmpty()?"":"\n"+scenery.fallback)+
            "\nApp drawing   ·   "+(scenery.isHardwareAccelerated()?"Accelerated":"Software")+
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
        startedMode=scenery.mode;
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
        memorySampler=Executors.newSingleThreadScheduledExecutor();
        memorySampler.scheduleWithFixedDelay(()->{
            Bench.Samples s=current;
            if(s==null)return;
            s.sampleHeap(heap());
            try {
                long pss=Debug.getPss()*1024L;
                if(current==s && pss>0)s.samplePss(pss);
            } catch(RuntimeException ignored) { /* Some firmware restricts process stats. */ }
        },100,1000,TimeUnit.MILLISECONDS);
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
        if (step==0) {
            current=samples[stage];
            scenery.measureStage(current);
            home.progress(scenery.mode.title+"   ·   "+phase.name()+"    "+(stage+1)+" / "+stages.length+"    ·    Back to cancel");
        }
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
        current=null;
        scenery.measureStage(null);
        if(memorySampler!=null){memorySampler.shutdownNow();memorySampler=null;}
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
        int loads=scenery.loads(), uhd=scenery.uhdLoads();
        String buffer=scenery.buffer(), controls=scenery.uiSize(), finalPhoto=scenery.photoSize();
        String label=modeLabel(), activeMode=scenery.mode.name(), reason=scenery.fallback;
        boolean invalid=startedMode!=scenery.mode || "Unconfirmed".equals(buffer)
            || (scenery.mode!=RenderMode.PERFORMANCE && uhd!=8);
        long maxPss=0, maxPhotos=0;
        for(Bench.Samples s:samples) {
            maxPss=Math.max(maxPss,s.peakPss);
            maxPhotos=Math.max(maxPhotos,s.peakPhotos);
        }
        cancel();
        try {
            StringBuilder summary=new StringBuilder(label+"   ·   4K photos "+uhd+"/"+loads+
                "\nPeak sampled PSS "+(maxPss==0?"n/a":mib(maxPss)+" MiB")+"   ·   Photos "+mib(maxPhotos)+" MiB"+
                "\nWindow P95   ·   over budget / frames\n");
            JSONArray rows=new JSONArray();
            for(int i=0;i<samples.length;i++){
                Bench.Samples s=samples[i];
                long p95=s.percentile(95);
                summary.append("\n").append(stages[i].name()).append("   ");
                if (s.size==0) summary.append("No frames reported");
                else summary.append(String.format(Locale.US,"%.1f ms   ·   %d/%d",p95/1e6,s.overBudget,s.size));
                if(s.postCount()>0) summary.append("  ·  ").append(s.postCount()).append(" posts");
                if(s.missedReports>0)summary.append("   (incomplete)");
                rows.put(new JSONObject().put("stage",stages[i].name()).put("frames",s.size)
                    .put("missedReports",s.missedReports).put("overBudget",s.overBudget)
                    .put("p95Ns",s.size==0?JSONObject.NULL:p95)
                    .put("p50Ns",s.size==0?JSONObject.NULL:s.percentile(50))
                    .put("sampledHeapBytes",s.peakHeap)
                    .put("sampledPssBytes",s.peakPss>0?s.peakPss:JSONObject.NULL)
                    .put("peakPhotoBytes",s.peakPhotos).put("surfacePosts",s.postCount())
                    .put("maxSurfacePostNs",s.maxPost()));
            }
            if (invalid || changed || loads!=11) summary.append("\nCheck run conditions before comparing.");
            JSONObject report=new JSONObject().put("workload",Bench.ID).put("version",version())
                .put("device",Build.MANUFACTURER+" "+Build.MODEL).put("api",Build.VERSION.SDK_INT)
                .put("requestedMode",scenery.requested.name()).put("activeMode",activeMode)
                .put("renderInvalid",invalid).put("fallback",reason).put("controls",controls)
                .put("photoSurface",buffer).put("finalPhoto",finalPhoto).put("uhdPhotos",uhd)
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
