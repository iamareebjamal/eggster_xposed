import os, re, sys, glob
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
SC = os.path.join(JAVA, "screensavers")
RES = "app/src/main/res"

java = r'''package Boffyz.xposed.EggsterReACTV.screensavers;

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

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * "Colored Gears" screensaver — Java / OpenGL ES 2.0 port of the Mesa "gears" / "es2gears" demo.
 *
 * Original "gears": Copyright (C) 1999-2001 Brian Paul All Rights Reserved.
 * GLES2 port: Kristian Høgsberg (May 2010).
 * GLES2 improvements: Alexandros Frantzis (Jul 2010).
 * MIT License — see the Licences page in the app.
 */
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
        // From es2gears.c
        private static final int STRIPS_PER_TOOTH = 7;
        private static final int VERTICES_PER_TOOTH = 34;
        private static final int GEAR_VERTEX_STRIDE = 6;

        private static final float[] LIGHT_POS = { 5f, 5f, 10f, 1f };
        private static final float[] RED   = { 0.8f, 0.1f, 0.0f, 1f };
        private static final float[] GREEN = { 0.0f, 0.8f, 0.2f, 1f };
        private static final float[] BLUE  = { 0.2f, 0.2f, 1.0f, 1f };

        private static class Gear {
            int vbo;
            int nvertices;
            int[] stripFirst;
            int[] stripCount;
            int nstrips;
        }

        private static class Point { float x, y; }

        private final Context ctx;
        private int program;
        private int aPos, aNor, uMVP, uNormalMatrix, uLightPos, uColor;

        private final float[] proj = new float[16];
        private final float[] transform = new float[16];
        private final float[] modelView = new float[16];
        private final float[] normalTmp = new float[16];
        private final float[] normalMat = new float[16];
        private final float[] mvProj = new float[16];
        private final float[] hsv = new float[3];
        private final float[] gearCol = new float[4];

        private Gear gear1, gear2, gear3;
        private float angle = 0f; // degrees; es2gears advances 70 deg/s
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
            GLES20.glEnable(GLES20.GL_CULL_FACE);
            lastFrameMs = 0;
            lastDrawMs = 0;
        }

        @Override
        public void onSurfaceChanged(GL10 gl, int width, int height) {
            surfaceW = Math.max(1, width);
            surfaceH = Math.max(1, height);
            GLES20.glViewport(0, 0, surfaceW, surfaceH);
            // es2gears: perspective(ProjectionMatrix, 60.0, width / height, 1.0, 1024.0)
            Matrix.perspectiveM(proj, 0, 60f, (float) surfaceW / (float) surfaceH, 1f, 1024f);
        }

        private static int compile(int type, String src) {
            int sh = GLES20.glCreateShader(type);
            GLES20.glShaderSource(sh, src);
            GLES20.glCompileShader(sh);
            return sh;
        }

        private void buildProgram() {
            // Port of the es2gears shaders (position + normal, directional light, diffuse * MaterialColor)
            String vs =
                    "uniform mat4 uMVP;\n" +
                    "uniform mat4 uNormalMatrix;\n" +
                    "uniform vec4 uLightPos;\n" +
                    "uniform vec4 uColor;\n" +
                    "attribute vec3 aPos;\n" +
                    "attribute vec3 aNor;\n" +
                    "varying vec4 vColor;\n" +
                    "void main() {\n" +
                    "    vec3 N = normalize((uNormalMatrix * vec4(aNor, 0.0)).xyz);\n" +
                    "    vec3 L = normalize(uLightPos.xyz);\n" +
                    "    float diffuse = max(dot(N, L), 0.0);\n" +
                    "    vColor = diffuse * uColor;\n" +
                    "    gl_Position = uMVP * vec4(aPos, 1.0);\n" +
                    "}\n";
            String fs =
                    "precision mediump float;\n" +
                    "varying vec4 vColor;\n" +
                    "void main() {\n" +
                    "    gl_FragColor = vColor;\n" +
                    "}\n";
            int vsh = compile(GLES20.GL_VERTEX_SHADER, vs);
            int fsh = compile(GLES20.GL_FRAGMENT_SHADER, fs);
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vsh);
            GLES20.glAttachShader(program, fsh);
            GLES20.glBindAttribLocation(program, 0, "aPos");
            GLES20.glBindAttribLocation(program, 1, "aNor");
            GLES20.glLinkProgram(program);
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aNor = GLES20.glGetAttribLocation(program, "aNor");
            uMVP = GLES20.glGetUniformLocation(program, "uMVP");
            uNormalMatrix = GLES20.glGetUniformLocation(program, "uNormalMatrix");
            uLightPos = GLES20.glGetUniformLocation(program, "uLightPos");
            uColor = GLES20.glGetUniformLocation(program, "uColor");
        }

        private void buildGears() {
            // es2gears.c:
            // gear1 = create_gear(1.0, 4.0, 1.0, 20, 0.7);
            // gear2 = create_gear(0.5, 2.0, 2.0, 10, 0.7);
            // gear3 = create_gear(1.3, 2.0, 0.5, 10, 0.7);
            gear1 = createGear(1.0f, 4.0f, 1.0f, 20, 0.7f);
            gear2 = createGear(0.5f, 2.0f, 2.0f, 10, 0.7f);
            gear3 = createGear(1.3f, 2.0f, 0.5f, 10, 0.7f);
        }

        /** Port of create_gear() from es2gears.c. */
        private Gear createGear(float innerRadius, float outerRadius, float width,
                                int teeth, float toothDepth) {
            float r0 = innerRadius;
            float r1 = outerRadius - toothDepth / 2f;
            float r2 = outerRadius + toothDepth / 2f;
            float da = (float) (2.0 * Math.PI / teeth / 4.0);

            int maxVerts = VERTICES_PER_TOOTH * teeth;
            float[] verts = new float[maxVerts * GEAR_VERTEX_STRIDE];
            int vi = 0;

            int maxStrips = STRIPS_PER_TOOTH * teeth;
            int[] stripFirst = new int[maxStrips];
            int[] stripCount = new int[maxStrips];
            int curStrip = 0;

            Point[] p = new Point[7];
            for (int k = 0; k < 7; k++) p[k] = new Point();

            for (int i = 0; i < teeth; i++) {
                double[] s = new double[5];
                double[] c = new double[5];
                for (int k = 0; k < 5; k++) {
                    double a = i * 2.0 * Math.PI / teeth + da * k;
                    s[k] = Math.sin(a);
                    c[k] = Math.cos(a);
                }

                // struct point p[7] = {
                //   GEAR_POINT(r2, 1), GEAR_POINT(r2, 2), GEAR_POINT(r1, 0), GEAR_POINT(r1, 3),
                //   GEAR_POINT(r0, 0), GEAR_POINT(r1, 4), GEAR_POINT(r0, 4) };
                p[0].x = r2 * (float) c[1]; p[0].y = r2 * (float) s[1];
                p[1].x = r2 * (float) c[2]; p[1].y = r2 * (float) s[2];
                p[2].x = r1 * (float) c[0]; p[2].y = r1 * (float) s[0];
                p[3].x = r1 * (float) c[3]; p[3].y = r1 * (float) s[3];
                p[4].x = r0 * (float) c[0]; p[4].y = r0 * (float) s[0];
                p[5].x = r1 * (float) c[4]; p[5].y = r1 * (float) s[4];
                p[6].x = r0 * (float) c[4]; p[6].y = r0 * (float) s[4];

                float hw = width * 0.5f;

                // Front face
                stripFirst[curStrip] = vi;
                for (int k = 0; k <= 6; k++) {
                    putVertex(verts, vi++, p[k].x, p[k].y, +hw, 0f, 0f, 1f);
                }
                stripCount[curStrip] = vi - stripFirst[curStrip]; curStrip++;

                // Inner face: QUAD_WITH_NORMAL(4, 6)
                stripFirst[curStrip] = vi;
                quadWithNormal(verts, vi, p, 4, 6, hw);
                vi += 4;
                stripCount[curStrip] = vi - stripFirst[curStrip]; curStrip++;

                // Back face
                stripFirst[curStrip] = vi;
                for (int k = 6; k >= 0; k--) {
                    putVertex(verts, vi++, p[k].x, p[k].y, -hw, 0f, 0f, -1f);
                }
                stripCount[curStrip] = vi - stripFirst[curStrip]; curStrip++;

                // Outer tooth faces: QUAD_WITH_NORMAL(0,2), (1,0), (3,1), (5,3)
                int[][] quads = { {0, 2}, {1, 0}, {3, 1}, {5, 3} };
                for (int[] q : quads) {
                    stripFirst[curStrip] = vi;
                    quadWithNormal(verts, vi, p, q[0], q[1], hw);
                    vi += 4;
                    stripCount[curStrip] = vi - stripFirst[curStrip]; curStrip++;
                }
            }

            Gear gear = new Gear();
            gear.nvertices = vi;
            gear.nstrips = curStrip;
            gear.stripFirst = stripFirst;
            gear.stripCount = stripCount;

            int[] bufs = new int[1];
            GLES20.glGenBuffers(1, bufs, 0);
            gear.vbo = bufs[0];
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gear.vbo);
            FloatBuffer fb = ByteBuffer.allocateDirect(vi * GEAR_VERTEX_STRIDE * 4)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer();
            fb.put(verts, 0, vi * GEAR_VERTEX_STRIDE);
            fb.position(0);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,
                    vi * GEAR_VERTEX_STRIDE * 4, fb, GLES20.GL_STATIC_DRAW);
            return gear;
        }

        private static void putVertex(float[] verts, int vi,
                                      float x, float y, float z,
                                      float nx, float ny, float nz) {
            int o = vi * GEAR_VERTEX_STRIDE;
            verts[o] = x; verts[o + 1] = y; verts[o + 2] = z;
            verts[o + 3] = nx; verts[o + 4] = ny; verts[o + 5] = nz;
        }

        private static void quadWithNormal(float[] verts, int vi,
                                           Point[] p, int p1, int p2, float hw) {
            float nx = p[p1].y - p[p2].y;
            float ny = -(p[p1].x - p[p2].x);
            putVertex(verts, vi, p[p1].x, p[p1].y, -hw, nx, ny, 0f);
            putVertex(verts, vi + 1, p[p1].x, p[p1].y, +hw, nx, ny, 0f);
            putVertex(verts, vi + 2, p[p2].x, p[p2].y, -hw, nx, ny, 0f);
            putVertex(verts, vi + 3, p[p2].x, p[p2].y, +hw, nx, ny, 0f);
        }

        /** Port of draw_gear() from es2gears.c. */
        private void drawGear(Gear gear, float[] baseTransform, float x, float y,
                              float angleDeg, float[] color) {
            System.arraycopy(baseTransform, 0, modelView, 0, 16);
            Matrix.translateM(modelView, 0, x, y, 0f);
            Matrix.rotateM(modelView, 0, angleDeg, 0f, 0f, 1f);

            Matrix.multiplyMM(mvProj, 0, proj, 0, modelView, 0);

            Matrix.invertM(normalTmp, 0, modelView, 0);
            Matrix.transposeM(normalMat, 0, normalTmp, 0);

            GLES20.glUniformMatrix4fv(uMVP, 1, false, mvProj, 0);
            GLES20.glUniformMatrix4fv(uNormalMatrix, 1, false, normalMat, 0);
            GLES20.glUniform4f(uColor, color[0], color[1], color[2], color[3]);

            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gear.vbo);
            GLES20.glEnableVertexAttribArray(aPos);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false,
                    GEAR_VERTEX_STRIDE * 4, 0);
            GLES20.glEnableVertexAttribArray(aNor);
            GLES20.glVertexAttribPointer(aNor, 3, GLES20.GL_FLOAT, false,
                    GEAR_VERTEX_STRIDE * 4, 3 * 4);

            for (int n = 0; n < gear.nstrips; n++) {
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,
                        gear.stripFirst[n], gear.stripCount[n]);
            }

            GLES20.glDisableVertexAttribArray(aNor);
            GLES20.glDisableVertexAttribArray(aPos);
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

            // es2gears: angle += 70.0 * dt  (degrees per second)
            // speed slider default 5 -> 70 deg/s
            angle += (14f * speed) * dt;
            if (angle > 3600f) angle -= 3600f;
            timeSec += dt;

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);

            Matrix.setIdentityM(transform, 0);
            float sizeScale = size / 100f;
            Matrix.translateM(transform, 0, 0f, 0f, -20f / Math.max(0.3f, sizeScale));
            // es2gears view_rot = { 20.0, 30.0, 0.0 }
            Matrix.rotateM(transform, 0, 20f, 1f, 0f, 0f);
            Matrix.rotateM(transform, 0, 30f, 0f, 1f, 0f);
            Matrix.rotateM(transform, 0, 0f, 0f, 0f, 1f);

            GLES20.glUniform4f(uLightPos,
                    LIGHT_POS[0], LIGHT_POS[1], LIGHT_POS[2], LIGHT_POS[3]);

            // es2gears.c:
            // draw_gear(gear1, transform, -3.0, -2.0, angle, red);
            // draw_gear(gear2, transform,  3.1, -2.0, -2 * angle - 9.0,  green);
            // draw_gear(gear3, transform, -3.1,  4.2, -2 * angle - 25.0, blue);
            drawGear(gear1, transform, -3.0f, -2.0f, angle, gearColor(RED, 0f));
            drawGear(gear2, transform, 3.1f, -2.0f, -2f * angle - 9f, gearColor(GREEN, 120f));
            drawGear(gear3, transform, -3.1f, 4.2f, -2f * angle - 25f, gearColor(BLUE, 220f));
        }

        private float[] gearColor(float[] base, float baseHue) {
            if (colorSpeed <= 0) return base;
            hsv[0] = (baseHue + timeSec * colorSpeed * 36f) % 360f;
            hsv[1] = 0.85f;
            hsv[2] = 0.9f;
            int c = Color.HSVToColor(hsv);
            gearCol[0] = Color.red(c) / 255f;
            gearCol[1] = Color.green(c) / 255f;
            gearCol[2] = Color.blue(c) / 255f;
            gearCol[3] = 1f;
            return gearCol;
        }
    }
}
'''

