import os, re, sys, glob
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
SC = os.path.join(JAVA, "screensavers")
RES = "app/src/main/res"

def write(rel, text):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, "w", encoding="utf-8").write(text)
    print("wrote", rel)

def write_java(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(text)
    print("wrote", os.path.basename(path))

# ---------- 1. ScreensaverSettings: add Mystify + FlowerBox constants ----------
p = os.path.join(SC, "ScreensaverSettings.java")
s = open(p, encoding="utf-8").read()
if "MYSTIFY_SPEED_MIN" not in s:
    idx = s.rstrip().rfind("}")
    add = r'''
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
    static final int MYSTIFY_FPS_MAX = 60;
    static final int MYSTIFY_FPS_DEFAULT = 30;
    static final int MYSTIFY_PALETTE_MIN = 0;
    static final int MYSTIFY_PALETTE_MAX = 3;
    static final int MYSTIFY_PALETTE_DEFAULT = 0;

    // ---- Flower Box
    static final int FLOWER_SPEED_MIN = 1;
    static final int FLOWER_SPEED_MAX = 15;
    static final int FLOWER_SPEED_DEFAULT = 4;
    static final int FLOWER_FPS_MIN = 10;
    static final int FLOWER_FPS_MAX = 60;
    static final int FLOWER_FPS_DEFAULT = 24;
    static final int FLOWER_BLOOM_MIN = 0;
    static final int FLOWER_BLOOM_MAX = 150;
    static final int FLOWER_BLOOM_DEFAULT = 70;
    static final int FLOWER_COLOR_MIN = 0;
    static final int FLOWER_COLOR_MAX = 10;
    static final int FLOWER_COLOR_DEFAULT = 5;
    static final int FLOWER_MORPH_MIN = 0;
    static final int FLOWER_MORPH_MAX = 10;
    static final int FLOWER_MORPH_DEFAULT = 5;
    static final int FLOWER_SIZE_MIN = 50;
    static final int FLOWER_SIZE_MAX = 150;
    static final int FLOWER_SIZE_DEFAULT = 100;
'''
    s = s[:idx] + add + "\n" + s[idx:]
    open(p, "w", encoding="utf-8").write(s)
    print("ScreensaverSettings: Mystify + FlowerBox constants added")
else:
    print("ScreensaverSettings: constants already present")

# ---------- 2. MystifyPrefs rewrite using central settings ----------
write_java(os.path.join(SC, "MystifyPrefs.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class MystifyPrefs {
    private static final String FILE = "mystify_prefs";
    private final SharedPreferences prefs;
    public MystifyPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.MYSTIFY_SPEED_DEFAULT),
                ScreensaverSettings.MYSTIFY_SPEED_MIN, ScreensaverSettings.MYSTIFY_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_SPEED_MIN, ScreensaverSettings.MYSTIFY_SPEED_MAX)).apply();
    }
    public int getShapes() {
        return ScreensaverSettings.clamp(prefs.getInt("shapes", ScreensaverSettings.MYSTIFY_SHAPES_DEFAULT),
                ScreensaverSettings.MYSTIFY_SHAPES_MIN, ScreensaverSettings.MYSTIFY_SHAPES_MAX);
    }
    public void setShapes(int v) {
        prefs.edit().putInt("shapes", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_SHAPES_MIN, ScreensaverSettings.MYSTIFY_SHAPES_MAX)).apply();
    }
    public int getTrail() {
        return ScreensaverSettings.clamp(prefs.getInt("trail", ScreensaverSettings.MYSTIFY_TRAIL_DEFAULT),
                ScreensaverSettings.MYSTIFY_TRAIL_MIN, ScreensaverSettings.MYSTIFY_TRAIL_MAX);
    }
    public void setTrail(int v) {
        prefs.edit().putInt("trail", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_TRAIL_MIN, ScreensaverSettings.MYSTIFY_TRAIL_MAX)).apply();
    }
    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.MYSTIFY_FPS_DEFAULT),
                ScreensaverSettings.MYSTIFY_FPS_MIN, ScreensaverSettings.MYSTIFY_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_FPS_MIN, ScreensaverSettings.MYSTIFY_FPS_MAX)).apply();
    }
    public int getPalette() {
        return ScreensaverSettings.clamp(prefs.getInt("palette", ScreensaverSettings.MYSTIFY_PALETTE_DEFAULT),
                ScreensaverSettings.MYSTIFY_PALETTE_MIN, ScreensaverSettings.MYSTIFY_PALETTE_MAX);
    }
    public void setPalette(int v) {
        prefs.edit().putInt("palette", ScreensaverSettings.clamp(v,
                ScreensaverSettings.MYSTIFY_PALETTE_MIN, ScreensaverSettings.MYSTIFY_PALETTE_MAX)).apply();
    }
}
''')

# ---------- 3. FlowerBoxPrefs rewrite using central settings + Size ----------
write_java(os.path.join(SC, "FlowerBoxPrefs.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.content.Context;
import android.content.SharedPreferences;

public final class FlowerBoxPrefs {
    private static final String FILE = "flowerbox_prefs";
    private final SharedPreferences prefs;
    public FlowerBoxPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
    public int getSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("speed", ScreensaverSettings.FLOWER_SPEED_DEFAULT),
                ScreensaverSettings.FLOWER_SPEED_MIN, ScreensaverSettings.FLOWER_SPEED_MAX);
    }
    public void setSpeed(int v) {
        prefs.edit().putInt("speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_SPEED_MIN, ScreensaverSettings.FLOWER_SPEED_MAX)).apply();
    }
    public int getFps() {
        return ScreensaverSettings.clamp(prefs.getInt("fps", ScreensaverSettings.FLOWER_FPS_DEFAULT),
                ScreensaverSettings.FLOWER_FPS_MIN, ScreensaverSettings.FLOWER_FPS_MAX);
    }
    public void setFps(int v) {
        prefs.edit().putInt("fps", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_FPS_MIN, ScreensaverSettings.FLOWER_FPS_MAX)).apply();
    }
    public int getBloom() {
        return ScreensaverSettings.clamp(prefs.getInt("bloom", ScreensaverSettings.FLOWER_BLOOM_DEFAULT),
                ScreensaverSettings.FLOWER_BLOOM_MIN, ScreensaverSettings.FLOWER_BLOOM_MAX);
    }
    public void setBloom(int v) {
        prefs.edit().putInt("bloom", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_BLOOM_MIN, ScreensaverSettings.FLOWER_BLOOM_MAX)).apply();
    }
    public int getColorSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("color_speed", ScreensaverSettings.FLOWER_COLOR_DEFAULT),
                ScreensaverSettings.FLOWER_COLOR_MIN, ScreensaverSettings.FLOWER_COLOR_MAX);
    }
    public void setColorSpeed(int v) {
        prefs.edit().putInt("color_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_COLOR_MIN, ScreensaverSettings.FLOWER_COLOR_MAX)).apply();
    }
    public int getMorphSpeed() {
        return ScreensaverSettings.clamp(prefs.getInt("morph_speed", ScreensaverSettings.FLOWER_MORPH_DEFAULT),
                ScreensaverSettings.FLOWER_MORPH_MIN, ScreensaverSettings.FLOWER_MORPH_MAX);
    }
    public void setMorphSpeed(int v) {
        prefs.edit().putInt("morph_speed", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_MORPH_MIN, ScreensaverSettings.FLOWER_MORPH_MAX)).apply();
    }
    public int getSize() {
        return ScreensaverSettings.clamp(prefs.getInt("size", ScreensaverSettings.FLOWER_SIZE_DEFAULT),
                ScreensaverSettings.FLOWER_SIZE_MIN, ScreensaverSettings.FLOWER_SIZE_MAX);
    }
    public void setSize(int v) {
        prefs.edit().putInt("size", ScreensaverSettings.clamp(v,
                ScreensaverSettings.FLOWER_SIZE_MIN, ScreensaverSettings.FLOWER_SIZE_MAX)).apply();
    }
}
''')

