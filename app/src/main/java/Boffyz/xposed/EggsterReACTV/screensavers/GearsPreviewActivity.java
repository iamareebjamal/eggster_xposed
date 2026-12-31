package Boffyz.xposed.EggsterReACTV.screensavers;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

public class GearsPreviewActivity extends Activity {
    private GearsGLView view;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        view = new GearsGLView(this);
        setContentView(view);
        Immersive.apply(this);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
    }

    @Override protected void onResume() { super.onResume(); if (view != null) view.onResume(); }
    @Override protected void onPause() { if (view != null) view.onPause(); super.onPause(); }
}
