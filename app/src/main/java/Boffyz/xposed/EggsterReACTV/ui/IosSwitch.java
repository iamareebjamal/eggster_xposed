package Boffyz.xposed.EggsterReACTV.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;

import androidx.appcompat.widget.SwitchCompat;

public class IosSwitch extends SwitchCompat {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private float anim = 0f;
    private int mode = 1; // 0=iOS6 glossy, 1=iOS7 light flat, 2=iOS7 dark flat

    public IosSwitch(Context context) { super(context); init(context); }
    public IosSwitch(Context context, AttributeSet attrs) { super(context, attrs); init(context); }
    public IosSwitch(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr); init(context);
    }

    private void init(Context context) {
        String id = Boffyz.xposed.EggsterReACTV.ThemeManager.getThemeId(context);
        if (Boffyz.xposed.EggsterReACTV.ThemeManager.IOS6.equals(id)) mode = 0;
        else if (Boffyz.xposed.EggsterReACTV.ThemeManager.IOS7_DARK.equals(id)) mode = 2;
        else mode = 1;
        setClickable(true);
        setFocusable(true);
        setText(null);
        setBackground(null);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setFakeBoldText(true);
        try { setThumbDrawable(null); setTrackDrawable(null); } catch (Throwable ignored) {}
    }

    @Override
    public void setChecked(boolean checked) {
        super.setChecked(checked);
        invalidate();
    }

    @Override
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float d = getResources().getDisplayMetrics().density;
        int w = (int) (62 * d);
        int h = (int) (36 * d);
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float target = isChecked() ? 1f : 0f;
        if (Math.abs(anim - target) > 0.01f) {
            anim += (target - anim) * 0.22f;
            postInvalidateDelayed(16);
        } else {
            anim = target;
        }

        float w = getWidth();
        float h = getHeight();
        float d = getResources().getDisplayMetrics().density;

        float trackW = 56f * d;
        float trackH = 32f * d;
        float trackLeft = (w - trackW) / 2f;
        float trackTop = (h - trackH) / 2f;
        float trackRight = trackLeft + trackW;
        float trackBottom = trackTop + trackH;
        float trackRadius = trackH / 2f;

        trackRect.set(trackLeft, trackTop, trackRight, trackBottom);

        if (mode == 0) {
            int offTop = 0xFFF0F0F0, offBottom = 0xFFD0D0D0;
            int onTop = 0xFF6AA6DA, onBottom = 0xFF2B5A87;
            int top = lerpColor(offTop, onTop, anim);
            int bottom = lerpColor(offBottom, onBottom, anim);
            trackPaint.setShader(new LinearGradient(
                    trackLeft, trackTop, trackLeft, trackBottom,
                    top, bottom, Shader.TileMode.CLAMP));
        } else {
            trackPaint.setShader(null);
            if (mode == 1) {
                trackPaint.setColor(lerpColor(0xFFE5E5E5, 0xFF4CD964, anim));
            } else {
                trackPaint.setColor(lerpColor(0xFF3A3A3C, 0xFF4CD964, anim));
            }
        }
        canvas.drawRoundRect(trackRect, trackRadius, trackRadius, trackPaint);
        trackPaint.setShader(null);

        if (mode == 0) {
            outlinePaint.setStyle(Paint.Style.STROKE);
            outlinePaint.setStrokeWidth(1f * d);
            outlinePaint.setColor(0xFF808080);
            canvas.drawRoundRect(trackRect, trackRadius, trackRadius, outlinePaint);
        }

        if (mode == 0) {
            textPaint.setTextSize(12f * d);
            float baseline = trackTop + (trackH / 2f)
                    - ((textPaint.descent() + textPaint.ascent()) / 2f);
            if (anim > 0.02f) {
                textPaint.setTextAlign(Paint.Align.LEFT);
                textPaint.setColor(0xFFFFFFFF);
                textPaint.setAlpha((int) (255 * anim));
                canvas.drawText("ON", trackLeft + 4f * d, baseline, textPaint);
            }
            if (anim < 0.98f) {
                textPaint.setTextAlign(Paint.Align.RIGHT);
                textPaint.setColor(0xFF8E8E93);
                textPaint.setAlpha((int) (255 * (1f - anim)));
                canvas.drawText("OFF", trackRight - 4f * d, baseline, textPaint);
            }
        }

        float thumbD = 28f * d;
        float thumbMargin = (trackH - thumbD) / 2f;
        float thumbTravel = trackW - thumbD - 4f * d;
        float thumbLeft = trackLeft + 2f * d + anim * thumbTravel;
        float thumbTop = trackTop + thumbMargin;
        float thumbCx = thumbLeft + thumbD / 2f;
        float thumbCy = thumbTop + thumbD / 2f;

        if (mode == 0) {
            RadialGradient rg = new RadialGradient(
                    thumbCx, thumbCy - thumbD * 0.2f, thumbD * 0.9f,
                    0xFFFFFFFF, 0xFFD8D8D8, Shader.TileMode.CLAMP);
            thumbPaint.setShader(rg);
            canvas.drawCircle(thumbCx, thumbCy, thumbD / 2f, thumbPaint);
            thumbPaint.setShader(null);

            outlinePaint.setStyle(Paint.Style.STROKE);
            outlinePaint.setStrokeWidth(1f * d);
            outlinePaint.setColor(0xFF808080);
            canvas.drawCircle(thumbCx, thumbCy, thumbD / 2f, outlinePaint);

            shinePaint.setColor(0x80FFFFFF);
            shinePaint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(thumbCx, thumbCy - thumbD * 0.22f, thumbD * 0.32f, shinePaint);
        } else {
            thumbPaint.setShader(null);
            thumbPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(thumbCx, thumbCy, thumbD / 2f, thumbPaint);
        }
    }

    private int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