# ---------- 4. MystifySettingsActivity constants -> central ----------
p = os.path.join(SC, "MystifySettingsActivity.java")
s = open(p, encoding="utf-8").read()
m = re.search(r'private static final int SPEED_MIN = 1, SPEED_MAX = 20;[\s\S]*?private static final int FPS_MIN = 10, FPS_MAX = 60;', s)
if m:
    repl = '''private static final int SPEED_MIN = ScreensaverSettings.MYSTIFY_SPEED_MIN, SPEED_MAX = ScreensaverSettings.MYSTIFY_SPEED_MAX;
    private static final int SHAPES_MIN = ScreensaverSettings.MYSTIFY_SHAPES_MIN, SHAPES_MAX = ScreensaverSettings.MYSTIFY_SHAPES_MAX;
    private static final int TRAIL_MIN = ScreensaverSettings.MYSTIFY_TRAIL_MIN, TRAIL_MAX = ScreensaverSettings.MYSTIFY_TRAIL_MAX;
    private static final int FPS_MIN = ScreensaverSettings.MYSTIFY_FPS_MIN, FPS_MAX = ScreensaverSettings.MYSTIFY_FPS_MAX;'''
    s = s[:m.start()] + repl + s[m.end():]
    open(p, "w", encoding="utf-8").write(s)
    print("MystifySettingsActivity: constants -> ScreensaverSettings")
else:
    print("WARN: MystifySettingsActivity constants block not matched")