open(os.path.join(SC, "GearsGLView.java"), "w", encoding="utf-8").write(java)
print("wrote GearsGLView.java (faithful es2gears port)")

# ---------- notices.xml: replace Gears entry with MIT attribution ----------
np = os.path.join(RES, "raw/notices.xml")
s = open(np, encoding="utf-8").read()

# remove old "Colored Gears" entry if present
s = re.sub(
    r'[ \t]*<notice>(?:(?!</notice>).)*?Colored Gears(?:(?!</notice>).)*?</notice>[ \t]*\n?',
    '', s, flags=re.DOTALL)

notice = '''    <notice>
        <name>Mesa "gears" / "es2gears" demo (Colored Gears screensaver)</name>
        <url>https://gitlab.freedesktop.org/mesa/demos/-/blob/main/src/egl/opengles2/es2gears.c</url>
        <copyright>Original "gears" demo Copyright (C) 1999-2001 Brian Paul. GLES2 port by Kristian Høgsberg (2010); GLES2 improvements by Alexandros Frantzis (2010). Java/Android port for Eggster ReACTV.</copyright>
        <license>MIT License — Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.</license>
    </notice>
'''
if "es2gears" not in s:
    if "</notices>" not in s:
        print("ERROR: </notices> not found"); sys.exit(1)
    s = s.replace("</notices>", notice + "</notices>", 1)
    open(np, "w", encoding="utf-8").write(s)
    print("notices.xml: es2gears MIT attribution added")
else:
    print("notices.xml: es2gears attribution already present")

# validate XML
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")

c = open(os.path.join(SC, "GearsGLView.java"), encoding="utf-8").read()
if c.count("{") != c.count("}"):
    print("IMBALANCED GearsGLView", c.count("{"), c.count("}")); sys.exit(1)
print("braces OK")
print("DONE")
