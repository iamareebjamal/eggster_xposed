package Boffyz.xposed.EggsterReACTV.screensavers;

import android.animation.TimeAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The 3D Maze: a first-person walk through a brick maze, like the old Windows screensaver, with
 * pictures from the app standing in the corridors. It draws the walls one thin vertical strip at a
 * time (ray casting) and the pictures as flat cut-outs that walls can hide.
 */
public class MazeView extends View {

    private static final int SPRITE_PX = 256;
    /** Walls and pictures fade into the dark by this distance (in blocks). */
    private static final double MAX_VIEW = 12.0;
    private static final int SHADES = 16;
    /** The maze is rebuilt every few minutes so the walk doesn't repeat. */
    private static final double MAZE_LIFETIME_SECONDS = 240.0;

    private final Random random = new Random();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final Paint wallPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint spritePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint ceilingPaint = new Paint();
    private final Paint floorPaint = new Paint();
    private final LightingColorFilter[] shades = new LightingColorFilter[SHADES];
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final MazeModel.Hit hit = new MazeModel.Hit();
    private final double[] ray = new double[2];
    private final double[] proj = new double[2];

    private final int[] visibleIdx = new int[128];
    private final double[] visibleDepth = new double[128];
    private final double[] visibleX = new double[128];

    private MazeModel model;
    private Bitmap wallTexture;
    private List<Bitmap> bitmaps = Collections.emptyList();
    private double[] zbuf = new double[0];

    private int cols = 0;
    private int colW = 2;
    private float focal = 1f;

    private double walkSpeed;
    private double turnSpeed;
    private float itemScale = 0.5f;
    private int mazeSize = -1;
    private int wallStyle = -1;
    private int placedCount = -1;
    private int loadToken = 0;
    private double time = 0;
    private double age = 0;

    private TimeAnimator animator;

    public MazeView(Context context) {
        this(context, null);
    }

