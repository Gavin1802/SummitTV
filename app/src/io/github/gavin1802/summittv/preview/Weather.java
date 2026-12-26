package io.github.gavin1802.summittv.preview;

import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import java.net.URL;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** Optional noncommercial weather data by Open-Meteo, CC BY 4.0. */
final class Weather {
    private final TextView text;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private String cacheId="", cached="";
    private long next;
    private int revision;
    Weather(TextView label) { text=label; }
    void stop() {
        revision++;
        handler.removeCallbacksAndMessages(null);
    }
    void close() { stop(); worker.shutdownNow(); }
    void start(Profile p) {
        stop();
        if (!"live".equals(p.mode)) {
            text.setText("demo".equals(p.mode)?("C".equals(p.unit)?"☁  1°C  ·  Sample":"☁  34°F  ·  Sample"):"");
            return;
        }
        final String key=p.lat+","+p.lon+","+p.unit;
        if (!key.equals(cacheId)) { cacheId=key; next=0; cached=""; }
        long now=android.os.SystemClock.elapsedRealtime();
        text.setText(cached);
        if (now>=next) {
            final int request=revision;
            next=now+1800000;
            worker.execute(()->{
                String result=read(p);
                handler.post(()->{
                    if (!cacheId.equals(key)) return;
                    cached=result;
                    if (request==revision) text.setText(result);
                });
            });
        }
        handler.postDelayed(()->start(p),next-now);
    }
    private static String read(Profile p) {
        HttpsURLConnection connection=null;
        try {
            String unit="C".equals(p.unit)?"celsius":"fahrenheit";
            String query="latitude="+p.lat+"&longitude="+p.lon+"&current=temperature_2m,weather_code,is_day&temperature_unit="+unit;
            connection=(HttpsURLConnection)new URL("https://api.open-meteo.com/v1/forecast?"+query).openConnection();
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setInstanceFollowRedirects(false);
            if (connection.getResponseCode()!=200) return "";
            try (InputStream in=connection.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buf=new byte[1024];
                int n;
                while ((n=in.read(buf))!=-1) {
                    if (out.size()+n>16384) return "";
                    out.write(buf,0,n);
                }
                JSONObject current=new JSONObject(out.toString("UTF-8")).getJSONObject("current");
                int code=current.getInt("weather_code");
                String icon=code==0?(current.getInt("is_day")==1?"☀":"☾"):code<=48?"☁":code>=95?"ϟ":
                    (code>=71&&code<=77||code==85||code==86)?"❄":"☂";
                return icon+"  "+Math.round(current.getDouble("temperature_2m"))+"°"+p.unit;
            }
        } catch (Exception unavailable) { return ""; }
        finally { if(connection!=null) connection.disconnect(); }
    }
}
