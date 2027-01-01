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

public class FlowerBoxSettingsActivity extends AppCompatActivity {
    private static final int SPEED_MIN = ScreensaverSettings.FLOWER_SPEED_MIN, SPEED_MAX = ScreensaverSettings.FLOWER_SPEED_MAX;
    private static final int FPS_MIN = ScreensaverSettings.FLOWER_FPS_MIN, FPS_MAX = ScreensaverSettings.FLOWER_FPS_MAX;
    private static final int BLOOM_MIN = ScreensaverSettings.FLOWER_BLOOM_MIN, BLOOM_MAX = ScreensaverSettings.FLOWER_BLOOM_MAX;
    private static final int COLOR_MIN = ScreensaverSettings.FLOWER_COLOR_MIN, COLOR_MAX = ScreensaverSettings.FLOWER_COLOR_MAX;
    private static final int SIZE_MIN = ScreensaverSettings.FLOWER_SIZE_MIN, SIZE_MAX = ScreensaverSettings.FLOWER_SIZE_MAX;

    private FlowerBoxPrefs prefs;
    private FlowerBoxView preview;

    private abstract static class SL implements SeekBar.OnSeekBarChangeListener {
        abstract void onValue(int p);
        @Override public void onProgressChanged(SeekBar s, int p, boolean u) { onValue(p); }
        @Override public void onStartTrackingTouch(SeekBar s) {}
        @Override public void onStopTrackingTouch(SeekBar s) {}
    }

    @Override protected void onCreate(Bundle b) {
        ThemeManager.apply(this);
        super.onCreate(b);
        final boolean materialYou = ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this));
        if (materialYou) {
            setContentView(R.layout.activity_flowerbox_material_you);
        } else {
            setContentView(R.layout.activity_flowerbox);
        }
        prefs = new FlowerBoxPrefs(this);
        Toolbar tb = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(tb);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_flowerbox_name);
        }
        if (materialYou) {
            ThemeManager.styleToolbar(tb);
        }
        preview = (FlowerBoxView) findViewById(R.id.preview);
        setupSliders();
        setupButtons();
    }

    @Override protected void onResume() { super.onResume(); if (preview != null) preview.reload(); }
    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    private void setupSliders() {
        final TextView speedLabel = (TextView) findViewById(R.id.speed_label);
        final SeekBar speedSeek = (SeekBar) findViewById(R.id.speed_seek);
        speedSeek.setMax(SPEED_MAX - SPEED_MIN);
        speedSeek.setProgress(prefs.getSpeed() - SPEED_MIN);
        speedLabel.setText(getString(R.string.ss_flowerbox_speed, prefs.getSpeed()));
        speedSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SPEED_MIN + p; prefs.setSpeed(v);
                speedLabel.setText(getString(R.string.ss_flowerbox_speed, v));
                preview.reload();
            }
        });

        final TextView fpsLabel = (TextView) findViewById(R.id.fps_label);
        final SeekBar fpsSeek = (SeekBar) findViewById(R.id.fps_seek);
        fpsSeek.setMax(FPS_MAX - FPS_MIN);
        fpsSeek.setProgress(prefs.getFps() - FPS_MIN);
        fpsLabel.setText(getString(R.string.ss_flowerbox_fps, prefs.getFps()));
        fpsSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = FPS_MIN + p; prefs.setFps(v);
                fpsLabel.setText(getString(R.string.ss_flowerbox_fps, v));
                preview.reload();
            }
        });

        final TextView bloomLabel = (TextView) findViewById(R.id.bloom_label);
        final SeekBar bloomSeek = (SeekBar) findViewById(R.id.bloom_seek);
        bloomSeek.setMax(BLOOM_MAX - BLOOM_MIN);
        bloomSeek.setProgress(prefs.getBloom() - BLOOM_MIN);
        bloomLabel.setText(getString(R.string.ss_flowerbox_bloom, prefs.getBloom()));
        bloomSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = BLOOM_MIN + p; prefs.setBloom(v);
                bloomLabel.setText(getString(R.string.ss_flowerbox_bloom, v));
                preview.reload();
            }
        });

        final TextView colorLabel = (TextView) findViewById(R.id.color_label);
        final SeekBar colorSeek = (SeekBar) findViewById(R.id.color_seek);
        colorSeek.setMax(COLOR_MAX - COLOR_MIN);
        colorSeek.setProgress(prefs.getColorSpeed() - COLOR_MIN);
        colorLabel.setText(getString(R.string.ss_flowerbox_color, prefs.getColorSpeed()));
        colorSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = COLOR_MIN + p; prefs.setColorSpeed(v);
                colorLabel.setText(getString(R.string.ss_flowerbox_color, v));
                preview.reload();
            }
        });
        final TextView morphLabel = (TextView) findViewById(R.id.morph_label);
        final SeekBar morphSeek = (SeekBar) findViewById(R.id.morph_seek);
        if (morphLabel != null && morphSeek != null) {
            morphSeek.setMax(10);
            morphSeek.setProgress(prefs.getMorphSpeed());
            morphLabel.setText(getString(R.string.ss_flowerbox_morph, prefs.getMorphSpeed()));
            morphSeek.setOnSeekBarChangeListener(new SL() {
                @Override void onValue(int p) {
                    int v = p;
                    prefs.setMorphSpeed(v);
                    morphLabel.setText(getString(R.string.ss_flowerbox_morph, v));
                    preview.reload();
                }
            });
        }

    
        final TextView sizeLabel = (TextView) findViewById(R.id.size_label);
        final SeekBar sizeSeek = (SeekBar) findViewById(R.id.size_seek);
        if (sizeLabel != null && sizeSeek != null) {
            sizeSeek.setMax(SIZE_MAX - SIZE_MIN);
            sizeSeek.setProgress(prefs.getSize() - SIZE_MIN);
            sizeLabel.setText(getString(R.string.ss_flowerbox_size, prefs.getSize()));
            sizeSeek.setOnSeekBarChangeListener(new SL() {
                @Override void onValue(int p) {
                    int v = SIZE_MIN + p;
                    prefs.setSize(v);
                    sizeLabel.setText(getString(R.string.ss_flowerbox_size, v));
                    preview.reload();
                }
            });
        }

    }

    private void setupButtons() {
        findViewById(R.id.preview_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(FlowerBoxSettingsActivity.this, FlowerBoxPreviewActivity.class));
            }
        });
        findViewById(R.id.dream_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); }
                catch (ActivityNotFoundException e) {
                    Toast.makeText(FlowerBoxSettingsActivity.this, R.string.ss_dream_unavailable, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
