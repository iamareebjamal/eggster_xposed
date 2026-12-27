package Boffyz.xposed.EggsterReACTV.screensavers;

import android.service.dreams.DreamService;

public class MystifyDreamService extends DreamService {
    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setContentView(new MystifyView(this));
        Immersive.apply(getWindow());
    }
}
