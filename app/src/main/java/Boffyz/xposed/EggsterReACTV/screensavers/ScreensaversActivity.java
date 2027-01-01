package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import Boffyz.xposed.EggsterReACTV.ThemeManager;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import Boffyz.xposed.EggsterReACTV.Languages;
import Boffyz.xposed.EggsterReACTV.R;

/** The Screensavers page: a list of the screensavers; tap one to preview it and change its settings. */
public class ScreensaversActivity extends AppCompatActivity {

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            setContentView(R.layout.activity_screensaver_hub_material_you);
        } else {
            setContentView(R.layout.activity_screensaver_hub);
            Boffyz.xposed.EggsterReACTV.ThemeManager.styleIosGroupedHeaders(getWindow().getDecorView());
            ThemeManager.killIosRipples(getWindow().getDecorView());
            getWindow().getDecorView().post(new Runnable() { @Override public void run() { ThemeManager.killIosRipples(getWindow().getDecorView()); } });
            clearIosRipple();
        }

        final boolean materialYou = ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this));
        final Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (!materialYou) {
            ThemeManager.styleToolbar(toolbar);
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_title);
        }
        if (materialYou) {
            ThemeManager.styleToolbar(toolbar);
        }

        ThemeManager.styleRow(findViewById(R.id.hub_flying));
        ThemeManager.styleRow(findViewById(R.id.hub_maze));
        ThemeManager.styleRow(findViewById(R.id.hub_mystify));

        findViewById(R.id.hub_flying).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, FlyingSettingsActivity.class));
            }
        });

        findViewById(R.id.hub_flowerbox).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, FlowerBoxSettingsActivity.class));
            }
        });

        findViewById(R.id.hub_gears).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, GearsSettingsActivity.class));
            }
        });
        findViewById(R.id.hub_maze).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, MazeSettingsActivity.class));
            }
        });

        findViewById(R.id.hub_mystify).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, MystifySettingsActivity.class));
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }



private void clearIosRipple() {
        String id = Boffyz.xposed.EggsterReACTV.ThemeManager.getThemeId(this);
        boolean ios = Boffyz.xposed.EggsterReACTV.ThemeManager.IOS6.equals(id)
                || Boffyz.xposed.EggsterReACTV.ThemeManager.IOS7.equals(id)
                || Boffyz.xposed.EggsterReACTV.ThemeManager.IOS7_DARK.equals(id);
        if (!ios) return;
        View root = findViewById(android.R.id.content);
        clearRippleRecursive(root);
    }

    private static void clearRippleRecursive(View v) {
        if (v == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            v.setForeground(null);
        }
        android.graphics.drawable.Drawable bg = v.getBackground();
        if (bg instanceof android.graphics.drawable.RippleDrawable) {
            v.setBackground(null);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                clearRippleRecursive(g.getChildAt(i));
            }
        }
    }

}