package io.github.gavin1802.summittv.preview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** Balanced mode only. Post the newest photo state, never a backlog of idle frames.
 * The monitor fences only surface teardown against an in-flight hardware canvas. */
final class PhotoSurface extends SurfaceView implements SurfaceHolder.Callback {
    interface Client {
        void surfaceReady();
        void surfaceFailed(String reason);
    }
    private final Client client;
    private final HandlerThread worker=new HandlerThread("SummitTV photos");
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Handler renderer;
    private final Object lifetime=new Object();
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private volatile boolean ready, closed;
    private volatile int epoch;
    private volatile Bench.Samples measuring;
    private final Runnable timeout=()->fail("4K surface timed out");
    private final Runnable render=this::drawLatest;
    private Bitmap previous, current;
    private float alpha, zoom;
    private boolean queued;
    private int generation;

    PhotoSurface(Context context, Client client) {
        super(context);
        this.client=client;
        worker.start();
        renderer=new Handler(worker.getLooper());
        getHolder().setFixedSize(ProbeResult.WIDTH,ProbeResult.HEIGHT);
        getHolder().addCallback(this);
    }
    void measure(Bench.Samples samples) { measuring=samples; }
    boolean confirmed() { return ready && !closed; }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        main.postDelayed(timeout,5000);
    }
    @Override public void surfaceCreated(SurfaceHolder holder) {
        main.removeCallbacks(timeout);
        main.postDelayed(timeout,5000);
    }
    @Override public void surfaceChanged(SurfaceHolder holder,int format,int w,int h) {
        if(closed)return;
        if(w!=3840 || h!=2160) { main.post(()->fail("Surface "+w+" × "+h)); return; }
        // Confirm the canvas itself, even if the image is still decoding.
        client.surfaceReady();
    }
    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        main.removeCallbacks(timeout);
        synchronized(lifetime) { ++epoch; ready=false; }
        clear();
    }

    synchronized void submit(Bitmap back, Bitmap front, float mix, float scale) {
        if(closed || !getHolder().getSurface().isValid()) return;
        previous=back; current=front; alpha=mix; zoom=scale; generation=epoch;
        if(!queued){ queued=true; renderer.post(render); }
    }
    synchronized void clear() {
        renderer.removeCallbacks(render);
        queued=false;
        previous=current=null;
    }
    private void drawLatest() {
        final Bitmap back, front;
        final float mix, scale;
        final int token;
        synchronized(this) {
            queued=false;
            back=previous; front=current; mix=alpha; scale=zoom; token=generation;
            previous=current=null;
        }
        synchronized(lifetime) {
            Surface surface=getHolder().getSurface();
            if(closed || token!=epoch || !surface.isValid())return;
            try {
                Bench.Samples stats=measuring;
                long start=System.nanoTime();
                Canvas c=surface.lockHardwareCanvas();
                try {
                    if(c.getWidth()!=3840 || c.getHeight()!=2160)
                        throw new IllegalStateException("Wrong buffer size");
                    c.drawColor(0xff0c182d);
                    c.scale(scale,scale,1920,1080);
                    bounds.set(0,0,3840,2160);
                    if(back!=null && mix<1f) {
                        paint.setAlpha(255);
                        c.drawBitmap(back,null,bounds,paint);
                    }
                    if(front!=null) {
                        paint.setAlpha(Math.round(255*mix));
                        c.drawBitmap(front,null,bounds,paint);
                    }
                } finally { surface.unlockCanvasAndPost(c); }
                if(stats!=null) stats.surfacePost(System.nanoTime()-start);
                if(!ready) {
                    ready=true;
                    main.removeCallbacks(timeout);
                }
            } catch(RuntimeException | OutOfMemoryError error) {
                main.post(()->{ if(token==epoch)fail("4K canvas "+error.getClass().getSimpleName()); });
            }
        }
    }
    private void fail(String reason) { if(!closed)client.surfaceFailed(reason); }
    void close() {
        closed=true;
        measuring=null;
        main.removeCallbacksAndMessages(null);
        clear();
        worker.quitSafely();
    }
}
