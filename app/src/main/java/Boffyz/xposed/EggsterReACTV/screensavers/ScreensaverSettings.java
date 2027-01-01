package Boffyz.xposed.EggsterReACTV.screensavers;

/**
 * The numbers behind the screensaver's settings sliders. Plain Java (no Android classes) so the
 * settings screen and the animation always agree, and so it is easy to test.
 */
final class ScreensaverSettings {

    static final int SPEED_MIN = 1;
    static final int SPEED_MAX = 30;
    static final int SPEED_DEFAULT = 5;

    static final int COUNT_MIN = 10;
    static final int COUNT_STEP = 5;
    static final int COUNT_MAX = 200;
    static final int COUNT_DEFAULT = 60;

    static final int SIZE_MIN = 1;
    static final int SIZE_MAX = 5;
    static final int SIZE_DEFAULT = 3;

    static final int ROT_MIN = 0;
    static final int ROT_MAX = 10;
    static final int ROT_DEFAULT = 5;

    /** Spin direction: each picture picks its own, or all clockwise, or all counter-clockwise. */
    static final int DIR_MIXED = 0;
    static final int DIR_CW = 1;
    static final int DIR_CCW = 2;

    /** The angle slider: 24 steps of 15 degrees (0 to 345). */
    static final int ANGLE_STEP = 15;
    static final int ANGLE_LEVELS = 24;

    // ---- 3D Maze
    static final int MAZE_SPEED_MIN = 1;
    static final int MAZE_SPEED_MAX = 20;
    static final int MAZE_SPEED_DEFAULT = 5;
    static final int MAZE_COUNT_MIN = 5;
    static final int MAZE_COUNT_STEP = 5;
    static final int MAZE_COUNT_MAX = 100;
    static final int MAZE_COUNT_DEFAULT = 20;
    /** Maze size: 1 = small, 2 = medium, 3 = large. */
    static final int MAZE_SIZE_DEFAULT = 2;
    static final int WALL_BRICK = 0;
    static final int WALL_STONE = 1;
    static final int WALL_ICE = 2;
    static final int WALL_STYLES = 3;

    private ScreensaverSettings() {
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** How fast the pictures fly, in "depth units" per second (a picture crosses depth 1.0 to 0.06). */
    static float depthSpeed(int speedLevel) {
        return 0.04f + 0.03f * clamp(speedLevel, SPEED_MIN, SPEED_MAX);
    }

    /** How big the pictures are, relative to the normal size. */
    static float sizeFactor(int sizeLevel) {
        switch (clamp(sizeLevel, SIZE_MIN, SIZE_MAX)) {
            case 1:
                return 0.6f;
            case 2:
                return 0.8f;
            case 3:
                return 1.0f;
            case 4:
                return 1.3f;
            default:
                return 1.7f;
        }
    }

    /** Multiplier for how fast pictures spin and tumble (0 = not at all, 2 = twice the normal speed). */
    static float rotationScale(int level) {
        return clamp(level, ROT_MIN, ROT_MAX) / 5f;
    }

    static float angleDegrees(int level) {
        return clamp(level, 0, ANGLE_LEVELS - 1) * ANGLE_STEP;
    }

    /** How fast the walk is, in blocks per second (a maze cell is two blocks across). */
    static double mazeWalkSpeed(int level) {
        return 0.8 + 0.25 * clamp(level, MAZE_SPEED_MIN, MAZE_SPEED_MAX);
    }

    /** How fast the view turns at corners, in radians per second. */
    static double mazeTurnSpeed(int level) {
        return 2.0 + 0.2 * clamp(level, MAZE_SPEED_MIN, MAZE_SPEED_MAX);
    }

    /** Number of cells along each side of the maze. */
    static int mazeCells(int sizeLevel) {
        switch (clamp(sizeLevel, 1, 3)) {
            case 1:
                return 9;
            case 2:
                return 13;
            default:
                return 19;
        }
    }

    static int clampCount(int count) {
        return clamp(count, COUNT_MIN, COUNT_MAX);
    }

    // ---- Mystify
    static final int MYSTIFY_SPEED_MIN = 1;
    static final int MYSTIFY_SPEED_MAX = 20;
    static final int MYSTIFY_SPEED_DEFAULT = 5;
    static final int MYSTIFY_SHAPES_MIN = 1;
    static final int MYSTIFY_SHAPES_MAX = 4;
    static final int MYSTIFY_SHAPES_DEFAULT = 2;
    static final int MYSTIFY_TRAIL_MIN = 4;
    static final int MYSTIFY_TRAIL_MAX = 30;
    static final int MYSTIFY_TRAIL_DEFAULT = 14;
    static final int MYSTIFY_FPS_MIN = 10;
    static final int MYSTIFY_FPS_MAX = 120;
    static final int MYSTIFY_FPS_DEFAULT = 60;
    static final int MYSTIFY_PALETTE_MIN = 0;
    static final int MYSTIFY_PALETTE_MAX = 3;
    static final int MYSTIFY_PALETTE_DEFAULT = 0;

    // ---- Flower Box
    static final int FLOWER_SPEED_MIN = 1;
    static final int FLOWER_SPEED_MAX = 10;
    static final int FLOWER_SPEED_DEFAULT = 3;
    static final int FLOWER_FPS_MIN = 10;
    static final int FLOWER_FPS_MAX = 120;
    static final int FLOWER_FPS_DEFAULT = 60;
    static final int FLOWER_BLOOM_MIN = 0;
    static final int FLOWER_BLOOM_MAX = 200;
    static final int FLOWER_BLOOM_DEFAULT = 70;
    static final int FLOWER_COLOR_MIN = 0;
    static final int FLOWER_COLOR_MAX = 20;
    static final int FLOWER_COLOR_DEFAULT = 5;
    static final int FLOWER_MORPH_MIN = 0;
    static final int FLOWER_MORPH_MAX = 20;
    static final int FLOWER_MORPH_DEFAULT = 5;
    static final int FLOWER_SIZE_MIN = 30;
    static final int FLOWER_SIZE_MAX = 100;
    static final int FLOWER_SIZE_DEFAULT = 70;


    // ---- Colored Gears (OpenGL)
    static final int GEARS_SPEED_MIN = 1;
    static final int GEARS_SPEED_MAX = 15;
    static final int GEARS_SPEED_DEFAULT = 5;
    static final int GEARS_FPS_MIN = 10;
    static final int GEARS_FPS_MAX = 120;
    static final int GEARS_FPS_DEFAULT = 30;
    static final int GEARS_SIZE_MIN = 50;
    static final int GEARS_SIZE_MAX = 100;
    static final int GEARS_SIZE_DEFAULT = 60;
    static final int GEARS_COLOR_MIN = 0;
    static final int GEARS_COLOR_MAX = 20;
    static final int GEARS_COLOR_DEFAULT = 0;

}
