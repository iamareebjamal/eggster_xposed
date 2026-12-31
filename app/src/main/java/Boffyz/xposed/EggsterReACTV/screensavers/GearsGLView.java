package Boffyz.xposed.EggsterReACTV.screensavers;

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
