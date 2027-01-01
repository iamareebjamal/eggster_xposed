package Boffyz.xposed.EggsterReACTV.eggs.lineage.custom;

import Boffyz.xposed.EggsterReACTV.EggNav;
import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.eggs.lineage.squid.Ocquarium;

import android.animation.TimeAnimator;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.MotionEvent;
import android.view.MotionEvent.PointerCoords;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

public class CustomLineageActivity extends Activity {
    private FrameLayout mLayout;
    private TimeAnimator mAnim;
    private PBackground mBG;
    private long mTouchHeld = 0;
    private int mTapCount;
    private static final int BASE_SCALE = 50;
    private static final long LONG_PRESS_TIMEOUT = ViewConfiguration.getLongPressTimeout();

    private class PBackground extends Drawable {
        private float mRadius, mX, mY, mDP;
        private int[] mPalette;
        private int mDarkest;
        private float mOffset;
        private final Bitmap mLogoBitmap;
        private final Paint mLogoPaint = new Paint();
        private final Paint mPaint = new Paint();

        public PBackground(Context context) {
            randomizePalette();
            Drawable logo = context.getResources().getDrawable(
                    R.drawable.custom_lineage_icon, context.getTheme());
            int w = Math.max(1, logo.getIntrinsicWidth());
            int h = Math.max(1, logo.getIntrinsicHeight());
            int max = 540;
            float scale = Math.min((float) max / w, (float) max / h);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap tmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(tmp);
            logo.setBounds(0, 0, bw, bh);
            logo.draw(c);
            mLogoBitmap = tmp;
            mLogoPaint.setFilterBitmap(true);
        }

        public void setRadius(float r) { this.mRadius = Math.max(48 * mDP, r); }
        public void setPosition(float x, float y) { this.mX = x; this.mY = y; }
        public void setOffset(float o) { this.mOffset = o; }

        public float lum(int rgb) {
            return ((Color.red(rgb) * 299f) + (Color.green(rgb) * 587f) + (Color.blue(rgb) * 114f)) / 1000f;
        }

        public void randomizePalette() {
            final int slots = 2 + (int)(Math.random() * 2);
            float[] color = new float[] { (float) Math.random() * 360f, 1f, 1f };
            mPalette = new int[slots];
            mDarkest = 0;
            for (int i = 0; i < slots; i++) {
                mPalette[i] = Color.HSVToColor(color);
                color[0] += 360f / slots;
                if (lum(mPalette[i]) < lum(mPalette[mDarkest])) mDarkest = i;
            }
        }

        @Override
        public void draw(Canvas canvas) {
            if (mDP == 0) mDP = getResources().getDisplayMetrics().density;
            final float width = canvas.getWidth();
            final float height = canvas.getHeight();
            if (mRadius == 0) {
                setPosition(width / 2, height / 2);
                setRadius(width / 7);
            }
            final float inner_w = mRadius * 0.667f;
            final Paint paint = mPaint;
            paint.reset();
            paint.setStrokeCap(Paint.Cap.BUTT);
            canvas.translate(mX, mY);
            float w = Math.max(canvas.getWidth(), canvas.getHeight()) * 1.414f;
            paint.setStyle(Paint.Style.FILL);
            int i = 0;
            final float maxDist = (float) Math.hypot(Math.max(mX, width - mX),
                    Math.max(mY, height - mY));
            while (w > mRadius * 1.55 + inner_w * 1.55) {
                final float step = inner_w * (1.1f + (float) Math.sin((i / 20f + mOffset) * 3.14159f));
                final float nextW = w - step;
                if (nextW / 2 < maxDist) {
                    paint.setColor(0xFF000000 | mPalette[i % mPalette.length]);
                    canvas.drawOval(-w / 2, -w / 2, w / 2, w / 2, paint);
                }
                w = nextW;
                i++;
            }
            paint.setColor(0xFF000000 | mPalette[(mDarkest + 1) % mPalette.length]);
            canvas.drawOval(-mRadius, -mRadius, mRadius, mRadius, paint);

            if (mLogoBitmap != null) {
                canvas.save();
                float target = mRadius * 3.5f;
                float scale = target / Math.max(1,
                        Math.max(mLogoBitmap.getWidth(), mLogoBitmap.getHeight()));
                float bw = mLogoBitmap.getWidth();
                float bh = mLogoBitmap.getHeight();
                canvas.translate(-bw * scale / 2f, -bh * scale / 2f);
                canvas.scale(scale, scale);

                Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                outlinePaint.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
                Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                fillPaint.setColorFilter(new PorterDuffColorFilter(mPalette[mDarkest], PorterDuff.Mode.SRC_IN));

                float o = Math.max(1f, bw / 48f);
                for (float dx = -o; dx <= o; dx += o) {
                    for (float dy = -o; dy <= o; dy += o) {
                        if (dx == 0 && dy == 0) continue;
                        canvas.drawBitmap(mLogoBitmap, dx, dy, outlinePaint);
                    }
                }
                canvas.drawBitmap(mLogoBitmap, 0, 0, fillPaint);
                canvas.restore();
            }

            checkLongPressTimeout();
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter colorFilter) {}
        @Override public int getOpacity() { return 0; }
    }

    private void checkLongPressTimeout() {
        if (mTouchHeld > 0) {
            long held = System.currentTimeMillis() - mTouchHeld;
            if (held >= LONG_PRESS_TIMEOUT) {
                mTouchHeld = 0;
                mTapCount = 0;
                mLayout.post(() -> {
                    try {
                        startActivity(new Intent(CustomLineageActivity.this, CustomBeanBag.class));
                        finish();
                    } catch (ActivityNotFoundException ex) {
                        Log.e("CustomLineageActivity", "No more eggs.", ex);
                    }
                });
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mLayout = new FrameLayout(this);
        setContentView(mLayout);
        mBG = new PBackground(CustomLineageActivity.this);
        mLayout.setBackground(mBG);

        mLayout.setOnTouchListener(new View.OnTouchListener() {
            final PointerCoords pc0 = new PointerCoords();
            final PointerCoords pc1 = new PointerCoords();

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getPointerCount() > 1 && mTouchHeld > 0) mTouchHeld = 0;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        mBG.randomizePalette();
                        if (mTapCount < 5) mTapCount++;
                        mTouchHeld = System.currentTimeMillis();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (event.getPointerCount() > 1) {
                            event.getPointerCoords(0, pc0);
                            event.getPointerCoords(1, pc1);
                            mBG.setRadius((float) Math.hypot(pc0.x - pc1.x, pc0.y - pc1.y) / 2f);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        mTouchHeld = 0;
                        break;
                }
                return true;
            }
        });
    }

    @Override public void onStart() {
        super.onStart();
        mBG.randomizePalette();
        mAnim = new TimeAnimator();
        mAnim.setTimeListener((animation, totalTime, deltaTime) -> {
            mBG.setOffset((float) totalTime / 60000f);
            mBG.invalidateSelf();
        });
        mAnim.start();
    }

    @Override public void onStop() {
        if (mAnim != null) { mAnim.cancel(); mAnim = null; }
        super.onStop();
    }

    @Override public void onBackPressed() { EggNav.back(this); }

    @Override public void startActivity(Intent intent) {
        super.startActivity(EggNav.carry(this, intent));
    }
}
