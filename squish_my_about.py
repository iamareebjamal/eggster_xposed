import os, re, sys, glob
import xml.etree.ElementTree as ET

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV"
RES = "app/src/main/res"

# ---------- 1. Material You egg row layout: copy of item_easter_egg + 8dp bigger icon ----------
src = os.path.join(RES, "layout/item_easter_egg.xml")
dst = os.path.join(RES, "layout/item_easter_egg_material_you.xml")
if not os.path.exists(src):
    print("ERROR: item_easter_egg.xml missing"); sys.exit(1)

xml = open(src, encoding="utf-8").read()

m = re.search(r'(<ImageView[^>]*android:id="@\+id/egg_image"[\s\S]*?>)', xml)
if m:
    block = m.group(1)
    new = re.sub(r'android:layout_width="(\d+)dp"',
                 lambda mm: 'android:layout_width="%ddp"' % (int(mm.group(1)) + 8), block)
    new = re.sub(r'android:layout_height="(\d+)dp"',
                 lambda mm: 'android:layout_height="%ddp"' % (int(mm.group(1)) + 8), new)
    xml = xml.replace(block, new, 1)
    print("item_easter_egg_material_you.xml: egg_image +8dp")
else:
    print("WARN: egg_image block not found in item_easter_egg.xml")
open(dst, "w", encoding="utf-8").write(xml)

# ---------- 2. EggAdapter: MATERIAL_YOU uses that layout ----------
ea = os.path.join(JAVA, "ui/list/EggAdapter.java")
s = open(ea, encoding="utf-8").read()

if "item_easter_egg_material_you" not in s:
    old = "int layoutRes = R.layout.item_easter_egg;"
    if old in s:
        new = """int layoutRes = R.layout.item_easter_egg;
        if (ThemeManager.MATERIAL_YOU.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_material_you;
        }"""
        s = s.replace(old, new, 1)
        print("EggAdapter: MATERIAL_YOU -> item_easter_egg_material_you")
    else:
        print("WARN: layoutRes init not found in EggAdapter")
else:
    print("EggAdapter: material you layout already wired")

if s.count("{") != s.count("}"):
    print("IMBALANCED EggAdapter", s.count("{"), s.count("}")); sys.exit(1)
open(ea, "w", encoding="utf-8").write(s)

# ---------- 3. MainActivity: squish dialog + bigger contact icons ----------
ma = os.path.join(JAVA, "ui/MainActivity.java")
s = open(ma, encoding="utf-8").read()

pat = re.compile(
    r'dialog\.getWindow\(\)\.setLayout\(\s*getResources\(\)\.getDisplayMetrics\(\)\.widthPixels\s*,\s*FrameLayout\.LayoutParams\.WRAP_CONTENT\s*\);',
    re.S)
if pat.search(s):
    s = pat.sub('''int dlgW = getResources().getDisplayMetrics().widthPixels;
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            dlgW = (int) (dlgW * 0.86f);
        }
        dialog.getWindow().setLayout(dlgW, FrameLayout.LayoutParams.WRAP_CONTENT);''', s, count=1)
    print("MainActivity: Material You dialog width -> 86%")
else:
    print("WARN: dialog setLayout pattern not matched")

needle = "ThemeManager.styleAboutDialog(root, MainActivity.this);"
if needle in s and "squishMaterialYouAbout" not in s:
    s = s.replace(needle, needle + '''
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            squishMaterialYouAbout(root);
        }''', 1)
    print("MainActivity: squish call inserted")
elif "squishMaterialYouAbout" in s:
    print("MainActivity: squish already inserted")
else:
    print("WARN: styleAboutDialog call not found")

if "private void squishMaterialYouAbout(View root)" not in s:
    helper = '''
    private void squishMaterialYouAbout(View root) {
        float d = getResources().getDisplayMetrics().density;
        int rowH = Math.round(8 * d);
        int rowW = Math.round(12 * d);

        TextView aboutTv = (TextView) root.findViewById(R.id.aboutTv);
        if (aboutTv != null) aboutTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f);
        TextView appName = (TextView) root.findViewById(R.id.appName);
        if (appName != null) appName.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f);

        TextView langRow = (TextView) root.findViewById(R.id.languageRow);
        if (langRow != null) {
            langRow.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f);
            langRow.setPadding(rowW, rowH, rowW, rowH);
        }
        TextView themeRow = (TextView) root.findViewById(R.id.themeRow);
        if (themeRow != null) {
            themeRow.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f);
            themeRow.setPadding(rowW, rowH, rowW, rowH);
        }
        View scroll = root.findViewById(R.id.scroll);
        if (scroll instanceof ViewGroup) {
            ViewGroup sg = (ViewGroup) scroll;
            int p = Math.round(10 * d);
            if (sg.getChildCount() > 0) sg.getChildAt(0).setPadding(p, p, p, p);
        }
        View contacts = root.findViewById(R.id.contactPanel);
        if (contacts != null) {
            int p = Math.round(6 * d);
            contacts.setPadding(p, p, p, p);
        }
    }
'''
    idx = s.rstrip().rfind("}")
    s = s[:idx] + helper + "\n" + s[idx:]
    print("MainActivity: squishMaterialYouAbout helper added")

old_icon = re.compile(
    r'im\.setLayoutParams\(new LinearLayout\.LayoutParams\(\s*LinearLayout\.LayoutParams\.WRAP_CONTENT,\s*LinearLayout\.LayoutParams\.WRAP_CONTENT\)\);\s*int padding = \(int\) TypedValue\.applyDimension\(\s*TypedValue\.COMPLEX_UNIT_DIP,\s*15,\s*getResources\(\)\.getDisplayMetrics\(\)\);\s*im\.setPadding\(padding, padding, padding, padding\);',
    re.S)
new_icon = '''int iconSize = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 40,
                    getResources().getDisplayMetrics());
            im.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));
            im.setScaleType(ImageView.ScaleType.FIT_CENTER);

            int padding = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    8,
                    getResources().getDisplayMetrics());
            im.setPadding(padding, padding, padding, padding);'''
if old_icon.search(s):
    s = old_icon.sub(new_icon, s, count=1)
    print("MainActivity: contact icons bigger (40dp, 8dp padding)")
else:
    print("WARN: populateContacts icon block not matched")

if s.count("{") != s.count("}"):
    print("IMBALANCED MainActivity", s.count("{"), s.count("}")); sys.exit(1)
open(ma, "w", encoding="utf-8").write(s)

# ---------- 4. validate ----------
for f in glob.glob(os.path.join(RES, "**/*.xml"), recursive=True):
    ET.parse(f)
print("all XML valid")
print("DONE")
