package Boffyz.xposed.EggsterReACTV.screensavers;

import android.service.dreams.DreamService;

public class FlowerBoxDreamService extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setContentView(new FlowerBoxView(this));
        Immersive.apply(getWindow());
    }
}
