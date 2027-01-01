/*
*  Jelly Bean Game
*  Copyright (C) 2013  George Piskas
*
*  This program is free software; you can redistribute it and/or modify
*  it under the terms of the GNU General Public License as published by
*  the Free Software Foundation; either version 2 of the License, or
*  (at your option) any later version.
*
*  This program is distributed in the hope that it will be useful,
*  but WITHOUT ANY WARRANTY; without even the implied warranty of
*  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
*  GNU General Public License for more details.
*
*  You should have received a copy of the GNU General Public License along
*  with this program; if not, write to the Free Software Foundation, Inc.,
*  51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA.
*
*  Contact: geopiskas@gmail.com
*/

package Boffyz.xposed.EggsterReACTV.eggs.lineage.custom;

import Boffyz.xposed.EggsterReACTV.EggNav;
import android.content.Intent;


import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import Boffyz.xposed.EggsterReACTV.R;
import android.animation.TimeAnimator;

import java.util.Random;

public class CustomBeanBag extends Activity {
    final static boolean DEBUG = false;
    private Board mBoard;

    @Override
    public void onStart() {
        super.onStart();

        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        );
        mBoard = new Board(this, null);
        setContentView(mBoard);
    }

    @Override
    public void onPause() {
        super.onPause();
        mBoard.stopAnimation();
    }

    @Override
    public void onResume() {
        super.onResume();
        mBoard.startAnimation();
    }

    public static class Board extends FrameLayout {
        static Random sRNG = new Random();
        static int NUM_BEANS = 40;
        static float MIN_SCALE = 0.2f;
        static float MAX_SCALE = 1f;
        static float LUCKY = 0.001f;
        static int MAX_RADIUS = (int) (576 * MAX_SCALE);
        static int BEANS[] = {
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
                R.drawable.splash,
        };
        static int COLORS[] = {
                0xFF00CC00,
                0xFFCC0000,
                0xFF0000CC,
                0xFFFFFF00,
                0xFFFF8000,
                0xFF00CCFF,
                0xFFFF0080,
                0xFF8000FF,
                0xFFFF8080,
                0xFF8080FF,
                0xFFB0C0D0,
                0xFFDDDDDD,
                0xFF333333,
        };
        TimeAnimator mAnim;
        private int boardWidth;
        private int boardHeight;

        public Board(Context context, AttributeSet as) {
            super(context, as);

            setSystemUiVisibility(View.SYSTEM_UI_FLAG_LOW_PROFILE);

            setWillNotDraw(!DEBUG);
        }

        static float lerp(float a, float b, float f) {
            return (b - a) * f + a;
        }

        static float randfrange(float a, float b) {
            return lerp(a, b, sRNG.nextFloat());
        }

        static int randsign() {
            return sRNG.nextBoolean() ? 1 : -1;
        }

        static boolean flip() {
            return sRNG.nextBoolean();
        }

        static float mag(float x, float y) {
            return (float) Math.sqrt(x * x + y * y);
        }

        static float clamp(float x, float a, float b) {
            return ((x < a) ? a : ((x > b) ? b : x));
        }

        static float dot(float x1, float y1, float x2, float y2) {
            return x1 * x2 + y1 + y2;
        }

        static <E> E pick(E[] array) {
            if (array.length == 0) return null;
            return array[sRNG.nextInt(array.length)];
        }

        static int pickInt(int[] array) {
            if (array.length == 0) return 0;
            return array[sRNG.nextInt(array.length)];
        }

        private void reset() {
//            android.util.Log.d("Nyandroid", "board reset");
            removeAllViews();

            final ViewGroup.LayoutParams wrap = new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);

            for (int i = 0; i < NUM_BEANS; i++) {
                Bean nv = new Bean(getContext(), null);
                addView(nv, wrap);
                nv.z = ((float) i / NUM_BEANS);
                nv.z *= nv.z;
                nv.reset();
                nv.x = (randfrange(0, boardWidth));
                nv.y = (randfrange(0, boardHeight));
            }

            if (mAnim != null) {
                mAnim.cancel();
            }
            mAnim = new TimeAnimator();
            mAnim.setTimeListener(new TimeAnimator.TimeListener() {
                private long lastPrint = 0;

                public void onTimeUpdate(TimeAnimator animation, long totalTime, long deltaTime) {
                    if (DEBUG && totalTime - lastPrint > 5000) {
                        lastPrint = totalTime;
                        for (int i = 0; i < getChildCount(); i++) {
                            android.util.Log.d("CustomBeanBag", "bean " + i + ": " + getChildAt(i));
                        }
                    }

                    for (int i = 0; i < getChildCount(); i++) {
                        View v = getChildAt(i);
                        if (!(v instanceof Bean)) continue;
                        Bean nv = (Bean) v;
                        nv.update(deltaTime / 1000f);

                        for (int j = i + 1; j < getChildCount(); j++) {
                            View v2 = getChildAt(j);
                            if (!(v2 instanceof Bean)) continue;
                            Bean nv2 = (Bean) v2;
                            final float overlap = nv.overlap(nv2);
                        }

                        nv.setRotation(nv.a);
                        nv.setX(nv.x - nv.getPivotX());
                        nv.setY(nv.y - nv.getPivotY());

                        if (nv.x < -MAX_RADIUS
                                || nv.x > boardWidth + MAX_RADIUS
                                || nv.y < -MAX_RADIUS
                                || nv.y > boardHeight + MAX_RADIUS) {
                            nv.reset();
                        }
                    }

                    if (DEBUG) invalidate();
                }
            });
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            boardWidth = w;
            boardHeight = h;
//            android.util.Log.d("Nyandroid", "resized: " + w + "x" + h);
        }

        public void startAnimation() {
            stopAnimation();
            if (mAnim == null) {
                post(new Runnable() {
                    public void run() {
                        reset();
                        startAnimation();
                    }
                });
            } else {
                mAnim.start();
            }
        }

        public void stopAnimation() {
            if (mAnim != null) mAnim.cancel();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            stopAnimation();
        }

        @Override
        public boolean isOpaque() {
            return false;
        }

        @Override
        public void onDraw(Canvas c) {
            if (DEBUG) {
                //android.util.Log.d("CustomBeanBag", "onDraw");
                Paint pt = new Paint();
                pt.setAntiAlias(true);
                pt.setStyle(Paint.Style.STROKE);
                pt.setColor(0xFFFF0000);
                pt.setStrokeWidth(4.0f);
                c.drawRect(0, 0, getWidth(), getHeight(), pt);
                pt.setColor(0xFFFFCC00);
                pt.setStrokeWidth(1.0f);
                for (int i = 0; i < getChildCount(); i++) {
                    Bean b = (Bean) getChildAt(i);
                    final float a = (360 - b.a) / 180f * 3.14159f;
                    final float tx = b.getTranslationX();
                    final float ty = b.getTranslationY();
                    c.drawCircle(b.x, b.y, b.r, pt);
                    c.drawCircle(tx, ty, 4, pt);
                    c.drawLine(b.x, b.y, (float) (b.x + b.r * Math.sin(a)), (float) (b.y + b.r * Math.cos(a)), pt);
                }
            }
        }

        public class Bean extends ImageView {
            public static final float VMAX = 1000.0f;
            public static final float VMIN = 100.0f;

            public float x, y, a;

            public float va;
            public float vx, vy;

            public float r;

            public float z;

            public int h, w;

            public boolean grabbed;
            public float grabx, graby;
            public long grabtime;
            private float grabx_offset, graby_offset;

            public Bean(Context context, AttributeSet as) {
                super(context, as);
                // One plain hardware layer for the lifetime of the bean. The tint is applied as an
                // ImageView colour filter in pickBean(), so reset() no longer tears down and
                // rebuilds a GPU layer every time a bean flies off screen.
                setLayerType(View.LAYER_TYPE_HARDWARE, null);
            }

            public String toString() {
                return String.format("<bean (%.1f, %.1f) (%d x %d)>",
                        getX(), getY(), getWidth(), getHeight());
            }

            private void pickBean() {
                int beanId = pickInt(BEANS);
                if (randfrange(0, 1) <= LUCKY) {
                    beanId = R.drawable.jandycane;
                }
                BitmapDrawable bean = (BitmapDrawable) getContext().getResources().getDrawable(beanId);
                Bitmap beanBits = bean.getBitmap();
                h = beanBits.getHeight();
                w = beanBits.getWidth();

                if (DEBUG) {
                    bean.setAlpha(0x80);
                }
                this.setImageDrawable(bean);

                if (beanId == R.drawable.jandycane) {
                    setColorFilter(null);
                } else {
                    final int color = pickInt(COLORS);
                    ColorMatrix CM = new ColorMatrix();
                    float[] M = CM.getArray();
                    // we assume the color information is in the red channel
                    /* R */
                    M[0] = (float) ((color & 0x00FF0000) >> 16) / 0xFF;
                    /* G */
                    M[5] = (float) ((color & 0x0000FF00) >> 8) / 0xFF;
                    /* B */
                    M[10] = (float) ((color & 0x000000FF)) / 0xFF;
                    setColorFilter(new ColorMatrixColorFilter(M));
                }
            }

            public void reset() {
                pickBean();

                final float scale = lerp(MIN_SCALE, MAX_SCALE, z);
                setScaleX(scale);
                setScaleY(scale);

                r = 0.3f * Math.max(h, w) * scale;

                a = (randfrange(0, 360));
                va = randfrange(-30, 30);

                vx = randfrange(-40, 40) * z;
                vy = randfrange(-40, 40) * z;
                final float boardh = boardHeight;
                final float boardw = boardWidth;
                //android.util.Log.d("CustomBeanBag", "reset: w="+w+" h="+h);
                if (flip()) {
                    x = (vx < 0 ? boardw + 2 * r : -r * 4f);
                    y = (randfrange(0, boardh - 3 * r) * 0.5f + ((vy < 0) ? boardh * 0.5f : 0));
                } else {
                    y = (vy < 0 ? boardh + 2 * r : -r * 4f);
                    x = (randfrange(0, boardw - 3 * r) * 0.5f + ((vx < 0) ? boardw * 0.5f : 0));
                }
            }

            public void update(float dt) {
                if (dt <= 0f) return;
                if (grabbed) {
//                    final float interval = (SystemClock.uptimeMillis() - grabtime) / 1000f;
                    vx = (vx * 0.75f) + ((grabx - x) / dt) * 0.25f;
                    x = grabx;
                    vy = (vy * 0.75f) + ((graby - y) / dt) * 0.25f;
                    ;
                    y = graby;
                } else {
                    x = (x + vx * dt);
                    y = (y + vy * dt);
                    a = (a + va * dt);
                }
            }

            public float overlap(Bean other) {
                final float dx = (x - other.x);
                final float dy = (y - other.y);
                return mag(dx, dy) - r - other.r;
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        grabbed = true;
                        grabx_offset = e.getRawX() - x;
                        graby_offset = e.getRawY() - y;
                        va = 0;
                        // fall
                    case MotionEvent.ACTION_MOVE:
                        grabx = e.getRawX() - grabx_offset;
                        graby = e.getRawY() - graby_offset;
                        grabtime = e.getEventTime();
                        break;
                    case MotionEvent.ACTION_CANCEL:
                    case MotionEvent.ACTION_UP:
                        grabbed = false;
                        float a = randsign() * clamp(mag(vx, vy) * 0.33f, 0, 1080f);
                        va = randfrange(a * 0.5f, a);
                        break;
                }
                return true;
            }
        }
    }

    // --- back navigation: see EggNav ---
    @Override
    public void onBackPressed() {
        EggNav.back(this);
    }

    @Override
    public void startActivity(Intent intent) {
        super.startActivity(EggNav.carry(this, intent));
    }
}