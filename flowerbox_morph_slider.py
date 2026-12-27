import os, re, sys, glob
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
SC = os.path.join(JAVA, "screensavers")
RES = "app/src/main/res"

# ---------- 1. FlowerBoxPrefs: morphSpeed ----------
p = os.path.join(SC, "FlowerBoxPrefs.java")
s = open(p, encoding="utf-8").read()
if "getMorphSpeed" not in s:
    add = '''
    public int getMorphSpeed() { return clamp(prefs.getInt("morph_speed", 5), 0, 10); }
    public void setMorphSpeed(int v) { prefs.edit().putInt("morph_speed", clamp(v, 0, 10)).apply(); }
'''
    idx = s.rstrip().rfind("}")
    s = s[:idx] + add + s[idx:]
    open(p, "w", encoding="utf-8").write(s)
    print("FlowerBoxPrefs: morphSpeed added")
else:
    print("FlowerBoxPrefs: morphSpeed already present")

# ---------- 2. FlowerBoxView: read morphSpeed + use in autoBloom ----------
p = os.path.join(SC, "FlowerBoxView.java")
s = open(p, encoding="utf-8").read()

if "private int morphSpeed" not in s:
    anchor = "private int speed = 4;"
    if anchor in s:
        s = s.replace(anchor, anchor + "\n    private int morphSpeed = 5;", 1)
        print("FlowerBoxView: morphSpeed field added")
    else:
        print("WARN: speed field anchor not found")

if "morphSpeed = p.getMorphSpeed();" not in s:
    anchor = "colorSpeed = p.getColorSpeed();"
    if anchor in s:
        s = s.replace(anchor, anchor + "\n        morphSpeed = p.getMorphSpeed();", 1)
        print("FlowerBoxView: morphSpeed loaded in reload()")
    else:
        print("WARN: colorSpeed anchor not found")

old_pat = re.compile(r'float autoBloom = [^;]+;')
new_block = '''float autoBloom;
                    if (morphSpeed <= 0) {
                        autoBloom = 1f;
                    } else {
                        float morphFreq = morphSpeed * 0.18f;
                        autoBloom = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * morphFreq));
                    }'''
if old_pat.search(s):
    s = old_pat.sub(new_block, s, count=1)
    print("FlowerBoxView: autoBloom now driven by morphSpeed")
else:
    print("WARN: autoBloom line not found")

open(p, "w", encoding="utf-8").write(s)

if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxView", s.count("{"), s.count("}")); sys.exit(1)

# ---------- 3. activity_flowerbox.xml: add morph slider ----------
p = os.path.join(RES, "layout/activity_flowerbox.xml")
s = open(p, encoding="utf-8").read()
if 'android:id="@+id/morph_seek"' not in s:
    marker = '<SeekBar android:id="@+id/bloom_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>'
    ins = marker + '''

            <TextView android:id="@+id/morph_label" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:textSize="14sp"/>
            <SeekBar android:id="@+id/morph_seek" android:layout_width="match_parent" android:layout_height="wrap_content"/>'''
    if marker in s:
        s = s.replace(marker, ins, 1)
        open(p, "w", encoding="utf-8").write(s)
        print("activity_flowerbox.xml: morph slider added")
    else:
        print("WARN: bloom_seek marker not found")
else:
    print("activity_flowerbox.xml: morph slider already present")

# ---------- 4. FlowerBoxSettingsActivity: wire it ----------
p = os.path.join(SC, "FlowerBoxSettingsActivity.java")
s = open(p, encoding="utf-8").read()

if "morph_seek" not in s:
    add = '''
        final TextView morphLabel = (TextView) findViewById(R.id.morph_label);
        final SeekBar morphSeek = (SeekBar) findViewById(R.id.morph_seek);
        morphSeek.setMax(10);
        morphSeek.setProgress(prefs.getMorphSpeed());
        morphLabel.setText(getString(R.string.ss_flowerbox_morph, prefs.getMorphSpeed()));
        morphSeek.setOnSeekBarChangeListener(new SL() {
            @Override void onValue(int p) {
                int v = p;
                prefs.setMorphSpeed(v);
                morphLabel.setText(getString(R.string.ss_flowerbox_morph, v));
                preview.reload();
            }
        });
'''
    marker = "private void setupSliders()"
    idx = s.find(marker)
    if idx == -1:
        print("WARN: setupSliders not found")
    else:
        brace = s.find("{", idx)
        i = brace + 1
        depth = 1
        while i < len(s) and depth > 0:
            if s[i] == "{": depth += 1
            elif s[i] == "}": depth -= 1
            i += 1
        s = s[:i-1] + add + "\n    " + s[i-1:]
        open(p, "w", encoding="utf-8").write(s)
        print("FlowerBoxSettingsActivity: morph slider wired")
else:
    print("FlowerBoxSettingsActivity: morph_seek already present")

if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxSettingsActivity", s.count("{"), s.count("}")); sys.exit(1)

# ---------- 5. string resource ----------
p = os.path.join(RES, "values/screensaver_strings.xml")
s = open(p, encoding="utf-8").read()
if 'name="ss_flowerbox_morph"' not in s:
    if "</resources>" not in s:
        print("ERROR: </resources> not found"); sys.exit(1)
    s = s.replace("</resources>",
        '    <string name="ss_flowerbox_morph">Morph speed: %1$d</string>\n</resources>')
    open(p, "w", encoding="utf-8").write(s)
    print("strings: ss_flowerbox_morph added")
else:
    print("strings: already present")

# ---------- validate ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")
print("DONE")
