import os, re, sys

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
SC = os.path.join(JAVA, "screensavers")

# ---------- 1. Ensure FlowerBoxPrefs has morphSpeed ----------
prefs_p = os.path.join(SC, "FlowerBoxPrefs.java")
s = open(prefs_p, encoding="utf-8").read()
if "getMorphSpeed" not in s:
    add = '''
    public int getMorphSpeed() { return clamp(prefs.getInt("morph_speed", 5), 0, 10); }
    public void setMorphSpeed(int v) { prefs.edit().putInt("morph_speed", clamp(v, 0, 10)).apply(); }
'''
    idx = s.rstrip().rfind("}")
    s = s[:idx] + add + s[idx:]
    open(prefs_p, "w", encoding="utf-8").write(s)
    print("added morphSpeed to FlowerBoxPrefs")

# ---------- 2. FlowerBoxView: shape cycling ----------
fv_p = os.path.join(SC, "FlowerBoxView.java")
s = open(fv_p, encoding="utf-8").read()

print("before: autoBloom=%s morphSpeed=%s" % ("autoBloom" in s, "morphSpeed" in s))

if "private int morphSpeed" not in s:
    anchor = "private int speed = 4;"
    if anchor in s:
        s = s.replace(anchor, anchor + "\n    private int morphSpeed = 5;", 1)
        print("added morphSpeed field")

if "morphSpeed = p.getMorphSpeed();" not in s:
    anchor = "colorSpeed = p.getColorSpeed();"
    if anchor in s:
        s = s.replace(anchor, anchor + "\n        morphSpeed = p.getMorphSpeed();", 1)
        print("loaded morphSpeed in reload")

# Remove any old autoBloom block
s_before = s
s = re.sub(r'\s*float autoBloom[^;]*;[\s\S]*?(?=float r = len)', '', s)
if s != s_before:
    print("removed previous autoBloom block")

# Replace the r calculation with multi-shape cycling
new_r = '''float morphDisp;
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
                    float r = len + bloom * morphDisp;'''

s_before = s
s = re.sub(r'float r = len \+[^;]+;', new_r, s, count=1)
if s != s_before:
    print("replaced r calculation with multi-shape cycle")
else:
    print("ERROR: r calculation not found")
    for line in s.splitlines():
        if "float r = len" in line or "autoBloom" in line:
            print("  ", line.strip())
    sys.exit(1)

# Add shapeDisp helper if not present
if "private static float shapeDisp" not in s:
    helper = '''
    private static float shapeDisp(int idx, float u, float v, float edge, float petal) {
        switch (idx) {
            case 0: return 0.95f * petal - 0.55f * edge;                    // star / dome
            case 1: return 0.65f;                                           // puffy / sphere-like
            case 2: return 0f;                                              // cube (flat)
            case 3: return (float)(Math.cos(2 * Math.PI * u) * Math.cos(2 * Math.PI * v)) * 0.75f;  // 4-lobe flower
            default: return 0f;
        }
    }
'''
    idx = s.rstrip().rfind("}")
    s = s[:idx] + helper + "\n" + s[idx:]
    print("added shapeDisp helper")

if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxView", s.count("{"), s.count("}")); sys.exit(1)

open(fv_p, "w", encoding="utf-8").write(s)
print("DONE")
