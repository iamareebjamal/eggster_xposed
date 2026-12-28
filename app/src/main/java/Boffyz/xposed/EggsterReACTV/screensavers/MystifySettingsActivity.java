package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.ThemeManager;

public class MystifySettingsActivity extends AppCompatActivity {
    private static final int SPEED_MIN = ScreensaverSettings.MYSTIFY_SPEED_MIN, SPEED_MAX = ScreensaverSettings.MYSTIFY_SPEED_MAX;
    private static final int SHAPES_MIN = ScreensaverSettings.MYSTIFY_SHAPES_MIN, SHAPES_MAX = ScreensaverSettings.MYSTIFY_SHAPES_MAX;
    private static final int TRAIL_MIN = ScreensaverSettings.MYSTIFY_TRAIL_MIN, TRAIL_MAX = ScreensaverSettings.MYSTIFY_TRAIL_MAX;
    private static final int FPS_MIN = ScreensaverSettings.MYSTIFY_FPS_MIN, FPS_MAX = ScreensaverSettings.MYSTIFY_FPS_MAX;

    private MystifyPrefs prefs;
    private MystifyView preview;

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
            setContentView(R.layout.activity_mystify_material_you);
        } else {
            setContentView(R.layout.activity_mystify);
        }
        prefs = new MystifyPrefs(this);
        Toolbar tb = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(tb);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_mystify_name);
        }
        if (materialYou) {
            ThemeManager.styleToolbar(tb);
        }
        preview = (MystifyView) findViewById(R.id.preview);
        setupSliders();
        setupPalette();
        setupButtons();
    }

    @Override protected void onResume() { super.onResume(); if (preview != null) preview.reload(); }
    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    private void setupSliders() {
        final TextView speedLabel = (TextView) findViewById(R.id.speed_label);
        final SeekBar speedSeek = (SeekBar) findViewById(R.id.speed_seek);
        speedSeek.setMax(SPEED_MAX - SPEED_MIN);
        speedSeek.setProgress(prefs.getSpeed() - SPEED_MIN);
        speedLabel.setText(getString(R.string.ss_mystify_speed, prefs.getSpeed()));
        speedSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SPEED_MIN + p; prefs.setSpeed(v);
                speedLabel.setText(getString(R.string.ss_mystify_speed, v));
                preview.reload();
            }
        });

        final TextView shapesLabel = (TextView) findViewById(R.id.shapes_label);
        final SeekBar shapesSeek = (SeekBar) findViewById(R.id.shapes_seek);
        shapesSeek.setMax(SHAPES_MAX - SHAPES_MIN);
        shapesSeek.setProgress(prefs.getShapes() - SHAPES_MIN);
        shapesLabel.setText(getString(R.string.ss_mystify_shapes, prefs.getShapes()));
        shapesSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SHAPES_MIN + p; prefs.setShapes(v);
                shapesLabel.setText(getString(R.string.ss_mystify_shapes, v));
                preview.reload();
            }
        });

        final TextView trailLabel = (TextView) findViewById(R.id.trail_label);
        final SeekBar trailSeek = (SeekBar) findViewById(R.id.trail_seek);
        trailSeek.setMax(TRAIL_MAX - TRAIL_MIN);
        trailSeek.setProgress(prefs.getTrail() - TRAIL_MIN);
        trailLabel.setText(getString(R.string.ss_mystify_trail, prefs.getTrail()));
        trailSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = TRAIL_MIN + p; prefs.setTrail(v);
                trailLabel.setText(getString(R.string.ss_mystify_trail, v));
                preview.reload();
            }
        });

        final TextView fpsLabel = (TextView) findViewById(R.id.fps_label);
        final SeekBar fpsSeek = (SeekBar) findViewById(R.id.fps_seek);
        if (fpsLabel != null && fpsSeek != null) {
            fpsSeek.setMax(FPS_MAX - FPS_MIN);
            fpsSeek.setProgress(prefs.getFps() - FPS_MIN);
            fpsLabel.setText(getString(R.string.ss_mystify_fps, prefs.getFps()));
            fpsSeek.setOnSeekBarChangeListener(new SL() {
                @Override void onValue(int p) {
                    int v = FPS_MIN + p; prefs.setFps(v);
                    fpsLabel.setText(getString(R.string.ss_mystify_fps, v));
                    preview.reload();
                }
            });
        }
    }

    private void setupPalette() {
        final RadioGroup group = (RadioGroup) findViewById(R.id.palette_group);
        int p = prefs.getPalette();
        int id = R.id.palette_classic;
        if (p == 1) id = R.id.palette_terminal;
        else if (p == 2) id = R.id.palette_fire;
        else if (p == 3) id = R.id.palette_rainbow;
        group.check(id);
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup g, int c) {
                int val = 0;
                if (c == R.id.palette_terminal) val = 1;
                else if (c == R.id.palette_fire) val = 2;
                else if (c == R.id.palette_rainbow) val = 3;
                prefs.setPalette(val);
                preview.reload();
            }
        });
    }

    private void setupButtons() {
        findViewById(R.id.preview_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MystifySettingsActivity.this, MystifyPreviewActivity.class));
            }
        });
        findViewById(R.id.dream_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); }
                catch (ActivityNotFoundException e) {
                    Toast.makeText(MystifySettingsActivity.this, R.string.ss_dream_unavailable, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
