package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import Boffyz.xposed.EggsterReACTV.ThemeManager;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.Set;

import Boffyz.xposed.EggsterReACTV.R;

/** The 3D Maze page: choose the pictures, the speed, the size of the maze and the walls; preview it. */
public class MazeSettingsActivity extends AppCompatActivity {

    // The Screensavers pages show the language chosen in About (see Languages)
    private android.content.res.Resources localizedResources;

    @Override
    public android.content.res.Resources getResources() {
        if (getBaseContext() == null) {
            return super.getResources(); // still starting up
        }
        if (localizedResources == null) {
            localizedResources = Boffyz.xposed.EggsterReACTV.Languages.localize(super.getResources(), this);
        }
        return localizedResources;
    }

    private MazePrefs prefs;
    private MazeView preview;
    private TextView speedLabel;
    private TextView countLabel;
    private TextView picsizeLabel;
    private CheckBox customBox;
    private int lastCustomCount;

    /** A slider listener that only needs to know the new position. */
    private abstract static class SliderListener implements SeekBar.OnSeekBarChangeListener {
        abstract void onValue(int progress);

        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            onValue(progress);
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            setContentView(R.layout.activity_maze_settings_material_you);
        } else {
            setContentView(R.layout.activity_maze_settings);
            ThemeManager.killIosRipples(getWindow().getDecorView());
            getWindow().getDecorView().post(new Runnable() { @Override public void run() { ThemeManager.killIosRipples(getWindow().getDecorView()); } });
            findViewById(android.R.id.content).post(new Runnable() {
                @Override public void run() { ThemeManager.stripRipples(findViewById(android.R.id.content)); }
            });
        }
        prefs = new MazePrefs(this);

