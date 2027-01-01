package Boffyz.xposed.EggsterReACTV.screensavers;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

public class FlowerBoxPreviewActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FlowerBoxView view = new FlowerBoxView(this);
        view.setClickable(true);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        });
        setContentView(view);
        Immersive.apply(this);
    }
}
