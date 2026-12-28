import os, re, sys, glob
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV/screensavers"
RES = "app/src/main/res"

# ---------- 1. Ensure the layout has morph_label + morph_seek ----------
p = os.path.join(RES, "layout/activity_flowerbox.xml")
s = open(p, encoding="utf-8").read()

has_morph_label = 'android:id="@+id/morph_label"' in s
has_morph_seek = 'android:id="@+id/morph_seek"' in s
print("layout before: morph_label=%s morph_seek=%s" % (has_morph_label, has_morph_seek))

if not (has_morph_label and has_morph_seek):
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

    # Insert after bloom_seek (multi-line or single-line form)
    marker = re.search(r'<SeekBar[^>]*android:id="@\+id/bloom_seek"[^>]*/>', s)
    if marker:
        s = s[:marker.end()] + block + s[marker.end():]
        print("inserted morph widgets after bloom_seek")
    else:
        # fallback: before preview_button
        fb = re.search(r'(<Button[^>]*android:id="@\+id/preview_button")', s)
        if fb:
            s = s[:fb.start()] + block + "\n\n            " + s[fb.start():]
            print("inserted morph widgets before preview_button (fallback)")
        else:
            print("ERROR: no anchor for inserting morph widgets"); sys.exit(1)

    open(p, "w", encoding="utf-8").write(s)

# ---------- 2. Null-guard the morph block in FlowerBoxSettingsActivity ----------
p = os.path.join(JAVA, "FlowerBoxSettingsActivity.java")
s = open(p, encoding="utf-8").read()

# Find the morph block starting with "final TextView morphLabel"
pat = re.compile(r'(\n\s*final TextView morphLabel = \(TextView\) findViewById\(R\.id\.morph_label\);\s*\n)')
m = pat.search(s)
if m:
    # Wrap the whole morph setup in null check
    # Find the full block from morphLabel to the end of its setOnSeekBarChangeListener
    start = m.start()
    # Find next ";\n" pattern end via brace-scan from morphSeek listener
    seg = s[start:]
    # naive approach: locate the end of the listener block: "});"
    endidx = seg.find("});")
    if endidx != -1:
        endpos = start + endidx + 3
        block = s[start:endpos]
        wrapped = '''
        final TextView morphLabel = (TextView) findViewById(R.id.morph_label);
        final SeekBar morphSeek = (SeekBar) findViewById(R.id.morph_seek);
        if (morphLabel != null && morphSeek != null) {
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
        }'''
        s = s[:start] + wrapped + s[endpos:]
        print("morph slider block wrapped in null guard")
    else:
        print("WARN: could not find end of morph listener block")
else:
    print("morph slider block not found — nothing to guard")

if s.count("{") != s.count("}"):
    print("IMBALANCED FlowerBoxSettingsActivity", s.count("{"), s.count("}")); sys.exit(1)

open(p, "w", encoding="utf-8").write(s)

# ---------- 3. Validate XML ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")

# ---------- 4. Report final state ----------
s2 = open(os.path.join(RES, "layout/activity_flowerbox.xml"), encoding="utf-8").read()
print("layout after: morph_label=%s morph_seek=%s"
      % ('android:id="@+id/morph_label"' in s2, 'android:id="@+id/morph_seek"' in s2))
print("DONE")
