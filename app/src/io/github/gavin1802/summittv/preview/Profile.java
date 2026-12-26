package io.github.gavin1802.summittv.preview;

import org.json.JSONException;
import org.json.JSONObject;

/** Only the fields below are interpreted. No remote URLs, package names or commands. */
final class Profile {
    final int scene, interval, delay, duration;
    final boolean drift, sound;
    final String mode, unit;
    String city = "";
    double lat, lon;

    Profile(JSONObject o) throws JSONException {
        if (o.optInt("version",2)!=2) throw new JSONException("Unsupported version");
        scene=choice(o,"scene",0,0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15);
        interval=choice(o,"interval",60,0,30,60,300,900);
        delay=choice(o,"delay",60,0,15,60,120,300);
        duration=choice(o,"duration",2000,0,1000,2000,3000);
        drift=o.optBoolean("drift",true);
        sound=o.optBoolean("sound",true);
        unit="C".equals(o.optString("unit"))?"C":"F";
        mode=o.optString("mode","off");
        if ("live".equals(mode)) {
            JSONObject place=o.getJSONObject("place");
            lat=place.getDouble("lat");
            lon=place.getDouble("lon");
            city=place.getString("name");
            if (!(Math.abs(lat)<=90 && Math.abs(lon)<=180) || city.length()>85
                || city.trim().isEmpty() || city.matches("(?s).*[\\p{Cc}\\p{Cf}].*")) throw new JSONException("Invalid city");
        } else if (!"off".equals(mode)&&!"demo".equals(mode)) throw new JSONException("Invalid weather");
    }

    private static int choice(JSONObject o,String key,int fallback,int... values) throws JSONException {
        int v=o.has(key)?o.getInt(key):fallback;
        for (int n:values) if (v==n) return v;
        throw new JSONException(key);
    }

    String description() {
        return "Opening scene " + (scene+1) + " of 16\nSpotlight " + duration/1000 + " s   ·   Idle "
            + (delay==0?"off":delay+" s") + "\nRotate " + (interval==0?"manually":"every "+interval+" s")
            + "   ·   Motion " + (drift?"on":"off") + "\nSounds " + (sound?"on":"off") + "\nWeather "
            + ("live".equals(mode)?city+" (°"+unit+")\nApproximate coordinates "+lat+", "+lon+
              " will be sent to Open-Meteo for updates while home is visible. No GPS.":mode);
    }
}
