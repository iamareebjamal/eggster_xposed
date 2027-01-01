package Boffyz.xposed.EggsterReACTV.screensavers;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.Random;

/** Draws the wall texture for the maze (a tile of bricks, so no picture files are needed). */
final class MazeTextures {

    private static final int SIZE = 64;

    private MazeTextures() {
    }

    /** A 64x64 wall of bricks in the chosen style (classic red brick, gray stone, blue tiles). */
    static Bitmap bricks(int style) {
        final int brick;
        final int mortar;
        switch (style) {
            case ScreensaverSettings.WALL_STONE:
                brick = 0xFF7A7F8C;
                mortar = 0xFF454850;
                break;
            case ScreensaverSettings.WALL_ICE:
                brick = 0xFF3B6CC0;
                mortar = 0xFFC8DCF0;
                break;
            default:
                brick = 0xFFA83C28;
                mortar = 0xFFC9BDA5;
                break;
        }
        final Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(mortar);
        final Paint paint = new Paint();
        final Random random = new Random(7L + style);
        final int rows = 4;
        final int rowHeight = SIZE / rows;
        final int brickWidth = SIZE / 2;
        for (int row = 0; row < rows; row++) {
            final int offset = (row % 2 == 0) ? 0 : brickWidth / 2; // every other row is shifted half a brick
            for (int x = -offset; x < SIZE; x += brickWidth) {
                paint.setColor(shade(brick, 0.88f + 0.24f * random.nextFloat()));
                canvas.drawRect(x + 1, row * rowHeight + 1, x + brickWidth - 1,
                        row * rowHeight + rowHeight - 1, paint);
            }
        }
        return bitmap;
    }

    private static int shade(int color, float factor) {
        return Color.rgb(Math.min(255, (int) (Color.red(color) * factor)),
                Math.min(255, (int) (Color.green(color) * factor)),
                Math.min(255, (int) (Color.blue(color) * factor)));
    }
}
