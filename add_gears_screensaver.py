import os, re, sys, glob, math
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
SC = os.path.join(JAVA, "screensavers")
RES = "app/src/main/res"

def write_res(rel, text):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, "w", encoding="utf-8").write(text)
    print("wrote", rel)

def write_java(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(text)
    print("wrote", os.path.basename(path))

# ---------- 1. ScreensaverSettings: GEARS constants ----------
p = os.path.join(SC, "ScreensaverSettings.java")
s = open(p, encoding="utf-8").read()
if "GEARS_SPEED_MIN" not in s:
    add = r'''
    // ---- Colored Gears (OpenGL)
    static final int GEARS_SPEED_MIN = 1;
    static final int GEARS_SPEED_MAX = 20;
    static final int GEARS_SPEED_DEFAULT = 5;
    static final int GEARS_FPS_MIN = 10;
    static final int GEARS_FPS_MAX = 60;
    static final int GEARS_FPS_DEFAULT = 30;
    static final int GEARS_SIZE_MIN = 50;
    static final int GEARS_SIZE_MAX = 150;
    static final int GEARS_SIZE_DEFAULT = 100;
    static final int GEARS_COLOR_MIN = 0;
    static final int GEARS_COLOR_MAX = 10;
    static final int GEARS_COLOR_DEFAULT = 0;
'''
    idx = s.rstrip().rfind("}")
    s = s[:idx] + add + "\n" + s[idx:]
    open(p, "w", encoding="utf-8").write(s)
    print("ScreensaverSettings: GEARS constants added")
else:
    print("ScreensaverSettings: GEARS already present")

# ---------- 2. GearsPrefs.java ----------
write_java(os.path.join(SC, "GearsPrefs.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class GearsPrefs {
    private static final String FILE = "gears_prefs";
    private final SharedPreferences prefs;

    public GearsPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.GEARS_SPEED_DEFAULT),
                ScreensaverSettings.GEARS_SPEED_MIN, ScreensaverSettings.GEARS_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_SPEED_MIN, ScreensaverSettings.GEARS_SPEED_MAX)).apply();
    }

    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.GEARS_FPS_DEFAULT),
                ScreensaverSettings.GEARS_FPS_MIN, ScreensaverSettings.GEARS_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_FPS_MIN, ScreensaverSettings.GEARS_FPS_MAX)).apply();
    }

    public int getSize() {
        return ScreensaverSettings.clamp(prefs.getInt("size", ScreensaverSettings.GEARS_SIZE_DEFAULT),
                ScreensaverSettings.GEARS_SIZE_MIN, ScreensaverSettings.GEARS_SIZE_MAX);
    }
    public void setSize(int v) {
        prefs.edit().putInt("size", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_SIZE_MIN, ScreensaverSettings.GEARS_SIZE_MAX)).apply();
    }

    public int getColorSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("color_speed", ScreensaverSettings.GEARS_COLOR_DEFAULT),
                ScreensaverSettings.GEARS_COLOR_MIN, ScreensaverSettings.GEARS_COLOR_MAX);
    }
    public void setColorSpeed(int v) {
        prefs.edit().putInt("color_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.GEARS_COLOR_MIN, ScreensaverSettings.GEARS_COLOR_MAX)).apply();
    }
}
''')

# ---------- 3. GearsGLView.java (GLSurfaceView + Renderer + mesh builder) ----------
write_java(os.path.join(SC, "GearsGLView.java"), r'''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.graphics.Color;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.SystemClock;
import android.util.AttributeSet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** OpenGL ES 2.0 "Colored Gears" screensaver view. */
public class GearsGLView extends GLSurfaceView {
    private final GearsRenderer renderer;

    public GearsGLView(Context context) { this(context, null); }

