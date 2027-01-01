package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class MystifyPrefs {
    private static final String FILE = "mystify_prefs";
    private final SharedPreferences prefs;
    public MystifyPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.MYSTIFY_SPEED_DEFAULT),
                ScreensaverSettings.MYSTIFY_SPEED_MIN, ScreensaverSettings.MYSTIFY_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_SPEED_MIN, ScreensaverSettings.MYSTIFY_SPEED_MAX)).apply();
    }
    public int getShapes() {
        return ScreensaverSettings.clamp(prefs.getInt("shapes", ScreensaverSettings.MYSTIFY_SHAPES_DEFAULT),
                ScreensaverSettings.MYSTIFY_SHAPES_MIN, ScreensaverSettings.MYSTIFY_SHAPES_MAX);
    }
    public void setShapes(int v) {
        prefs.edit().putInt("shapes", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_SHAPES_MIN, ScreensaverSettings.MYSTIFY_SHAPES_MAX)).apply();
    }
    public int getTrail() {
        return ScreensaverSettings.clamp(prefs.getInt("trail", ScreensaverSettings.MYSTIFY_TRAIL_DEFAULT),
                ScreensaverSettings.MYSTIFY_TRAIL_MIN, ScreensaverSettings.MYSTIFY_TRAIL_MAX);
    }
    public void setTrail(int v) {
        prefs.edit().putInt("trail", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_TRAIL_MIN, ScreensaverSettings.MYSTIFY_TRAIL_MAX)).apply();
    }
    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.MYSTIFY_FPS_DEFAULT),
                ScreensaverSettings.MYSTIFY_FPS_MIN, ScreensaverSettings.MYSTIFY_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_FPS_MIN, ScreensaverSettings.MYSTIFY_FPS_MAX)).apply();
    }
    public int getPalette() {
        return ScreensaverSettings.clamp(prefs.getInt("palette", ScreensaverSettings.MYSTIFY_PALETTE_DEFAULT),
                ScreensaverSettings.MYSTIFY_PALETTE_MIN, ScreensaverSettings.MYSTIFY_PALETTE_MAX);
    }
    public void setPalette(int v) {
        prefs.edit().putInt("palette", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_PALETTE_MIN, ScreensaverSettings.MYSTIFY_PALETTE_MAX)).apply();
    }
}
