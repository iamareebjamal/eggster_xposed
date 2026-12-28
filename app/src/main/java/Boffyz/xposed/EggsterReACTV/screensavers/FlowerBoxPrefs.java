package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class FlowerBoxPrefs {
    private static final String FILE = "flowerbox_prefs";
    private final SharedPreferences prefs;
    public FlowerBoxPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.FLOWER_SPEED_DEFAULT),
                ScreensaverSettings.FLOWER_SPEED_MIN, ScreensaverSettings.FLOWER_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_SPEED_MIN, ScreensaverSettings.FLOWER_SPEED_MAX)).apply();
    }
    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.FLOWER_FPS_DEFAULT),
                ScreensaverSettings.FLOWER_FPS_MIN, ScreensaverSettings.FLOWER_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_FPS_MIN, ScreensaverSettings.FLOWER_FPS_MAX)).apply();
    }
    public int getBloom() {
        return ScreensaverSettings.clamp(prefs.getInt("bloom", ScreensaverSettings.FLOWER_BLOOM_DEFAULT),
                ScreensaverSettings.FLOWER_BLOOM_MIN, ScreensaverSettings.FLOWER_BLOOM_MAX);
    }
    public void setBloom(int v) {
        prefs.edit().putInt("bloom", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_BLOOM_MIN, ScreensaverSettings.FLOWER_BLOOM_MAX)).apply();
    }
    public int getColorSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("color_speed", ScreensaverSettings.FLOWER_COLOR_DEFAULT),
                ScreensaverSettings.FLOWER_COLOR_MIN, ScreensaverSettings.FLOWER_COLOR_MAX);
    }
    public void setColorSpeed(int v) {
        prefs.edit().putInt("color_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_COLOR_MIN, ScreensaverSettings.FLOWER_COLOR_MAX)).apply();
    }
    public int getMorphSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("morph_speed", ScreensaverSettings.FLOWER_MORPH_DEFAULT),
                ScreensaverSettings.FLOWER_MORPH_MIN, ScreensaverSettings.FLOWER_MORPH_MAX);
    }
    public void setMorphSpeed(int v) {
        prefs.edit().putInt("morph_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_MORPH_MIN, ScreensaverSettings.FLOWER_MORPH_MAX)).apply();
    }
    public int getSize() {
        return ScreensaverSettings.clamp(prefs.getInt("size", ScreensaverSettings.FLOWER_SIZE_DEFAULT),
                ScreensaverSettings.FLOWER_SIZE_MIN, ScreensaverSettings.FLOWER_SIZE_MAX);
    }
    public void setSize(int v) {
        prefs.edit().putInt("size", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_SIZE_MIN, ScreensaverSettings.FLOWER_SIZE_MAX)).apply();
    }
}
