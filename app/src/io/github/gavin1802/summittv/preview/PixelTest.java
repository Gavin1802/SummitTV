package io.github.gavin1802.summittv.preview;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Draw in the current app canvas, with integer coordinates and no texture resampling. */
final class PixelTest extends View {
    private PixelTest(Context context) {
        super(context);
    }
    static void show(Home owner) {
        Dialog dialog = new Dialog(owner,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        dialog.setContentView(new PixelTest(owner));
        dialog.show();
    }
    @Override protected void onDraw(Canvas canvas) {
        int w=getWidth(), h=getHeight();
        drawChart(canvas, w, h, "App canvas    "+w+" × "+h);
    }
    static void drawChart(Canvas canvas, int w, int h, String heading) {
        Paint black = new Paint();
        Paint bars = new Paint();
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        bars.setColor(0xffffffff);
        text.setColor(0xffffffff);
        text.setTextAlign(Paint.Align.CENTER);
        canvas.drawColor(0xff0d182b);
        text.setTextSize(h/25f);
        if (heading!=null) canvas.drawText(heading, w/2f,h*.14f,text);
        text.setTextSize(h/34f);
        for (int i=0;i<2;i++) {
            int pitch=i+1, left=w*(1+5*i)/10, right=left+w*3/10;
            canvas.drawRect(left,h/4,right,3*h/4,black);
            for (int x=left;x+pitch<=right;x+=2*pitch)
                canvas.drawRect(x,h/4,x+pitch,h/2,bars);
            for (int y=h/2;y+pitch<=3*h/4;y+=2*pitch)
                canvas.drawRect(left,y,right,y+pitch,bars);
            canvas.drawText(i==0?"1 px stripes":"2 px stripes",(left+right)/2f,h*.82f,text);
        }
        canvas.drawText("Inspect at 1:1 scale. Press Back to close.",w/2f,h*.94f,text);
    }
}