    public GearsGLView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setEGLContextClientVersion(2);
        renderer = new GearsRenderer(context.getApplicationContext());
        setRenderer(renderer);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
    }

    public void reload() { renderer.reload(); }

    public static class GearsRenderer implements GLSurfaceView.Renderer {
        private final Context ctx;
        private int program;
        private int aPos, aNor, uMVP, uMV, uColor, uLight;

        private final float[] proj = new float[16];
        private final float[] view = new float[16];
        private final float[] model = new float[16];
        private final float[] mv = new float[16];
        private final float[] mvp = new float[16];
        private final float[] hsv = new float[3];

        private static class Gear {
            FloatBuffer buf;
            int count;
            float x, y;
            float ratio;
            float phase;
            float r, g, b;
            float baseHue;
        }

        private Gear[] gears;
        private float angle = 0f;
        private float orbit = 0f;
        private float timeSec = 0f;
        private long lastFrameMs = 0;
        private long lastDrawMs = 0;
        private int surfaceW = 1, surfaceH = 1;

        private volatile int speed = 5, fps = 30, size = 100, colorSpeed = 0;
        private volatile int frameMs = 33;

        public GearsRenderer(Context context) {
            ctx = context;
            reload();
        }

        public void reload() {
            GearsPrefs p = new GearsPrefs(ctx);
            speed = p.getSpeed();
            fps = p.getFps();
            size = p.getSize();
            colorSpeed = p.getColorSpeed();
            frameMs = Math.max(8, 1000 / Math.max(1, fps));
        }

        @Override
        public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            buildProgram();
            buildGears();
            GLES20.glClearColor(0f, 0f, 0f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            lastFrameMs = 0;
            lastDrawMs = 0;
        }

        @Override
        public void onSurfaceChanged(GL10 gl, int width, int height) {
            surfaceW = Math.max(1, width);
            surfaceH = Math.max(1, height);
            GLES20.glViewport(0, 0, surfaceW, surfaceH);
            Matrix.perspectiveM(proj, 0, 45f, (float) surfaceW / surfaceH, 0.1f, 200f);
        }

        private static int compile(int type, String src) {
            int sh = GLES20.glCreateShader(type);
            GLES20.glShaderSource(sh, src);
            GLES20.glCompileShader(sh);
            return sh;
        }

        private void buildProgram() {
            String vs = "attribute vec3 aPos;\n" +
                    "attribute vec3 aNor;\n" +
                    "uniform mat4 uMVP;\n" +
                    "uniform mat4 uMV;\n" +
                    "varying vec3 vNor;\n" +
                    "void main() {\n" +
                    "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
                    "  vNor = mat3(uMV) * aNor;\n" +
                    "}";
            String fs = "precision mediump float;\n" +
                    "varying vec3 vNor;\n" +
                    "uniform vec3 uColor;\n" +
                    "uniform vec3 uLight;\n" +
                    "void main() {\n" +
                    "  float d = max(dot(normalize(vNor), uLight), 0.0);\n" +
                    "  vec3 c = uColor * (0.35 + 0.75 * d);\n" +
                    "  gl_FragColor = vec4(c, 1.0);\n" +
                    "}";
            int vsh = compile(GLES20.GL_VERTEX_SHADER, vs);
            int fsh = compile(GLES20.GL_FRAGMENT_SHADER, fs);
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vsh);
            GLES20.glAttachShader(program, fsh);
            GLES20.glLinkProgram(program);
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aNor = GLES20.glGetAttribLocation(program, "aNor");
            uMVP = GLES20.glGetUniformLocation(program, "uMVP");
            uMV = GLES20.glGetUniformLocation(program, "uMV");
            uColor = GLES20.glGetUniformLocation(program, "uColor");
            uLight = GLES20.glGetUniformLocation(program, "uLight");
        }

        private void buildGears() {
            gears = new Gear[3];
            // center gear: 10 teeth
            gears[0] = makeGear(10, 0f, 0f, 1f, 0f,
                    new float[]{0.88f, 0.31f, 0.29f}, 5f);
            // left gear: 8 teeth, 150° from center
            float phi1 = (float) Math.toRadians(150);
            float d1 = 4.5f;
            gears[1] = makeGear(8,
                    (float) Math.cos(phi1) * d1, (float) Math.sin(phi1) * d1,
                    -10f / 8f,
                    phi1 + (float) Math.PI - (float) Math.PI / 8f,
                    new float[]{0.25f, 0.64f, 0.30f}, 125f);
            // right gear: 12 teeth, -30° from center
            float phi2 = (float) Math.toRadians(-30);
            float d2 = 5.5f;
            gears[2] = makeGear(12,
                    (float) Math.cos(phi2) * d2, (float) Math.sin(phi2) * d2,
                    -10f / 12f,
                    phi2 + (float) Math.PI - (float) Math.PI / 12f,
                    new float[]{0.25f, 0.48f, 0.83f}, 220f);
        }

        private Gear makeGear(int teeth, float x, float y, float ratio, float phase,
                              float[] rgb, float baseHue) {
            float module = 0.5f;
            float tipR = module * (teeth + 2) / 2f;
            float rootR = module * (teeth - 2.5f) / 2f;
            FloatBuffer buf = buildGearMesh(teeth, tipR, rootR, 0.9f);
            Gear g = new Gear();
            g.buf = buf;
            g.count = buf.limit() / 6;
            g.x = x; g.y = y;
            g.ratio = ratio;
            g.phase = phase;
            g.r = rgb[0]; g.g = rgb[1]; g.b = rgb[2];
            g.baseHue = baseHue;
            return g;
        }

        static class FloatBuilder {
            float[] data = new float[2048];
            int size = 0;
            void add(float x, float y, float z, float nx, float ny, float nz) {
                if (size + 6 > data.length) data = Arrays.copyOf(data, data.length * 2);
                data[size++] = x; data[size++] = y; data[size++] = z;
                data[size++] = nx; data[size++] = ny; data[size++] = nz;
            }
            FloatBuffer toBuffer() {
                FloatBuffer b = ByteBuffer.allocateDirect(size * 4)
                        .order(ByteOrder.nativeOrder()).asFloatBuffer();
                b.put(data, 0, size);
                b.position(0);
                return b;
            }
            int vertexCount() { return size / 6; }
        }

        private static FloatBuffer buildGearMesh(int teeth, float tipR, float rootR, float thickness) {
            int n = teeth * 4;
            float[] px = new float[n];
            float[] py = new float[n];
            float step = (float) (Math.PI * 2.0 / teeth);
            for (int k = 0; k < teeth; k++) {
                float base = k * step;
                float[] angs = {
                        base - 0.30f * step,
                        base - 0.18f * step,
                        base + 0.18f * step,
                        base + 0.30f * step
                };
                float[] rs = { rootR, tipR, tipR, rootR };
                for (int j = 0; j < 4; j++) {
                    int idx = k * 4 + j;
                    px[idx] = (float) (Math.cos(angs[j]) * rs[j]);
                    py[idx] = (float) (Math.sin(angs[j]) * rs[j]);
                }
            }

            FloatBuilder fb = new FloatBuilder();
            float hz = thickness / 2f;

            // top cap (+Z)
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                fb.add(0f, 0f, hz, 0f, 0f, 1f);
                fb.add(px[i], py[i], hz, 0f, 0f, 1f);
                fb.add(px[j], py[j], hz, 0f, 0f, 1f);
            }
            // bottom cap (-Z)
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                fb.add(0f, 0f, -hz, 0f, 0f, -1f);
                fb.add(px[j], py[j], -hz, 0f, 0f, -1f);
                fb.add(px[i], py[i], -hz, 0f, 0f, -1f);
            }
            // side walls
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float dx = px[j] - px[i];
                float dy = py[j] - py[i];
                float len = (float) Math.hypot(dx, dy);
                if (len < 1e-5f) len = 1e-5f;
                float nx = dy / len;
                float ny = -dx / len;
                fb.add(px[i], py[i], hz, nx, ny, 0f);
                fb.add(px[j], py[j], hz, nx, ny, 0f);
                fb.add(px[j], py[j], -hz, nx, ny, 0f);

                fb.add(px[i], py[i], hz, nx, ny, 0f);
                fb.add(px[j], py[j], -hz, nx, ny, 0f);
                fb.add(px[i], py[i], -hz, nx, ny, 0f);
            }

            // hub cylinder
            int segs = 14;
            float hubR = rootR * 0.42f;
            float hubHalf = thickness * 0.85f;
            float[] hx = new float[segs];
            float[] hy = new float[segs];
            for (int i = 0; i < segs; i++) {
                float a = (float) (Math.PI * 2.0 * i / segs);
                hx[i] = (float) (Math.cos(a) * hubR);
                hy[i] = (float) (Math.sin(a) * hubR);
            }
            for (int i = 0; i < segs; i++) {
                int j = (i + 1) % segs;
                fb.add(0f, 0f, hubHalf, 0f, 0f, 1f);
                fb.add(hx[i], hy[i], hubHalf, 0f, 0f, 1f);
                fb.add(hx[j], hy[j], hubHalf, 0f, 0f, 1f);

                fb.add(0f, 0f, -hubHalf, 0f, 0f, -1f);
                fb.add(hx[j], hy[j], -hubHalf, 0f, 0f, -1f);
                fb.add(hx[i], hy[i], -hubHalf, 0f, 0f, -1f);

                float dx = hx[j] - hx[i];
                float dy = hy[j] - hy[i];
                float len = (float) Math.hypot(dx, dy);
                if (len < 1e-5f) len = 1e-5f;
                float nx = dy / len;
                float ny = -dx / len;
                fb.add(hx[i], hy[i], hubHalf, nx, ny, 0f);
                fb.add(hx[j], hy[j], hubHalf, nx, ny, 0f);
                fb.add(hx[j], hy[j], -hubHalf, nx, ny, 0f);

                fb.add(hx[i], hy[i], hubHalf, nx, ny, 0f);
                fb.add(hx[j], hy[j], -hubHalf, nx, ny, 0f);
                fb.add(hx[i], hy[i], -hubHalf, nx, ny, 0f);
            }

            return fb.toBuffer();
        }

        @Override
        public void onDrawFrame(GL10 gl) {
            long now = SystemClock.uptimeMillis();
            if (lastDrawMs != 0 && now - lastDrawMs < frameMs) {
                return;
            }
            lastDrawMs = now;
            if (lastFrameMs == 0) lastFrameMs = now;
            float dt = (now - lastFrameMs) / 1000f;
            lastFrameMs = now;
            if (dt > 0.1f) dt = 0.1f;
            if (dt <= 0f) dt = 0.016f;
            timeSec += dt;

            float angleRate = 0.4f + speed * 0.25f;
            angle += angleRate * dt;
            orbit += (0.15f + speed * 0.06f) * dt;

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);

            float sizeScale = size / 100f;
            float dist = 15.5f / Math.max(0.3f, sizeScale);
            float ex = (float) Math.sin(orbit) * dist;
            float ez = (float) Math.cos(orbit) * dist;
            float ey = 2.2f * dist / 15.5f;
            Matrix.setLookAtM(view, 0, ex, ey, ez, 0f, 0f, 0f, 0f, 1f, 0f);

            GLES20.glUniform3f(uLight, 0.35f, 0.55f, 0.76f);

            for (Gear gear : gears) {
                float rot = angle * gear.ratio + gear.phase;
                Matrix.setIdentityM(model, 0);
                Matrix.translateM(model, 0, gear.x, gear.y, 0f);
                Matrix.rotateM(model, 0, (float) Math.toDegrees(rot), 0f, 0f, 1f);
                Matrix.multiplyMM(mv, 0, view, 0, model, 0);
                Matrix.multiplyMM(mvp, 0, proj, 0, mv, 0);

                GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
                GLES20.glUniformMatrix4fv(uMV, 1, false, mv, 0);

                float r = gear.r, g = gear.g, b = gear.b;
                if (colorSpeed > 0) {
                    hsv[0] = (gear.baseHue + timeSec * colorSpeed * 40f) % 360f;
                    hsv[1] = 0.72f;
                    hsv[2] = 0.92f;
                    int c = Color.HSVToColor(hsv);
                    r = Color.red(c) / 255f;
                    g = Color.green(c) / 255f;
                    b = Color.blue(c) / 255f;
                }
                GLES20.glUniform3f(uColor, r, g, b);

                gear.buf.position(0);
                GLES20.glEnableVertexAttribArray(aPos);
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, gear.buf);

                gear.buf.position(3);
                GLES20.glEnableVertexAttribArray(aNor);
                GLES20.glVertexAttribPointer(aNor, 3, GLES20.GL_FLOAT, false, 24, gear.buf);

                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, gear.count);
            }
        }
    }
}
''')

# ---------- 4. Preview activity ----------
write_java(os.path.join(SC, "GearsPreviewActivity.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

public class GearsPreviewActivity extends Activity {
    private GearsGLView view;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        view = new GearsGLView(this);
        setContentView(view);
        Immersive.apply(this);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
    }

    @Override protected void onResume() { super.onResume(); if (view != null) view.onResume(); }
    @Override protected void onPause() { if (view != null) view.onPause(); super.onPause(); }
}
''')

