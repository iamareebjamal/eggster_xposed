import os, re, sys, glob, subprocess
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
RES = "app/src/main/res"

# ---------- 1. restore previous item_easter_egg_material_you.xml + bump icon only ----------
target = os.path.join(RES, "layout/item_easter_egg_material_you.xml")
res = subprocess.run(["git", "log", "--format=%H", "--", target],
                     capture_output=True, text=True)
commits = [c for c in res.stdout.strip().splitlines() if c]
if len(commits) >= 2:
    prev = commits[1]
    data = subprocess.run(["git", "show", "%s:%s" % (prev, target)],
                          capture_output=True, text=True).stdout
    print("restored previous version from", prev[:7])
else:
    data = open(target, encoding="utf-8").read()
    print("only one commit — keeping current as base")

m = re.search(r'(<ImageView[^>]*android:id="@\+id/egg_image"[\s\S]*?>)', data)
if m:
    block = m.group(1)
    new = re.sub(r'android:layout_width="(\d+)dp"',
                 lambda mm: 'android:layout_width="%ddp"' % (int(mm.group(1)) + 8), block)
    new = re.sub(r'android:layout_height="(\d+)dp"',
                 lambda mm: 'android:layout_height="%ddp"' % (int(mm.group(1)) + 8), new)
    data = data.replace(block, new, 1)
    print("egg_image bumped +8dp on restored layout")
else:
    print("WARN: egg_image not found in restored layout")

open(target, "w", encoding="utf-8").write(data)

# ---------- 2. MainActivity: drop squish helper/call, restore contact icons ----------
ma = os.path.join(JAVA, "ui/MainActivity.java")
s = open(ma, encoding="utf-8").read()

# remove call
s = re.sub(r'\n\s*if \(ThemeManager\.MATERIAL_YOU\.equals\(ThemeManager\.getThemeId\(this\)\)\) \{\s*\n\s*squishMaterialYouAbout\(root\);\s*\n\s*\}',
           '', s)
# remove helper method (brace balanced)
pat = re.compile(r'\n    private void squishMaterialYouAbout\(View root\) \{')
m = pat.search(s)
if m:
    brace = s.find('{', m.start())
    i = brace + 1
    depth = 1
    while i < len(s) and depth > 0:
        if s[i] == '{': depth += 1
        elif s[i] == '}': depth -= 1
        i += 1
    # also eat following newline
    if i < len(s) and s[i] == '\n':
        i += 1
    s = s[:m.start()] + s[i:]
    print("removed squishMaterialYouAbout")
else:
    print("squishMaterialYouAbout not found (already removed?)")

# restore contact icon block
old_new = re.compile(
    r'int iconSize = \(int\) TypedValue\.applyDimension\(\s*TypedValue\.COMPLEX_UNIT_DIP, 40,\s*getResources\(\)\.getDisplayMetrics\(\)\);\s*im\.setLayoutParams\(new LinearLayout\.LayoutParams\(iconSize, iconSize\)\);\s*im\.setScaleType\(ImageView\.ScaleType\.FIT_CENTER\);\s*int padding = \(int\) TypedValue\.applyDimension\(\s*TypedValue\.COMPLEX_UNIT_DIP,\s*8,\s*getResources\(\)\.getDisplayMetrics\(\)\);\s*im\.setPadding\(padding, padding, padding, padding\);',
    re.S)
orig = '''im.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            int padding = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    15,
                    getResources().getDisplayMetrics());

            im.setPadding(padding, padding, padding, padding);'''
if old_new.search(s):
    s = old_new.sub(orig, s, count=1)
    print("contact icons restored to wrap_content + 15dp padding")
else:
    print("contact icon block not matched (already original?)")

if s.count("{") != s.count("}"):
    print("IMBALANCED MainActivity", s.count("{"), s.count("}")); sys.exit(1)

open(ma, "w", encoding="utf-8").write(s)

# ---------- 3. validate ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")
print("DONE")
