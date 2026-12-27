package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class FlowerBoxPrefs {
    private static final String FILE = "flowerbox_prefs";
    private final SharedPreferences prefs;
    public FlowerBoxPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
    public int getSpeed() { return clamp(prefs.getInt("speed", 4), 1, 15); }
    public void setSpeed(int v) { prefs.edit().putInt("speed", clamp(v, 1, 15)).apply(); }
    public int getFps() { return clamp(prefs.getInt("fps", 24), 10, 60); }
    public void setFps(int v) { prefs.edit().putInt("fps", clamp(v, 10, 60)).apply(); }
    public int getBloom() { return clamp(prefs.getInt("bloom", 70), 0, 150); }
    public void setBloom(int v) { prefs.edit().putInt("bloom", clamp(v, 0, 150)).apply(); }
    public int getColorSpeed() { return clamp(prefs.getInt("color_speed", 5), 0, 10); }
    public void setColorSpeed(int v) { prefs.edit().putInt("color_speed", clamp(v, 0, 10)).apply(); }
    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }

    public int getMorphSpeed() { return clamp(prefs.getInt("morph_speed", 5), 0, 10); }
    public void setMorphSpeed(int v) { prefs.edit().putInt("morph_speed", clamp(v, 0, 10)).apply(); }
}
