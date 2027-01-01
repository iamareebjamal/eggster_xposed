package Boffyz.xposed.EggsterReACTV.screensavers;

import android.service.dreams.DreamService;

/** Lets the 3D Maze be chosen as the phone's screensaver (Settings > Display > Screen saver). */
public class MazeDreamService extends DreamService {

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false); // a touch wakes the phone up
        setFullscreen(true);
        setContentView(new MazeView(this));
    }
}
