package Boffyz.xposed.EggsterReACTV.eggs.lp;

import Boffyz.xposed.EggsterReACTV.EggNav;
import android.content.Intent;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import Boffyz.xposed.EggsterReACTV.R;


public class LLandActivity extends Activity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.lland);
        LLand world = (LLand) findViewById(R.id.world);
        world.setScoreField((TextView) findViewById(R.id.score));
        world.setSplash(findViewById(R.id.welcome));
        Log.v(LLand.TAG, "focus: " + world.requestFocus());
    }

    // --- back navigation: see EggNav ---
    @Override
    public void onBackPressed() {
        EggNav.back(this);
    }

    @Override
    public void startActivity(Intent intent) {
        super.startActivity(EggNav.carry(this, intent));
    }
}