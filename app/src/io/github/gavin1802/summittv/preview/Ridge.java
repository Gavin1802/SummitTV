package io.github.gavin1802.summittv.preview;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Static vector landscape at the system UI resolution. No bitmap cache or animation timer. */
final class Ridge extends Drawable {
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinearGradient sky = new LinearGradient(0,0,0,435,
        new int[]{0xff0c1c39,0xff456798,0xffec998c,0xffffdd9d},
        new float[]{0,.48f,.8f,1}, Shader.TileMode.CLAMP);
    private final int[] ink = {0xff846f88,0xff434e73,0xff223352,0xff101b31,0xff091223};
    private final Path[] ranges = {
        peaks(310,325,285,228,275,304,282,331,345,310,340,285,299,225,267,211,285),
        peaks(209,256,285,311,265,299,347,360,300,367,382,355,313,290,220,277,250),
        peaks(269,291,335,351,334,368,388,390,416,400,395,372,360,351,310,295,270),
        peaks(305,363,385,404,400,415,431,449,437,452,427,410,395,357,379,340,296),
        peaks(355,398,410,439,458,465,475,487,480,460,465,432,409,401,407,365,354)
    };
    private static Path peaks(int... at) {
        Path p = new Path();
        Random random = new Random(at[0]);
        p.moveTo(0,720);
        for (int x=0; x<1280; x+=3) {
            int i = x/80;
            p.lineTo(x,at[i]+(at[i+1]-at[i])*(x%80)/80f + random.nextFloat()*8
                + 4*(float)Math.sin(x*.16) + 6*(float)Math.sin(x*.079+at[0]));
        }
        p.lineTo(1280,at[16]);
        p.lineTo(1280,720);
        p.close();
        return p;
    }
    @Override public void draw(Canvas c) {
        int saved = c.save();
        c.scale(getBounds().width()/1280f, getBounds().height()/720f);
        brush.setShader(sky);
        c.drawRect(0,0,1280,720,brush);
        brush.setShader(null);
        brush.setColor(0xffffefc1);
        c.drawCircle(810,277,39,brush);
        for (int i=0; i<ranges.length; ++i) {
            brush.setColor(ink[i]);
            c.drawPath(ranges[i],brush);
        }
        c.restoreToCount(saved);
    }
    @Override public void setAlpha(int alpha) { brush.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter filter) { brush.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
