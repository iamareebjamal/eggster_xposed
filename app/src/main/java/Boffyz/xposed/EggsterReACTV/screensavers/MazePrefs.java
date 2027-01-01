package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Saves the 3D Maze screensaver's settings (separate from the Flying Through Space ones). */
public final class MazePrefs {

    private static final String FILE = "maze_prefs";
    private static final String KEY_SETS = "sets";
    private static final String KEY_SPEED = "speed";
    private static final String KEY_COUNT = "count";
    private static final String KEY_PICSIZE = "picsize";
    private static final String KEY_MAZESIZE = "mazesize";
    private static final String KEY_WALL = "wall";

    private final SharedPreferences prefs;

    public MazePrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Which picture sets are switched on (a fresh copy; the "plain dots" set means nothing in the maze). */
    public Set<String> getSets() {
        final Set<String> saved = prefs.getStringSet(KEY_SETS, null);
        final Set<String> sets = saved == null ? SpriteLibrary.defaultSets() : new HashSet<>(saved);
        sets.remove(SpriteLibrary.DOTS);
        return sets;
    }

    public void setSets(Set<String> sets) {
        prefs.edit().putStringSet(KEY_SETS, new HashSet<>(sets)).apply();
    }

    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt(KEY_SPEED, ScreensaverSettings.MAZE_SPEED_DEFAULT),
                ScreensaverSettings.MAZE_SPEED_MIN, ScreensaverSettings.MAZE_SPEED_MAX);
    }

    public void setSpeed(int value) {
        prefs.edit().putInt(KEY_SPEED, value).apply();
    }

    /** How many pictures stand in the maze. */
    public int getCount() {
        return ScreensaverSettings.clamp(prefs.getInt(KEY_COUNT, ScreensaverSettings.MAZE_COUNT_DEFAULT),
                ScreensaverSettings.MAZE_COUNT_MIN, ScreensaverSettings.MAZE_COUNT_MAX);
    }

    public void setCount(int value) {
        prefs.edit().putInt(KEY_COUNT, value).apply();
    }

    public int getPictureSize() {
        return ScreensaverSettings.clamp(prefs.getInt(KEY_PICSIZE, ScreensaverSettings.SIZE_DEFAULT),
                ScreensaverSettings.SIZE_MIN, ScreensaverSettings.SIZE_MAX);
    }

    public void setPictureSize(int value) {
        prefs.edit().putInt(KEY_PICSIZE, value).apply();
    }

    public int getMazeSize() {
        return ScreensaverSettings.clamp(prefs.getInt(KEY_MAZESIZE, ScreensaverSettings.MAZE_SIZE_DEFAULT), 1, 3);
    }

    public void setMazeSize(int value) {
        prefs.edit().putInt(KEY_MAZESIZE, value).apply();
    }

    public int getWallStyle() {
        return ScreensaverSettings.clamp(prefs.getInt(KEY_WALL, ScreensaverSettings.WALL_BRICK),
                0, ScreensaverSettings.WALL_STYLES - 1);
    }

    public void setWallStyle(int value) {
        prefs.edit().putInt(KEY_WALL, value).apply();
    }
}
