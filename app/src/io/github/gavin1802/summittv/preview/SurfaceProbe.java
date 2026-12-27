package io.github.gavin1802.summittv.preview;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;
import android.widget.TextView;

/** One static buffer per surface configuration. Never changes the display mode or the shelf. */
final class SurfaceProbe extends SurfaceView implements SurfaceHolder.Callback {
    private final TextView report;
    private final Runnable timeout = () -> unavailable("No surface callback");

    private SurfaceProbe(Context context, TextView report) {
        super(context);
        this.report = report;
        getHolder().setFixedSize(ProbeResult.WIDTH, ProbeResult.HEIGHT);
        getHolder().addCallback(this);
    }

    static void show(Home owner) {
        Dialog dialog = new Dialog(owner, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        FrameLayout root = new FrameLayout(owner);
        TextView report = new TextView(owner);
        report.setGravity(Gravity.CENTER_HORIZONTAL);
        report.setTextColor(0xffe2ecff);
        int height = owner.getResources().getDisplayMetrics().heightPixels;
        report.setPadding(0, height/24, 0, 0);
        report.setTextSize(TypedValue.COMPLEX_UNIT_PX, height/36f);
        report.setText("Requesting a 3840 × 2160 surface…     ·     Back to close");
        SurfaceProbe probe = new SurfaceProbe(owner, report);
        root.addView(probe, -1, -1);
        root.addView(report, -1, -2);
        dialog.setContentView(root);
        dialog.show();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postDelayed(timeout, 4000);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(timeout);
        super.onDetachedFromWindow();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {}
    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        removeCallbacks(timeout);
        report.setText("Surface closed     ·     Back to close");
    }

    private void unavailable(String reason) {
        report.setText("4K test unavailable     ·     "+reason+"     ·     Back to close");
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        removeCallbacks(timeout);
        try {
            Canvas canvas = holder.lockCanvas();
            if (canvas == null) {
                unavailable("No drawing buffer");
                return;
            }
            int w, h;
            try {
                w = canvas.getWidth();
                h = canvas.getHeight();
                PixelTest.drawChart(canvas, w, h, null);
            } finally {
                holder.unlockCanvasAndPost(canvas);
            }
            Display.Mode mode = getDisplay().getMode();
            report.setText(ProbeResult.describe(mode.getPhysicalWidth(), mode.getPhysicalHeight(),
                getWidth(), getHeight(), w, h));
        } catch (RuntimeException | OutOfMemoryError failure) {
            unavailable(failure.getClass().getSimpleName());
        }
    }
}