# ---------- 5. FlowerBoxSettingsActivity constants -> central + Size slider wiring ----------
p = os.path.join(SC, "FlowerBoxSettingsActivity.java")
s = open(p, encoding="utf-8").read()
m = re.search(r'private static final int SPEED_MIN = 1, SPEED_MAX = 15;[\s\S]*?private static final int COLOR_MIN = 0, COLOR_MAX = 10;', s)
if m:
    repl = '''private static final int SPEED_MIN = ScreensaverSettings.FLOWER_SPEED_MIN, SPEED_MAX = ScreensaverSettings.FLOWER_SPEED_MAX;
    private static final int FPS_MIN = ScreensaverSettings.FLOWER_FPS_MIN, FPS_MAX = ScreensaverSettings.FLOWER_FPS_MAX;
    private static final int BLOOM_MIN = ScreensaverSettings.FLOWER_BLOOM_MIN, BLOOM_MAX = ScreensaverSettings.FLOWER_BLOOM_MAX;
    private static final int COLOR_MIN = ScreensaverSettings.FLOWER_COLOR_MIN, COLOR_MAX = ScreensaverSettings.FLOWER_COLOR_MAX;
    private static final int SIZE_MIN = ScreensaverSettings.FLOWER_SIZE_MIN, SIZE_MAX = ScreensaverSettings.FLOWER_SIZE_MAX;'''
    s = s[:m.start()] + repl + s[m.end():]
    print("FlowerBoxSettingsActivity: constants -> ScreensaverSettings")
else:
    print("WARN: FlowerBoxSettingsActivity constants block not matched")

# Insert size slider wiring into setupSliders before its closing brace
if "R.id.size_seek" not in s:
    def insert_before_method_end(src, method_header, code):
        idx = src.find(method_header)
        if idx == -1: return src, False
        brace = src.find("{", idx)
        i = brace + 1
        depth = 1
        while i < len(src) and depth > 0:
            if src[i] == "{": depth += 1
            elif src[i] == "}": depth -= 1
            i += 1
        pos = i - 1  # index of closing brace
        return src[:pos] + code + "\n    " + src[pos:], True

    block = '''
        final TextView sizeLabel = (TextView) findViewById(R.id.size_label);
        final SeekBar sizeSeek = (SeekBar) findViewById(R.id.size_seek);
        if (sizeLabel != null && sizeSeek != null) {
            sizeSeek.setMax(SIZE_MAX - SIZE_MIN);
            sizeSeek.setProgress(prefs.getSize() - SIZE_MIN);
            sizeLabel.setText(getString(R.string.ss_flowerbox_size, prefs.getSize()));
            sizeSeek.setOnSeekBarChangeListener(new SL() {
                @Override void onValue(int p) {
                    int v = SIZE_MIN + p;
                    prefs.setSize(v);
                    sizeLabel.setText(getString(R.string.ss_flowerbox_size, v));
                    preview.reload();
                }
            });
        }
'''
    s, ok = insert_before_method_end(s, "private void setupSliders()", block)
    if ok:
        print("FlowerBoxSettingsActivity: Size slider wired")
    else:
        print("WARN: setupSliders not found")
else:
    print("FlowerBoxSettingsActivity: size slider already wired")

if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxSettingsActivity", s.count("{"), s.count("}")); sys.exit(1)
open(p, "w", encoding="utf-8").write(s)

# ---------- 6. activity_flowerbox.xml: ensure morph + add size slider ----------
p = os.path.join(RES, "layout/activity_flowerbox.xml")
s = open(p, encoding="utf-8").read()

# ensure morph widgets exist (fix for earlier crash)
if 'android:id="@+id/morph_seek"' not in s:
    block = '''
            <TextView
                android:id="@+id/morph_label"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:textSize="14sp"/>

            <SeekBar
                android:id="@+id/morph_seek"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"/>'''
    marker = re.search(r'<SeekBar[^>]*android:id="@\+id/bloom_seek"[^>]*/>', s)
    if marker:
        s = s[:marker.end()] + block + s[marker.end():]
        print("activity_flowerbox.xml: morph widgets inserted")
    else:
        print("WARN: bloom_seek not found for morph insert")

if 'android:id="@+id/size_seek"' not in s:
    block = '''
            <TextView
                android:id="@+id/size_label"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:textSize="14sp"/>

            <SeekBar
                android:id="@+id/size_seek"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"/>'''
    marker = re.search(r'<SeekBar[^>]*android:id="@\+id/color_seek"[^>]*/>', s)
    if not marker:
        marker = re.search(r'<SeekBar[^>]*android:id="@\+id/morph_seek"[^>]*/>', s)
    if marker:
        s = s[:marker.end()] + block + s[marker.end():]
        print("activity_flowerbox.xml: size widgets inserted")
    else:
        print("WARN: no anchor for size widgets")

open(p, "w", encoding="utf-8").write(s)