# ---------- 5. Dream service ----------
write_java(os.path.join(SC, "GearsDreamService.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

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
''')

# ---------- 6. Settings activity ----------
write_java(os.path.join(SC, "GearsSettingsActivity.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.ThemeManager;

public class GearsSettingsActivity extends AppCompatActivity {
    private static final int SPEED_MIN = ScreensaverSettings.GEARS_SPEED_MIN, SPEED_MAX = ScreensaverSettings.GEARS_SPEED_MAX;
    private static final int FPS_MIN = ScreensaverSettings.GEARS_FPS_MIN, FPS_MAX = ScreensaverSettings.GEARS_FPS_MAX;
    private static final int SIZE_MIN = ScreensaverSettings.GEARS_SIZE_MIN, SIZE_MAX = ScreensaverSettings.GEARS_SIZE_MAX;
    private static final int COLOR_MIN = ScreensaverSettings.GEARS_COLOR_MIN, COLOR_MAX = ScreensaverSettings.GEARS_COLOR_MAX;

    private GearsPrefs prefs;
    private GearsGLView preview;

    private abstract static class SL implements SeekBar.OnSeekBarChangeListener {
        abstract void onValue(int p);
        @Override public void onProgressChanged(SeekBar s, int p, boolean u) { onValue(p); }
        @Override public void onStartTrackingTouch(SeekBar s) {}
        @Override public void onStopTrackingTouch(SeekBar s) {}
    }

    @Override
    protected void onCreate(Bundle b) {
        ThemeManager.apply(this);
        super.onCreate(b);
        setContentView(R.layout.activity_gears);
        prefs = new GearsPrefs(this);
        Toolbar tb = (Toolbar) findViewById(R.id.toolbar);
        setSupportActionBar(tb);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.ss_gears_name);
        }
        preview = (GearsGLView) findViewById(R.id.preview);
        setupSliders();
        setupButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (preview != null) { preview.onResume(); preview.reload(); }
    }

    @Override
    protected void onPause() {
        if (preview != null) preview.onPause();
        super.onPause();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }

    private void setupSliders() {
        final TextView speedLabel = (TextView) findViewById(R.id.speed_label);
        final SeekBar speedSeek = (SeekBar) findViewById(R.id.speed_seek);
        speedSeek.setMax(SPEED_MAX - SPEED_MIN);
        speedSeek.setProgress(prefs.getSpeed() - SPEED_MIN);
        speedLabel.setText(getString(R.string.ss_gears_speed, prefs.getSpeed()));
        speedSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SPEED_MIN + p; prefs.setSpeed(v);
                speedLabel.setText(getString(R.string.ss_gears_speed, v));
                preview.reload();
            }
        });

        final TextView fpsLabel = (TextView) findViewById(R.id.fps_label);
        final SeekBar fpsSeek = (SeekBar) findViewById(R.id.fps_seek);
        fpsSeek.setMax(FPS_MAX - FPS_MIN);
        fpsSeek.setProgress(prefs.getFps() - FPS_MIN);
        fpsLabel.setText(getString(R.string.ss_gears_fps, prefs.getFps()));
        fpsSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = FPS_MIN + p; prefs.setFps(v);
                fpsLabel.setText(getString(R.string.ss_gears_fps, v));
                preview.reload();
            }
        });

        final TextView sizeLabel = (TextView) findViewById(R.id.size_label);
        final SeekBar sizeSeek = (SeekBar) findViewById(R.id.size_seek);
        sizeSeek.setMax(SIZE_MAX - SIZE_MIN);
        sizeSeek.setProgress(prefs.getSize() - SIZE_MIN);
        sizeLabel.setText(getString(R.string.ss_gears_size, prefs.getSize()));
        sizeSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = SIZE_MIN + p; prefs.setSize(v);
                sizeLabel.setText(getString(R.string.ss_gears_size, v));
                preview.reload();
            }
        });

        final TextView colorLabel = (TextView) findViewById(R.id.color_label);
        final SeekBar colorSeek = (SeekBar) findViewById(R.id.color_seek);
        colorSeek.setMax(COLOR_MAX - COLOR_MIN);
        colorSeek.setProgress(prefs.getColorSpeed() - COLOR_MIN);
        colorLabel.setText(getString(R.string.ss_gears_color, prefs.getColorSpeed()));
        colorSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = COLOR_MIN + p; prefs.setColorSpeed(v);
                colorLabel.setText(getString(R.string.ss_gears_color, v));
                preview.reload();
            }
        });
    }

    private void setupButtons() {
        findViewById(R.id.preview_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(GearsSettingsActivity.this, GearsPreviewActivity.class));
            }
        });
        findViewById(R.id.dream_button).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); }
                catch (ActivityNotFoundException e) {
                    Toast.makeText(GearsSettingsActivity.this, R.string.ss_dream_unavailable, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
''')

# ---------- 7. Layout activity_gears.xml ----------
write_res("layout/activity_gears.xml", '''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="?attr/colorPrimary"
        android:theme="@style/AppTheme.AppBarOverlay"
        app:popupTheme="@style/AppTheme.PopupOverlay"/>

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:fillViewport="true">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="16dp">

            <Boffyz.xposed.EggsterReACTV.screensavers.GearsGLView
                android:id="@+id/preview"
                android:layout_width="match_parent"
                android:layout_height="220dp"/>

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                android:text="@string/ss_gears_name"
                android:textSize="18sp"
                android:textStyle="bold"/>

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="4dp"
                android:text="@string/ss_gears_desc"
                android:textSize="14sp"/>

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="20dp"
                android:text="@string/ss_settings_header"
                android:textColor="@color/colorAccent"
                android:textSize="15sp"
                android:textStyle="bold"/>

            <TextView android:id="@+id/speed_label" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:textSize="14sp"/>
            <SeekBar android:id="@+id/speed_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>

            <TextView android:id="@+id/fps_label" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:textSize="14sp"/>
            <SeekBar android:id="@+id/fps_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>

            <TextView android:id="@+id/size_label" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:textSize="14sp"/>
            <SeekBar android:id="@+id/size_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>

            <TextView android:id="@+id/color_label" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:textSize="14sp"/>
            <SeekBar android:id="@+id/color_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>

            <Button android:id="@+id/preview_button" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="20dp" android:text="@string/ss_preview_button"/>
            <Button android:id="@+id/dream_button" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="@string/ss_dream_button"/>

            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:text="@string/ss_dream_hint" android:textSize="12sp"/>

            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="24dp" android:layout_marginBottom="8dp" android:gravity="center" android:text="@string/ss_more_soon" android:textSize="13sp"/>
        </LinearLayout>
    </ScrollView>
</LinearLayout>
''')

write_res("xml/gears_dream.xml", '''<?xml version="1.0" encoding="utf-8"?>
<dream xmlns:android="http://schemas.android.com/apk/res/android" />
''')

# ---------- 8. Icon: gear vector ----------
teeth = 8
cx = cy = 12.0
rootR, tipR = 6.2, 9.8
step = 2 * math.pi / teeth
pts = []
for k in range(teeth):
    base = k * step
    for ang, r in [(base - 0.30 * step, rootR), (base - 0.18 * step, tipR),
                   (base + 0.18 * step, tipR), (base + 0.30 * step, rootR)]:
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
poly = "M" + " L".join("%.2f,%.2f" % p for p in pts) + " Z"
hole = "M9,12 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0 Z"
write_res("drawable/ic_gears.xml", '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFA726" android:fillType="evenOdd"
        android:pathData="%s %s"/>
</vector>
''' % (poly, hole))

# ---------- 9. Hub layout: add gears row after flowerbox ----------
p = os.path.join(RES, "layout/activity_screensaver_hub.xml")
s = open(p, encoding="utf-8").read()
if 'android:id="@+id/hub_gears"' not in s:
    row = '''
        <RelativeLayout
                android:id="@+id/hub_gears"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="8dp"
                android:clickable="true"
                android:foreground="?attr/selectableItemBackground"
                android:padding="14dp">

            <ImageView
                    android:id="@+id/hub_gears_image"
                    android:layout_width="56dp"
                    android:layout_height="56dp"
                    android:contentDescription="@string/ss_gears_name"
                    android:scaleType="fitCenter"
                    android:src="@drawable/ic_gears"/>

            <LinearLayout
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_centerVertical="true"
                    android:layout_toEndOf="@+id/hub_gears_image"
                    android:layout_toRightOf="@+id/hub_gears_image"
                    android:orientation="vertical"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="@string/ss_gears_name"
                        android:textSize="17sp"
                        android:textStyle="bold"/>

                <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="@string/ss_gears_summary"
                        android:textSize="13sp"/>
            </LinearLayout>
        </RelativeLayout>
'''
    m = re.search(r'(<RelativeLayout\s+android:id="@\+id/hub_flowerbox"[\s\S]*?</RelativeLayout>)', s)
    if not m:
        print("ERROR: hub_flowerbox row not found"); sys.exit(1)
    s = s[:m.end()] + row + s[m.end():]
    open(p, "w", encoding="utf-8").write(s)
    print("hub layout: hub_gears row added")
else:
    print("hub layout: hub_gears already present")

# ---------- 10. ScreensaversActivity: click binding + ripple rows ----------
p = os.path.join(SC, "ScreensaversActivity.java")
s = open(p, encoding="utf-8").read()
if "GearsSettingsActivity" not in s:
    idx = s.find("findViewById(R.id.hub_flowerbox)")
    inserted = False
    if idx != -1:
        so = s.find("setOnClickListener", idx)
        brace = s.find("{", so)
        depth = 0
        i = brace
        while i < len(s):
            if s[i] == "{": depth += 1
            elif s[i] == "}":
                depth -= 1
                if depth == 0: break
            i += 1
        semi = s.find(");", i)
        if semi != -1:
            pos = semi + 2
            listener = '''

        findViewById(R.id.hub_gears).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(ScreensaversActivity.this, GearsSettingsActivity.class));
            }
        });'''
            s = s[:pos] + listener + s[pos:]
            inserted = True
            print("ScreensaversActivity: hub_gears click added")
    if not inserted:
        print("ERROR: could not insert hub_gears click"); sys.exit(1)
    open(p, "w", encoding="utf-8").write(s)
else:
    print("ScreensaversActivity: GearsSettingsActivity already wired")

# ripple rows array — add hub_gears if missing
s = open(p, encoding="utf-8").read()
if "R.id.hub_gears" in s and re.search(r'int\[\]\s*rows\s*=\s*\{[^}]*hub_flowerbox\s*\}', s):
    s = re.sub(r'(int\[\]\s*rows\s*=\s*\{[^}]*R\.id\.hub_flowerbox)(\s*\})',
               r'\1, R.id.hub_gears\2', s, count=1)
    open(p, "w", encoding="utf-8").write(s)
    print("ScreensaversActivity: hub_gears added to ripple rows array")

if s.count("{") != s.count("}"):
    print("IMBALANCED ScreensaversActivity", s.count("{"), s.count("}")); sys.exit(1)

# ---------- 11. Manifest ----------
p = "app/src/main/AndroidManifest.xml"
s = open(p, encoding="utf-8").read()
if "GearsDreamService" not in s:
    block = '''
        <activity
                android:name=".screensavers.GearsSettingsActivity"
                android:exported="false"
                android:label="@string/ss_gears_name"
                android:theme="@style/AppTheme.NoActionBar" />

        <activity
                android:name=".screensavers.GearsPreviewActivity"
                android:exported="false"
                android:configChanges="orientation|screenSize|keyboardHidden"
                android:theme="@android:style/Theme.DeviceDefault.NoActionBar.Fullscreen" />

        <service
                android:name=".screensavers.GearsDreamService"
                android:exported="true"
                android:icon="@drawable/ic_gears"
                android:label="@string/ss_gears_name"
                android:permission="android.permission.BIND_DREAM_SERVICE">
            <intent-filter>
                <action android:name="android.service.dreams.DreamService"/>
                <category android:name="android.intent.category.DEFAULT"/>
            </intent-filter>
            <meta-data android:name="android.service.dream" android:resource="@xml/gears_dream"/>
        </service>