    public MazeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundColor(Color.BLACK);
        for (int i = 0; i < SHADES; i++) {
            final int v = 20 + i * 235 / (SHADES - 1);
            shades[i] = new LightingColorFilter(Color.rgb(v, v, v), 0);
        }
        loadParams();
        reloadSprites();
    }

    /** Re-reads speed, size, picture count and wall style from the saved settings. */
    public void loadParams() {
        final MazePrefs prefs = new MazePrefs(getContext());
        walkSpeed = ScreensaverSettings.mazeWalkSpeed(prefs.getSpeed());
        turnSpeed = ScreensaverSettings.mazeTurnSpeed(prefs.getSpeed());
        itemScale = 0.5f * ScreensaverSettings.sizeFactor(prefs.getPictureSize());
        final int size = prefs.getMazeSize();
        final int count = prefs.getCount();
        if (model == null || size != mazeSize) {
            mazeSize = size;
            rebuildMaze(count);
        } else if (count != placedCount) {
            model.placeItems(count);
            placedCount = count;
        }
        final int wall = prefs.getWallStyle();
        if (wall != wallStyle || wallTexture == null) {
            wallStyle = wall;
            wallTexture = MazeTextures.bricks(wall);
        }
        invalidate();
    }

    /** Re-reads which picture sets are switched on and loads them in the background. */
    public void reloadSprites() {
        final int token = ++loadToken;
        final Context app = getContext().getApplicationContext();
        final Set<String> sets = new MazePrefs(app).getSets();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<Bitmap> loaded = SpriteLibrary.load(app, sets, SPRITE_PX);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (token == loadToken) {
                            bitmaps = loaded;
                            invalidate();
                        }
                    }
                });
            }
        }, "maze-sprites").start();
    }

    private void rebuildMaze(int count) {
        final int cells = ScreensaverSettings.mazeCells(mazeSize);
        model = new MazeModel(cells, cells, random);
        model.placeItems(count);
        placedCount = count;
        age = 0;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        colW = Math.max(2, Math.round(w / 280f));
        cols = (w + colW - 1) / colW;
        zbuf = new double[cols];
        focal = w / (2f * (float) MazeModel.FOV);
        ceilingPaint.setShader(new LinearGradient(0, 0, 0, h / 2f, 0xFF10101C, 0xFF35354F,
                Shader.TileMode.CLAMP));
        floorPaint.setShader(new LinearGradient(0, h / 2f, 0, h, 0xFF1A130A, 0xFF5E4A33,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == View.VISIBLE) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    private void startAnimation() {
        if (animator != null) {
            return;
        }
        animator = new TimeAnimator();
        animator.setTimeListener(new TimeAnimator.TimeListener() {
            @Override
            public void onTimeUpdate(TimeAnimator animation, long totalTime, long deltaTime) {
                double dt = deltaTime / 1000.0;
                if (dt > 0.05) {
                    dt = 0.05; // don't jump after a pause
                }
                time += dt;
                age += dt;
                if (age > MAZE_LIFETIME_SECONDS) {
                    rebuildMaze(placedCount);
                }
                model.step(dt, walkSpeed, turnSpeed);
                invalidate();
            }
        });
        animator.start();
    }

    private void stopAnimation() {
        if (animator != null) {
            animator.setTimeListener(null);
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final MazeModel m = model;
        if (m == null || wallTexture == null || cols == 0) {
            return;
        }
        final int w = getWidth();
        final int h = getHeight();
        final float horizon = h / 2f;
        canvas.drawRect(0, 0, w, horizon, ceilingPaint);
        canvas.drawRect(0, horizon, w, h, floorPaint);

        final int texW = wallTexture.getWidth();
        final int texH = wallTexture.getHeight();
        for (int c = 0; c < cols; c++) {
            final double cameraX = 2.0 * (c + 0.5) / cols - 1.0;
            m.rayFor(cameraX, ray);
            m.castRay(ray[0], ray[1], hit);
            final double dist = Math.max(hit.dist, 0.08);
            zbuf[c] = dist;
            final float lineH = (float) (focal / dist);

            int tx = (int) (hit.wallX * texW);
            if (tx >= texW) {
                tx = texW - 1;
            }
            if ((hit.side == 0 && ray[0] > 0) || (hit.side == 1 && ray[1] < 0)) {
                tx = texW - 1 - tx; // keep the bricks from looking mirrored
            }
            double brightness = 1.0 - dist / MAX_VIEW;
            if (brightness < 0.1) {
                brightness = 0.1;
            }
            if (hit.side == 1) {
                brightness *= 0.72; // walls facing the other way are a little darker
            }
            wallPaint.setColorFilter(shades[(int) (brightness * (SHADES - 1))]);
            src.set(tx, 0, tx + 1, texH);
            dst.set(c * colW, horizon - lineH / 2f, (c + 1) * colW, horizon + lineH / 2f);
            canvas.drawBitmap(wallTexture, src, dst, wallPaint);
        }
        drawItems(canvas, m, horizon);
    }

    private void drawItems(Canvas canvas, MazeModel m, float horizon) {
        if (bitmaps.isEmpty() || m.itemCount == 0) {
            return;
        }
        int n = 0;
        for (int i = 0; i < m.itemCount && n < visibleIdx.length; i++) {
            if (!m.project(m.itemX[i], m.itemY[i], proj)) {
                continue;
            }
            final double depth = proj[1];
            if (depth > MAX_VIEW || depth < 0.25 || proj[0] < -0.6 || proj[0] > 1.6) {
                continue;
            }
            visibleIdx[n] = i;
            visibleDepth[n] = depth;
            visibleX[n] = proj[0];
            n++;
        }
        // far to near, so closer pictures are painted over farther ones
        for (int a = 1; a < n; a++) {
            final int idx = visibleIdx[a];
            final double depth = visibleDepth[a];
            final double x = visibleX[a];
            int b = a - 1;
            while (b >= 0 && visibleDepth[b] < depth) {
                visibleIdx[b + 1] = visibleIdx[b];
                visibleDepth[b + 1] = visibleDepth[b];
                visibleX[b + 1] = visibleX[b];
                b--;
            }
            visibleIdx[b + 1] = idx;
            visibleDepth[b + 1] = depth;
            visibleX[b + 1] = x;
        }

        final int w = getWidth();
        for (int k = 0; k < n; k++) {
            final int i = visibleIdx[k];
            final double depth = visibleDepth[k];
            final Bitmap bitmap = bitmaps.get(m.itemSeed[i] % bitmaps.size());
            final float size = (float) (focal / depth * itemScale);
            final float scale = size / Math.max(bitmap.getWidth(), bitmap.getHeight());
            final float sw = bitmap.getWidth() * scale;
            final float sh = bitmap.getHeight() * scale;
            final float bob = (float) (Math.sin(time * 2.0 + (m.itemSeed[i] % 100)) * 0.04 * size);
            final float cx = (float) (visibleX[k] * w);
            final float cy = horizon + (float) (focal / depth * 0.06) + bob;
            final float left = cx - sw / 2f;
            final float top = cy - sh / 2f;

            double fade = (MAX_VIEW - depth) / 4.0;
            fade = fade < 0 ? 0 : (fade > 1 ? 1 : fade);
            spritePaint.setAlpha((int) (255 * fade));

            final int c0 = Math.max(0, (int) Math.floor(left / colW));
            final int c1 = Math.min(cols - 1, (int) Math.floor((left + sw) / colW));
            int runStart = -1;
            for (int c = c0; c <= c1 + 1; c++) {
                final boolean visible = c <= c1 && zbuf[c] > depth; // not hidden behind a wall
                if (visible && runStart < 0) {
                    runStart = c;
                } else if (!visible && runStart >= 0) {
                    drawRun(canvas, bitmap, runStart, c - 1, left, top, sw, sh);
                    runStart = -1;
                }
            }
        }
    }

    /** Draws the part of a picture covering columns a..b (consecutive columns that no wall hides). */
    private void drawRun(Canvas canvas, Bitmap bitmap, int a, int b, float left, float top,
                         float sw, float sh) {
        final float dl = Math.max(a * colW, left);
        final float dr = Math.min((b + 1) * colW, left + sw);
        if (dr <= dl) {
            return;
        }
        final int bw = bitmap.getWidth();
        final int sl = Math.max(0, Math.min(bw - 1, (int) ((dl - left) / sw * bw)));
        final int sr = Math.max(sl + 1, Math.min(bw, (int) ((dr - left) / sw * bw)));
        src.set(sl, 0, sr, bitmap.getHeight());
        dst.set(dl, top, dr, top + sh);
        canvas.drawBitmap(bitmap, src, dst, spritePaint);
    }
}