# ---------- 7. FlowerBoxView: size scale ----------
p = os.path.join(SC, "FlowerBoxView.java")
s = open(p, encoding="utf-8").read()
if "private float sizeScale" not in s:
    s = s.replace("private float bloom = 0.7f;", "private float bloom = 0.7f;\n    private float sizeScale = 1f;", 1)
if "sizeScale = p.getSize() / 100f;" not in s:
    s = s.replace("bloom = p.getBloom() / 100f;", "bloom = p.getBloom() / 100f;\n        sizeScale = p.getSize() / 100f;", 1)
s = re.sub(r'float focal = Math\.min\(w, h\) \* 0\.44f;', 'float focal = Math.min(w, h) * 0.44f * sizeScale;', s, count=1)
s = re.sub(r'float bounceR = Math\.min\(w, h\) \* 0\.22f;', 'float bounceR = Math.min(w, h) * 0.22f * sizeScale;', s, count=1)
if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxView", s.count("{"), s.count("}")); sys.exit(1)
open(p, "w", encoding="utf-8").write(s)
print("FlowerBoxView: sizeScale wired to focal + bounceR")

# ---------- 8. Strings ----------
p = os.path.join(RES, "values/screensaver_strings.xml")
s = open(p, encoding="utf-8").read()
add = ""
if 'name="ss_flowerbox_size"' not in s:
    add += '    <string name="ss_flowerbox_size">Size: %1$d%%</string>\n'
if add:
    s = s.replace("</resources>", add + "</resources>")
    open(p, "w", encoding="utf-8").write(s)
    print("strings: ss_flowerbox_size added")
else:
    print("strings: ss_flowerbox_size already present")

# ---------- 9. Material You checkbox fix ----------
write("color/m3_checkbox_tint.xml", '''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_checked="true" android:color="@color/m3_checkbox_on"/>
    <item android:color="@color/m3_checkbox_off"/>
</selector>
''')

write("values/colors_m3_extra.xml", '''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="m3_checkbox_on">#FF6750A4</color>
    <color name="m3_checkbox_off">#FF49454F</color>
    <color name="m3_color_control_normal">#FF49454F</color>
    <color name="m3_color_control_activated">#FF6750A4</color>
    <color name="m3_color_control_highlight">#336750A4</color>
</resources>
''')
write("values-night/colors_m3_extra.xml", '''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="m3_checkbox_on">#FFD0BCFF</color>
    <color name="m3_checkbox_off">#FFCAC4D0</color>
    <color name="m3_color_control_normal">#FFCAC4D0</color>
    <color name="m3_color_control_activated">#FFD0BCFF</color>
    <color name="m3_color_control_highlight">#33D0BCFF</color>
</resources>
''')

def set_items(xml, style_name, items):
    pat = re.compile(r'(<style name="' + re.escape(style_name) + r'"[^>]*>)([\s\S]*?)(</style>)')
    m = pat.search(xml)
    if not m:
        return xml, False
    body = m.group(2)
    for name, val in items:
        body = re.sub(r'\s*<item name="' + re.escape(name) + r'"[^>]*>[^<]*</item>', '', body)
        body = '\n        <item name="%s">%s</item>' % (name, val) + body
    return xml[:m.start(2)] + body + xml[m.end(2):], True

checkbox_style = '''
    <style name="Widget.Eggster.MaterialYou.CheckBox" parent="Widget.Material3.CompoundButton.CheckBox">
        <item name="buttonTint">@color/m3_checkbox_tint</item>
        <item name="android:buttonTint">@color/m3_checkbox_tint</item>
    </style>
'''

m3_items = [
    ("checkboxStyle", "@style/Widget.Eggster.MaterialYou.CheckBox"),
    ("android:checkboxStyle", "@style/Widget.Eggster.MaterialYou.CheckBox"),
    ("colorControlNormal", "@color/m3_color_control_normal"),
    ("colorControlActivated", "@color/m3_color_control_activated"),
    ("colorControlHighlight", "@color/m3_color_control_highlight"),
]

for rel in ["values/themes_materialyou.xml", "values-night/themes_materialyou.xml"]:
    p = os.path.join(RES, rel)
    if not os.path.exists(p):
        print("skip missing", rel); continue
    s = open(p, encoding="utf-8").read()
    s, ok1 = set_items(s, "Theme.Eggster.MaterialYou", m3_items)
    s, ok2 = set_items(s, "ThemeOverlay.Eggster.MaterialYou.Safe", m3_items)
    if rel == "values/themes_materialyou.xml" and "Widget.Eggster.MaterialYou.CheckBox" not in s:
        s = s.replace("</resources>", checkbox_style + "</resources>")
    open(p, "w", encoding="utf-8").write(s)
    print(rel, "theme=%s overlay=%s" % (ok1, ok2))

# ---------- 10. Validate ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")
print("DONE")
