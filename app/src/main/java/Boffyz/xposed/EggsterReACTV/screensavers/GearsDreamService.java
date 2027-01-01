package Boffyz.xposed.EggsterReACTV.screensavers;

import android.service.dreams.DreamService;

public class GearsDreamService extends DreamService {
    private GearsGLView view;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        view = new GearsGLView(this);
        setContentView(view);
        Immersive.apply(getWindow());
    }

    @Override public void onDreamingStarted() {
        super.onDreamingStarted();
        if (view != null) view.onResume();
    }

    @Override public void onDreamingStopped() {
        if (view != null) view.onPause();
        super.onDreamingStopped();
    }
}
