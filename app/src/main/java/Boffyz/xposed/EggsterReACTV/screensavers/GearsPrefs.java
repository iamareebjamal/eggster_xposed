package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class GearsPrefs {
    private static final String FILE = "gears_prefs";
    private final SharedPreferences prefs;

    public GearsPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.GEARS_SPEED_DEFAULT),
                ScreensaverSettings.GEARS_SPEED_MIN, ScreensaverSettings.GEARS_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_SPEED_MIN, ScreensaverSettings.GEARS_SPEED_MAX)).apply();
    }

    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.GEARS_FPS_DEFAULT),
                ScreensaverSettings.GEARS_FPS_MIN, ScreensaverSettings.GEARS_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_FPS_MIN, ScreensaverSettings.GEARS_FPS_MAX)).apply();
    }

    public int getSize() {
        return ScreensaverSettings.clamp(prefs.getInt("size", ScreensaverSettings.GEARS_SIZE_DEFAULT),
                ScreensaverSettings.GEARS_SIZE_MIN, ScreensaverSettings.GEARS_SIZE_MAX);
    }
    public void setSize(int v) {
        prefs.edit().putInt("size", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_SIZE_MIN, ScreensaverSettings.GEARS_SIZE_MAX)).apply();
    }

    public int getColorSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("color_speed", ScreensaverSettings.GEARS_COLOR_DEFAULT),
                ScreensaverSettings.GEARS_COLOR_MIN, ScreensaverSettings.GEARS_COLOR_MAX);
    }
    public void setColorSpeed(int v) {
        prefs.edit().putInt("color_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_COLOR_MIN, ScreensaverSettings.GEARS_COLOR_MAX)).apply();
    }
}
