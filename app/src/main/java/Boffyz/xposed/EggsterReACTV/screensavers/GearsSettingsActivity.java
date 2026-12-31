package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.ThemeManager;

public class GearsSettingsActivity extends AppCompatActivity {
    private static final int SPEED_MIN = ScreensaverSettings.GEARS_SPEED_MIN, SPEED_MAX = ScreensaverSettings.GEARS_SPEED_MAX;
    private static final int FPS_MIN = ScreensaverSettings.GEARS_FPS_MIN, FPS_MAX = ScreensaverSettings.GEARS_FPS_MAX;
    private static final int SIZE_MIN = ScreensaverSettings.GEARS_SIZE_MIN, SIZE_MAX = ScreensaverSettings.GEARS_SIZE_MAX;
    private static final int COLOR_MIN = ScreensaverSettings.GEARS_COLOR_MIN, COLOR_MAX = ScreensaverSettings.GEARS_COLOR_MAX;

    private GearsPrefs prefs;
    private GearsGLView preview;

    private abstract static class SL implements SeekBar.OnSeekBarChangeListener {
        abstract void onValue(int p);
        @Override public void onProgressChanged(SeekBar s, int p, boolean u) { onValue(p); }
        @Override public void onStartTrackingTouch(SeekBar s) {}
        @Override public void onStopTrackingTouch(SeekBar s) {}
    }

    @Override
    protected void onCreate(Bundle b) {
        ThemeManager.apply(this);
        super.onCreate(b);
        setContentView(R.layout.activity_gears);
        prefs = new GearsPrefs(this);
        Toolbar tb = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(tb);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_gears_name);
        }
        preview = (GearsGLView) findViewById(R.id.preview);
        setupSliders();
        setupButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (preview != null) { preview.onResume(); preview.reload(); }
    }

    @Override
    protected void onPause() {
        if (preview != null) preview.onPause();
        super.onPause();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }

    private void setupSliders() {
        final TextView speedLabel = (TextView) findViewById(R.id.speed_label);
        final SeekBar speedSeek = (SeekBar) findViewById(R.id.speed_seek);
        speedSeek.setMax(SPEED_MAX - SPEED_MIN);
        speedSeek.setProgress(prefs.getSpeed() - SPEED_MIN);
        speedLabel.setText(getString(R.string.ss_gears_speed, prefs.getSpeed()));
        speedSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SPEED_MIN + p; prefs.setSpeed(v);
                speedLabel.setText(getString(R.string.ss_gears_speed, v));
                preview.reload();
            }
        });

        final TextView fpsLabel = (TextView) findViewById(R.id.fps_label);
        final SeekBar fpsSeek = (SeekBar) findViewById(R.id.fps_seek);
        fpsSeek.setMax(FPS_MAX - FPS_MIN);
        fpsSeek.setProgress(prefs.getFps() - FPS_MIN);
        fpsLabel.setText(getString(R.string.ss_gears_fps, prefs.getFps()));
        fpsSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = FPS_MIN + p; prefs.setFps(v);
                fpsLabel.setText(getString(R.string.ss_gears_fps, v));
                preview.reload();
            }
        });

        final TextView sizeLabel = (TextView) findViewById(R.id.size_label);
        final SeekBar sizeSeek = (SeekBar) findViewById(R.id.size_seek);
        sizeSeek.setMax(SIZE_MAX - SIZE_MIN);
        sizeSeek.setProgress(prefs.getSize() - SIZE_MIN);
        sizeLabel.setText(getString(R.string.ss_gears_size, prefs.getSize()));
        sizeSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SIZE_MIN + p; prefs.setSize(v);
                sizeLabel.setText(getString(R.string.ss_gears_size, v));
                preview.reload();
            }
        });

        final TextView colorLabel = (TextView) findViewById(R.id.color_label);
        final SeekBar colorSeek = (SeekBar) findViewById(R.id.color_seek);
        colorSeek.setMax(COLOR_MAX - COLOR_MIN);
        colorSeek.setProgress(prefs.getColorSpeed() - COLOR_MIN);
        colorLabel.setText(getString(R.string.ss_gears_color, prefs.getColorSpeed()));
        colorSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = COLOR_MIN + p; prefs.setColorSpeed(v);
                colorLabel.setText(getString(R.string.ss_gears_color, v));
                preview.reload();
            }
        });
    }

    private void setupButtons() {
        findViewById(R.id.preview_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(GearsSettingsActivity.this, GearsPreviewActivity.class));
            }
        });
        findViewById(R.id.dream_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); }
                catch (ActivityNotFoundException e) {
                    Toast.makeText(GearsSettingsActivity.this, R.string.ss_dream_unavailable, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