'''
    if "    </application>" not in s:
        print("ERROR: </application> not found"); sys.exit(1)
    s = s.replace("    </application>", block + "    </application>", 1)
    open(p, "w", encoding="utf-8").write(s)
    print("manifest: Gears entries added")
else:
    print("manifest: Gears already present")

# ---------- 12. Strings ----------
p = os.path.join(RES, "values/screensaver_strings.xml")
s = open(p, encoding="utf-8").read()
if 'name="ss_gears_name"' not in s:
    add = '''    <string name="ss_gears_name">Colored Gears</string>
    <string name="ss_gears_summary">Interlocking 3D gears in classic colours (OpenGL)</string>
    <string name="ss_gears_desc">An OpenGL ES recreation of the classic "Gears" demo: three interlocking 3D gears in red, green and blue, slowly orbiting.</string>
    <string name="ss_gears_speed">Rotation speed: %1$d</string>
    <string name="ss_gears_fps">Frame rate: %1$d fps</string>
    <string name="ss_gears_size">Size: %1$d%%</string>
    <string name="ss_gears_color">Colour cycle: %1$d</string>
'''
    if "</resources>" not in s:
        print("ERROR: </resources> not found"); sys.exit(1)
    s = s.replace("</resources>", add + "</resources>")
    open(p, "w", encoding="utf-8").write(s)
    print("strings: ss_gears_* added")
else:
    print("strings: ss_gears_* already present")

# ---------- 13. Notices ----------
p = os.path.join(RES, "raw/notices.xml")
s = open(p, encoding="utf-8").read()
if "Colored Gears screensaver" not in s:
    notice = '''    <notice>
        <name>Colored Gears screensaver (original OpenGL ES reimplementation, inspired by the classic GL "gears" demo)</name>
        <url>https://github.com/Boffyz/EggsterReACTV</url>
        <copyright>Eggster ReACTV project</copyright>
        <license>Apache License, Version 2.0 (same as the project)</license>
    </notice>
'''
    s = s.replace("</notices>", notice + "</notices>", 1)
    open(p, "w", encoding="utf-8").write(s)
    print("notices: Gears credit added")

# ---------- 14. Validate ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")

for f in [
    os.path.join(SC, "GearsGLView.java"),
    os.path.join(SC, "GearsPrefs.java"),
    os.path.join(SC, "GearsSettingsActivity.java"),
    os.path.join(SC, "GearsPreviewActivity.java"),
    os.path.join(SC, "GearsDreamService.java"),
    p,
]:
    c = open(f, encoding="utf-8").read()
    if c.count("{") != c.count("}"):
        print("IMBALANCED", f, c.count("{"), c.count("}")); sys.exit(1)
print("braces OK")
print("DONE")
