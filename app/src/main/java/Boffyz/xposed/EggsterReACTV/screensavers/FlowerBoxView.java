package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

public class FlowerBoxView extends View {
    private static final int SUBDIV = 6;
    private static final int N = SUBDIV + 1;
    private static final int PER_FACE = N * N;
    private static final int VCOUNT = 6 * PER_FACE;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[] hsv = new float[3];

    private final float[] sx = new float[VCOUNT];
    private final float[] sy = new float[VCOUNT];
    private final float[] sz = new float[VCOUNT];
    private final float[] faceDepth = new float[6];
    private final int[] faceOrder = {0, 1, 2, 3, 4, 5};

    private int speed = 4;
    private int morphSpeed = 5;
    private int fps = 24;
    private int frameMs = 41;
    private float bloom = 0.7f;
    private float sizeScale = 1f;
    private float colorSpeed = 5f;

    private float density = 1f;
    private float time = 0f;
    private long lastTime = 0;
    private long lastDraw = 0;

    private float boxX = 0f;
    private float boxY = 0f;
    private float velX = 0f;
    private float velY = 0f;
    private boolean posInit = false;

    public FlowerBoxView(Context c) { this(c, null); }
    public FlowerBoxView(Context c, AttributeSet a) {
        super(c, a);
        density = c.getResources().getDisplayMetrics().density;
        setBackgroundColor(Color.BLACK);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, 1f * density));
        edge.setColor(0x55000000);
        reload();
    }

    public void reload() {
        FlowerBoxPrefs p = new FlowerBoxPrefs(getContext());
        speed = p.getSpeed();
        fps = p.getFps();
        frameMs = Math.max(8, 1000 / Math.max(1, fps));
        bloom = p.getBloom() / 100f;
        sizeScale = p.getSize() / 100f;
        colorSpeed = p.getColorSpeed();
        morphSpeed = p.getMorphSpeed();
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        posInit = false;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) { postInvalidateDelayed(frameMs); return; }

        long now = SystemClock.uptimeMillis();
        if (lastDraw != 0 && now - lastDraw < frameMs) {
            postInvalidateDelayed(frameMs - (now - lastDraw));
            return;
        }
        lastDraw = now;

        float dt = lastTime == 0 ? 0.016f : (now - lastTime) / 1000f;
        lastTime = now;
        if (dt > 0.1f) dt = 0.1f;

        // ----- bounce movement (original Windows 98 behaviour) -----
        if (!posInit) {
            boxX = w / 2f;
            boxY = h / 2f;
            double ang = Math.random() * Math.PI * 2.0;
            velX = (float) Math.cos(ang);
            velY = (float) Math.sin(ang);
            posInit = true;
        }
        float curSpeed = (55f + speed * 30f) * density;
        float mag = (float) Math.sqrt(velX * velX + velY * velY);
        if (mag < 0.001f) { velX = 1f; velY = 0f; mag = 1f; }
        velX = velX / mag * curSpeed;
        velY = velY / mag * curSpeed;
        boxX += velX * dt;
        boxY += velY * dt;

        float bounceR = Math.min(w, h) * 0.22f * sizeScale;
        if (boxX - bounceR < 0) { boxX = bounceR; velX = Math.abs(velX); }
        if (boxX + bounceR > w) { boxX = w - bounceR; velX = -Math.abs(velX); }
        if (boxY - bounceR < 0) { boxY = bounceR; velY = Math.abs(velY); }
        if (boxY + bounceR > h) { boxY = h - bounceR; velY = -Math.abs(velY); }

        float ox = boxX, oy = boxY;

        time += dt * (0.35f + speed * 0.12f);
        float rotY = time * 0.7f;
        float rotX = 0.45f + 0.30f * (float) Math.sin(time * 0.55f);
        float cy = (float) Math.cos(rotY), syr = (float) Math.sin(rotY);
        float cx = (float) Math.cos(rotX), sxr = (float) Math.sin(rotX);

        float focal = Math.min(w, h) * 0.44f * sizeScale;
        float camDist = 4.2f;

        for (int f = 0; f < 6; f++) {
            float nfx, nfy, nfz;
            switch (f) {
                case 0: nfx = 0; nfy = 0; nfz = 1; break;
                case 1: nfx = 0; nfy = 0; nfz = -1; break;
                case 2: nfx = 1; nfy = 0; nfz = 0; break;
                case 3: nfx = -1; nfy = 0; nfz = 0; break;
                case 4: nfx = 0; nfy = 1; nfz = 0; break;
                default: nfx = 0; nfy = -1; nfz = 0; break;
            }
            for (int i = 0; i < N; i++) {
                float u = -1f + 2f * i / (N - 1);
                for (int j = 0; j < N; j++) {
                    float v = -1f + 2f * j / (N - 1);
                    float x, y, z;
                    switch (f) {
                        case 0: x = u; y = v; z = 1f; break;
                        case 1: x = -u; y = v; z = -1f; break;
                        case 2: x = 1f; y = u; z = v; break;
                        case 3: x = -1f; y = u; z = v; break;
                        case 4: x = u; y = 1f; z = v; break;
                        default: x = u; y = -1f; z = v; break;
                    }
                    float len = (float) Math.sqrt(x * x + y * y + z * z);
                    float nx = x / len, ny = y / len, nz = z / len;
                    float edgeFactor = Math.max(Math.abs(u), Math.abs(v));
                    float petal = 1f - edgeFactor;
                    float morphDisp;
                    if (morphSpeed <= 0) {
                        morphDisp = 0.95f * petal - 0.55f * edgeFactor;
                    } else {
                        float shapeRate = morphSpeed * 0.08f;
                        float shapeT = time * shapeRate;
                        int idx = (int) shapeT & 3;
                        float frac = shapeT - (int) shapeT;
                        int nextIdx = (idx + 1) & 3;
                        float blend = 0.5f - 0.5f * (float) Math.cos(frac * Math.PI);
                        float cur = shapeDisp(idx, u, v, edgeFactor, petal);
                        float nxt = shapeDisp(nextIdx, u, v, edgeFactor, petal);
                        morphDisp = cur * (1f - blend) + nxt * blend;
                    }
                    float r = len + bloom * morphDisp;
                    if (r < 0.25f) r = 0.25f;
                    float px = nx * r, py = ny * r, pz = nz * r;

                    float rx = px * cy + pz * syr;
                    float rz = -px * syr + pz * cy;
                    float ry = py * cx - rz * sxr;
                    float rz2 = py * sxr + rz * cx;

                    float persp = focal / Math.max(0.4f, camDist - rz2);
                    int idx = f * PER_FACE + i * N + j;
                    sx[idx] = ox + rx * persp;
                    sy[idx] = oy - ry * persp;
                    sz[idx] = rz2;
                }
            }
            int mid = (N / 2) * N + (N / 2);
            faceDepth[f] = sz[f * PER_FACE + mid];
        }

        for (int a = 0; a < 6; a++) faceOrder[a] = a;
        for (int a = 1; a < 6; a++) {
            int key = faceOrder[a]; float kd = faceDepth[key]; int b = a - 1;
            while (b >= 0 && faceDepth[faceOrder[b]] > kd) {
                faceOrder[b + 1] = faceOrder[b]; b--;
            }
            faceOrder[b + 1] = key;
        }

        for (int oi = 0; oi < 6; oi++) {
            int f = faceOrder[oi];
            float nfx, nfy, nfz;
            switch (f) {
                case 0: nfx = 0; nfy = 0; nfz = 1; break;
                case 1: nfx = 0; nfy = 0; nfz = -1; break;
                case 2: nfx = 1; nfy = 0; nfz = 0; break;
                case 3: nfx = -1; nfy = 0; nfz = 0; break;
                case 4: nfx = 0; nfy = 1; nfz = 0; break;
                default: nfx = 0; nfy = -1; nfz = 0; break;
            }
            float rnx = nfx * cy + nfz * syr;
            float rnz = -nfx * syr + nfz * cy;
            float rny = nfy * cx - rnz * sxr;
            float rnz2 = nfy * sxr + rnz * cx;
            float dot = rnx * 0.35f + rny * 0.55f + rnz2 * 0.75f;
            float shade = 0.45f + 0.55f * Math.max(0f, dot);
            float val = Math.min(1f, 0.35f + 0.65f * shade);

            for (int i = 0; i < N - 1; i++) {
                for (int j = 0; j < N - 1; j++) {
                    int a0 = f * PER_FACE + i * N + j;
                    int a1 = f * PER_FACE + (i + 1) * N + j;
                    int a2 = f * PER_FACE + (i + 1) * N + j + 1;
                    int a3 = f * PER_FACE + i * N + j + 1;

                    float hue = (time * 36f * colorSpeed + f * 42f + (((i + j) & 1) * 22f)) % 360f;
                    if (hue < 0) hue += 360f;
                    hsv[0] = hue; hsv[1] = 0.82f; hsv[2] = val;
                    fill.setColor(Color.HSVToColor(hsv));

                    path.reset();
                    path.moveTo(sx[a0], sy[a0]);
                    path.lineTo(sx[a1], sy[a1]);
                    path.lineTo(sx[a2], sy[a2]);
                    path.lineTo(sx[a3], sy[a3]);
                    path.close();
                    canvas.drawPath(path, fill);
                    canvas.drawPath(path, edge);
                }
            }
        }
        postInvalidateDelayed(frameMs);
    }

    private static float shapeDisp(int idx, float u, float v, float edge, float petal) {
        switch (idx) {
            case 0: return 0.95f * petal - 0.55f * edge;                    // star / dome
            case 1: return 0.65f;                                           // puffy / sphere-like
            case 2: return 0f;                                              // cube (flat)
            case 3: return (float)(Math.cos(2 * Math.PI * u) * Math.cos(2 * Math.PI * v)) * 0.75f;  // 4-lobe flower
            default: return 0f;
        }
    }

}