        final boolean materialYou = ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this));
        final Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (!materialYou) {
            ThemeManager.styleToolbar(toolbar);
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_maze_name);
        }
        if (materialYou) {
            ThemeManager.styleToolbar(toolbar);
        }

        preview = (MazeView) findViewById(R.id.maze_preview);
        speedLabel = (TextView) findViewById(R.id.maze_speed_label);
        countLabel = (TextView) findViewById(R.id.maze_count_label);
        picsizeLabel = (TextView) findViewById(R.id.maze_picsize_label);

        buildSetCheckboxes();
        setupSliders();
        setupGroups();
        setupButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // coming back from the "My pictures" page: refresh the count and the preview if it changed
        final int count = CustomPictures.count(this);
        if (count != lastCustomCount) {
            lastCustomCount = count;
            if (customBox != null) {
                customBox.setText(getString(R.string.ss_set_custom_count, count));
            }
            preview.reloadSprites();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void buildSetCheckboxes() {
        final LinearLayout container = (LinearLayout) findViewById(R.id.maze_sets_container);
        final Set<String> selected = prefs.getSets();
        for (final String setId : SpriteLibrary.SET_IDS) {
            if (SpriteLibrary.DOTS.equals(setId)) {
                continue; // plain dots make no sense as pictures in a maze
            }
            final CheckBox box = ThemeManager.createCheckBox(this);
            box.setText(SpriteLibrary.labelRes(setId));
            if (SpriteLibrary.CUSTOM.equals(setId)) {
                customBox = box;
                lastCustomCount = CustomPictures.count(this);
                box.setText(getString(R.string.ss_set_custom_count, lastCustomCount));
            }
            box.setChecked(selected.contains(setId));
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton button, boolean checked) {
                    final Set<String> sets = prefs.getSets();
                    if (checked) {
                        sets.add(setId);
                    } else {
                        sets.remove(setId);
                    }
                    prefs.setSets(sets);
                    preview.reloadSprites();
                }
            });
            container.addView(box);
        }
    }

    private void setupSliders() {
        final SeekBar speedSeek = (SeekBar) findViewById(R.id.maze_speed_seek);
        speedSeek.setMax(ScreensaverSettings.MAZE_SPEED_MAX - ScreensaverSettings.MAZE_SPEED_MIN);
        speedSeek.setProgress(prefs.getSpeed() - ScreensaverSettings.MAZE_SPEED_MIN);
        speedLabel.setText(getString(R.string.ss_maze_speed, prefs.getSpeed()));
        speedSeek.setOnSeekBarChangeListener(new SliderListener() {
            @Override
            void onValue(int progress) {
                final int value = ScreensaverSettings.MAZE_SPEED_MIN + progress;
                prefs.setSpeed(value);
                speedLabel.setText(getString(R.string.ss_maze_speed, value));
                preview.loadParams();
            }
        });

        final SeekBar countSeek = (SeekBar) findViewById(R.id.maze_count_seek);
        countSeek.setMax((ScreensaverSettings.MAZE_COUNT_MAX - ScreensaverSettings.MAZE_COUNT_MIN)
                / ScreensaverSettings.MAZE_COUNT_STEP);
        countSeek.setProgress((prefs.getCount() - ScreensaverSettings.MAZE_COUNT_MIN)
                / ScreensaverSettings.MAZE_COUNT_STEP);
        countLabel.setText(getString(R.string.ss_maze_count, prefs.getCount()));
        countSeek.setOnSeekBarChangeListener(new SliderListener() {
            @Override
            void onValue(int progress) {
                final int value = ScreensaverSettings.MAZE_COUNT_MIN
                        + progress * ScreensaverSettings.MAZE_COUNT_STEP;
                prefs.setCount(value);
                countLabel.setText(getString(R.string.ss_maze_count, value));
                preview.loadParams();
            }
        });

        final SeekBar picsizeSeek = (SeekBar) findViewById(R.id.maze_picsize_seek);
        picsizeSeek.setMax(ScreensaverSettings.SIZE_MAX - ScreensaverSettings.SIZE_MIN);
        picsizeSeek.setProgress(prefs.getPictureSize() - ScreensaverSettings.SIZE_MIN);
        picsizeLabel.setText(getString(R.string.ss_maze_picsize, prefs.getPictureSize()));
        picsizeSeek.setOnSeekBarChangeListener(new SliderListener() {
            @Override
            void onValue(int progress) {
                final int value = ScreensaverSettings.SIZE_MIN + progress;
                prefs.setPictureSize(value);
                picsizeLabel.setText(getString(R.string.ss_maze_picsize, value));
                preview.loadParams();
            }
        });
    }

    private void setupGroups() {
        final RadioGroup sizeGroup = (RadioGroup) findViewById(R.id.maze_size_group);
        switch (prefs.getMazeSize()) {
            case 1:
                sizeGroup.check(R.id.maze_size_small);
                break;
            case 3:
                sizeGroup.check(R.id.maze_size_large);
                break;
            default:
                sizeGroup.check(R.id.maze_size_medium);
                break;
        }
        sizeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.maze_size_small) {
                    prefs.setMazeSize(1);
                } else if (checkedId == R.id.maze_size_large) {
                    prefs.setMazeSize(3);
                } else {
                    prefs.setMazeSize(2);
                }
                preview.loadParams(); // builds a new maze of the new size
            }
        });

        final RadioGroup wallGroup = (RadioGroup) findViewById(R.id.maze_wall_group);
        switch (prefs.getWallStyle()) {
            case ScreensaverSettings.WALL_STONE:
                wallGroup.check(R.id.maze_wall_stone);
                break;
            case ScreensaverSettings.WALL_ICE:
                wallGroup.check(R.id.maze_wall_ice);
                break;
            default:
                wallGroup.check(R.id.maze_wall_brick);
                break;
        }
        wallGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.maze_wall_stone) {
                    prefs.setWallStyle(ScreensaverSettings.WALL_STONE);
                } else if (checkedId == R.id.maze_wall_ice) {
                    prefs.setWallStyle(ScreensaverSettings.WALL_ICE);
                } else {
                    prefs.setWallStyle(ScreensaverSettings.WALL_BRICK);
                }
                preview.loadParams();
            }
        });
    }

    private void setupButtons() {
        findViewById(R.id.maze_pictures_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MazeSettingsActivity.this, ScreensaverPicturesActivity.class));
            }
        });
        findViewById(R.id.maze_preview_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MazeSettingsActivity.this, MazePreviewActivity.class));
            }
        });
        findViewById(R.id.maze_dream_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDreamSettings();
            }
        });
    }

    private void openDreamSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, R.string.ss_dream_missing, Toast.LENGTH_LONG).show();
            }
        }
    }
}
