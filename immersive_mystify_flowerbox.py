import os, sys

JAVA = "app/src/main/java/Boffyz/xposed/EggsterReACTV/screensavers"

def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(text)
    print("wrote", path)

# ---------- 1. Immersive helper ----------
write(os.path.join(JAVA, "Immersive.java"), '''package Boffyz.xposed.EggsterReACTV.screensavers;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** Hides status + navigation bars and draws under the display cutout. */
public final class Immersive {
    private Immersive() {}

    public static void apply(Activity activity) {
        if (activity == null) return;
        apply(activity.getWindow());
    }

    public static void apply(Window window) {
        if (window == null) return;

        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            View decor = window.getDecorView();
            int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN;
            decor.setSystemUiVisibility(flags);
        }

        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }
    }
}
''')

# ---------- 2. Preview activities: call after setContentView(view) ----------
def ensure_after(path, anchor, call):
    if not os.path.exists(path):
        print("skip missing", os.path.basename(path)); return
    s = open(path, encoding="utf-8").read()
    if "Immersive.apply" in s:
        print("already patched", os.path.basename(path)); return
    if anchor not in s:
        print("WARN anchor not found in", os.path.basename(path)); return
    s = s.replace(anchor, anchor + "\n        " + call, 1)
    open(path, "w", encoding="utf-8").write(s)
    print("patched", os.path.basename(path))

ensure_after(os.path.join(JAVA, "MystifyPreviewActivity.java"),
             "setContentView(view);", "Immersive.apply(this);")
ensure_after(os.path.join(JAVA, "FlowerBoxPreviewActivity.java"),
             "setContentView(view);", "Immersive.apply(this);")

# ---------- 3. Dream services: call Immersive.apply(getWindow()) ----------
def ensure_dream(path, view_class):
    if not os.path.exists(path):
        print("skip missing", os.path.basename(path)); return
    s = open(path, encoding="utf-8").read()
    if "Immersive.apply" in s:
        print("already patched", os.path.basename(path)); return
    needle = "setContentView(new %s(this));" % view_class
    if needle not in s:
        print("WARN anchor not found in", os.path.basename(path)); return
    s = s.replace(needle, needle + "\n        Immersive.apply(getWindow());", 1)
    open(path, "w", encoding="utf-8").write(s)
    print("patched", os.path.basename(path))

ensure_dream(os.path.join(JAVA, "MystifyDreamService.java"), "MystifyView")
ensure_dream(os.path.join(JAVA, "FlowerBoxDreamService.java"), "FlowerBoxView")

print("DONE")
