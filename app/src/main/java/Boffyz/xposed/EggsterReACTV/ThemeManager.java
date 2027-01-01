package Boffyz.xposed.EggsterReACTV;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ColorDrawable;
import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;

public final class ThemeManager {

    public static final String HONEYCOMB = "honeycomb";


    public static final String PREF_NAME = "theme_prefs";
    public static final String KEY_THEME = "theme";

    public static final String GINGERBREAD = "gingerbread";
    public static final String HOLO = "holo";
    public static final String HOLO_LIGHT = "holo_light";
    public static final String CYANOGENMOD = "cyanogenmod";
    public static final String MATERIAL = "material";
    public static final String MATERIAL_YOU = "material_you";
    public static final String CANDYCANE = "candycane";
    public static final String IOS6 = "ios6";
    public static final String IOS7 = "ios7";
    public static final String IOS7_DARK = "ios7_dark";

    private ThemeManager() {}

    private static String normalize(String id) {
        if (id == null || id.isEmpty()) return MATERIAL;
        if ("modern".equals(id)) return MATERIAL_YOU;
        if ("default".equals(id)) return MATERIAL;
        return id;
    }

    public static String[] labels() {
        return new String[]{
                "Gingerbread",
                "Holo",
                "Holo Light",
                "CyanogenMod Holo",
                "Material Design (default)",
                "Material You",
                "Candy Cane",
                "iOS 6 Skeuomorphic",
                "iOS 7 White",
                "iOS 7 Dark"
        ,
            "Android Honeycomb",};
    }

    public static String[] ids() {
        return new String[]{
                GINGERBREAD,
                HOLO,
                HOLO_LIGHT,
                CYANOGENMOD,
                MATERIAL,
                MATERIAL_YOU,
                CANDYCANE,
                IOS6,
                IOS7,
                IOS7_DARK
        ,
            HONEYCOMB,};
    }

    public static String getThemeId(Context context) {
        String raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_THEME, MATERIAL);
        return normalize(raw);
    }

    public static void setThemeId(Context context, String id) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_THEME, normalize(id)).apply();
    }

    public static boolean isMaterialYou(Context context) {
        return MATERIAL_YOU.equals(getThemeId(context));
    }

    /** Creates a checkbox using the Material You control on that theme and the original widget elsewhere. */
    public static android.widget.CheckBox createCheckBox(Context context) {
        if (isMaterialYou(context)) {
            return new com.google.android.material.checkbox.MaterialCheckBox(context);
        }
        return new android.widget.CheckBox(context);
    }

    public static int currentIndex(Context context) {
        String current = getThemeId(context);
        String[] all = ids();
        for (int i = 0; i < all.length; i++) {
            if (all[i].equals(current)) return i;
        }
        for (int i = 0; i < all.length; i++) {
            if (MATERIAL.equals(all[i])) return i;
        }
        return 0;
    }

    public static void apply(Activity activity) {
        if (isHoneycomb()) {
            activity.setTheme(R.style.Theme_Eggster_Honeycomb);
            return;
        }
        String id = getThemeId(activity);
        if (GINGERBREAD.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_Gingerbread);
        } else if (HOLO.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_Holo);
        } else if (HOLO_LIGHT.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_HoloLight);
        } else if (CYANOGENMOD.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_CyanogenMod);
        } else if (MATERIAL_YOU.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_MaterialYou);
            DynamicColorHelper.applyMaterialYou(activity);
        } else if (CANDYCANE.equals(id)) {
            activity.setTheme(R.style.AppTheme_NoActionBar_Candycane);
        } else if (IOS6.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_iOS6);
        } else if (IOS7.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_iOS7);
        } else if (IOS7_DARK.equals(id)) {
            activity.setTheme(R.style.Theme_Eggster_iOS7Dark);
        } else {
            activity.setTheme(R.style.Theme_Eggster_Material);
        }
    }

    /** True for both Holo variants (stock Holo Dark and Holo Light). CyanogenMod is intentionally excluded. */
    public static boolean isStockHolo(String id) {
        return HOLO.equals(id) || HOLO_LIGHT.equals(id);
    }

    /**
     * Clickable list-style rows (e.g. the screensaver hub) are declared with a ripple foreground
     * in XML. The pre-Lollipop themes had no ripple, so swap it for that theme's own pressed state.
     */
    public static void styleRow(View row) {
        if (isHoneycomb()) {
            row.setBackgroundResource(R.drawable.honeycomb_row_selector);
            return;
        }
        if (row == null) return;
        String id = getThemeId(row.getContext());
        int selector;
        if (GINGERBREAD.equals(id)) {
            selector = R.drawable.gb_row_selector;
        } else if (CYANOGENMOD.equals(id)) {
            selector = R.drawable.cm_list_selector;
        } else if (isStockHolo(id)) {
            selector = R.drawable.holo_list_selector;
        } else {
            return; // Paper / Material You / Candy Cane keep their ripple
        }
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            row.setForeground(null); // View.setForeground needs API 23; older versions ignore the attribute
        }
        row.setBackgroundResource(selector);
    }

    /**
     * Safety net for pre-Lollipop themes: removes any background (including AppCompat's ripple)
     * from checkboxes, radio buttons and switches below root. Call after the view tree is built.
     */
    public static void stripRipples(View root) {
        if (root == null) return;
        String id = getThemeId(root.getContext());
        if (!(GINGERBREAD.equals(id) || CYANOGENMOD.equals(id) || isStockHolo(id))) return;
        stripRipplesRecursive(root);
    }

    private static void stripRipplesRecursive(View v) {
        if (v instanceof android.widget.CompoundButton) {
            v.setBackground(null);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) stripRipplesRecursive(g.getChildAt(i));
        }
    }

    private static int safeColor(View view, int attr, int fallback) {
        try {
            return MaterialColors.getColor(view, attr);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static void styleToolbar(Toolbar toolbar) {
        if (isHoneycomb()) {
            toolbar.setBackgroundResource(R.drawable.honeycomb_ab_background);
            return;
        }
        if (toolbar == null) return;
        Context context = toolbar.getContext();
        String id = getThemeId(context);
        int overflowTint = Color.WHITE;

        if (GINGERBREAD.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.gb_toolbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(0f);
        } else if (HOLO.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.holo_toolbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(0f);
        } else if (HOLO_LIGHT.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.holo_light_toolbar);
            toolbar.setTitleTextColor(0xFF333333);
            toolbar.setElevation(0f);
            overflowTint = 0xFF333333;
        } else if (CYANOGENMOD.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.cm_toolbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(0f);
        } else if (MATERIAL.equals(id)) {
            // Lollipop action bars floated at 4dp.
            toolbar.setBackgroundColor(ContextCompat.getColor(context, R.color.paper_primary));
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(4f * context.getResources().getDisplayMetrics().density);
        } else if (MATERIAL_YOU.equals(id)) {
            int surface = safeColor(toolbar,
                    com.google.android.material.R.attr.colorSurface, 0xFFFEF7FF);
            int onSurface = safeColor(toolbar,
                    com.google.android.material.R.attr.colorOnSurface, 0xFF1D1B20);
            int onSurfaceVariant = safeColor(toolbar,
                    com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF49454F);
            toolbar.setBackgroundColor(surface);
            try {
                toolbar.setTitleTextAppearance(context,
                        R.style.TextAppearance_Eggster_MaterialYou_TitleLarge);
                toolbar.setSubtitleTextAppearance(context,
                        R.style.TextAppearance_Eggster_MaterialYou_TitleMedium);
            } catch (Throwable ignored) {}
            toolbar.setTitleTextColor(onSurface);
            toolbar.setElevation(0f);
            overflowTint = onSurfaceVariant;
        } else if (CANDYCANE.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.candy_toolbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(0f);
        } else if (IOS6.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.ios6_navbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(2f);
        } else if (IOS7.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.ios7_navbar);
            toolbar.setTitleTextColor(Color.BLACK);
            toolbar.setElevation(0f);
            overflowTint = 0xFF007AFF;
            try { toolbar.setTitleTextAppearance(context, R.style.TextAppearance_Eggster_iOS7_Title); } catch (Throwable ignored) {}
        } else if (IOS7_DARK.equals(id)) {
            toolbar.setBackgroundResource(R.drawable.ios7_dark_navbar);
            toolbar.setTitleTextColor(Color.WHITE);
            toolbar.setElevation(0f);
            overflowTint = Color.WHITE;
        }

        Drawable overflow = toolbar.getOverflowIcon();
        if (overflow != null) {
            overflow.setTint(overflowTint);
            toolbar.setOverflowIcon(overflow);
        }

        toolbar.setPopupTheme(getPopupTheme(context));
        if (IOS7.equals(id) || IOS7_DARK.equals(id)) {
            Drawable navIcon = toolbar.getNavigationIcon();
            if (navIcon != null) {
                navIcon.setTint(IOS7.equals(id) ? 0xFF007AFF : Color.WHITE);
                toolbar.setNavigationIcon(navIcon);
            }
        } else if (MATERIAL_YOU.equals(id)) {
            Drawable navIcon = toolbar.getNavigationIcon();
            if (navIcon != null) {
                int onSurface = safeColor(toolbar,
                        com.google.android.material.R.attr.colorOnSurface, 0xFF1D1B20);
                Drawable tinted = navIcon.mutate();
                tinted.setTint(onSurface);
                toolbar.setNavigationIcon(tinted);
            }
        }
    }

    public static void styleAboutDialog(View root, Context context) {
        if (root == null) return;
        String id = getThemeId(context);

        View scroll = root.findViewById(R.id.scroll);
        View contacts = root.findViewById(R.id.contactPanel);
        TextView langRow = (TextView) root.findViewById(R.id.languageRow);
        TextView themeRow = (TextView) root.findViewById(R.id.themeRow);

        int iconTint = 0xFFBEBEBE;

        if (GINGERBREAD.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.gb_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.gb_dialog_bg);
            if (langRow != null) { langRow.setBackgroundColor(0xFF1A1A1A); langRow.setTextColor(Color.WHITE); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFF1A1A1A); themeRow.setTextColor(Color.WHITE); }
            iconTint = 0xFFBEBEBE;
        } else if (HOLO.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.holo_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.holo_dialog_bg);
            if (langRow != null) { langRow.setBackgroundColor(0xFF111111); langRow.setTextColor(Color.WHITE); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFF111111); themeRow.setTextColor(Color.WHITE); }
            iconTint = 0xFF33B5E5;
        } else if (HOLO_LIGHT.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.holo_light_dialog_panel);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.holo_light_dialog_panel);
            if (langRow != null) { langRow.setBackgroundColor(0xFFF3F3F3); langRow.setTextColor(0xFF333333); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFFF3F3F3); themeRow.setTextColor(0xFF333333); }
            iconTint = 0xFF33B5E5;
        } else if (CYANOGENMOD.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.cm_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.cm_dialog_bg);
            if (langRow != null) { langRow.setBackgroundColor(0xFF111111); langRow.setTextColor(0xFF00B4FF); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFF111111); themeRow.setTextColor(0xFF00B4FF); }
            iconTint = 0xFF00B4FF;
        } else if (MATERIAL.equals(id)) {
            int primary = ContextCompat.getColor(context, R.color.paper_primary);
            int accent = ContextCompat.getColor(context, R.color.paper_accent);
            if (langRow != null) { langRow.setBackgroundColor(primary); langRow.setTextColor(Color.WHITE); }
            if (themeRow != null) { themeRow.setBackgroundColor(primary); themeRow.setTextColor(Color.WHITE); }
            iconTint = accent;
        } else if (MATERIAL_YOU.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.m3_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.m3_dialog_bg);
            int onSurface = safeColor(root,
                    com.google.android.material.R.attr.colorOnSurface, 0xFF1D1B20);
            int onSurfaceVariant = safeColor(root,
                    com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF49454F);
            int onSecondaryContainer = safeColor(root,
                    com.google.android.material.R.attr.colorOnSecondaryContainer, 0xFF1D192B);
            TextView appName = (TextView) root.findViewById(R.id.appName);
            if (appName != null) {
                appName.setTextAppearance(context, R.style.TextAppearance_Eggster_MaterialYou_TitleLarge);
                appName.setTextColor(onSurface);
            }
            TextView aboutTv = (TextView) root.findViewById(R.id.aboutTv);
            if (aboutTv != null) {
                aboutTv.setTextAppearance(context, R.style.TextAppearance_Eggster_MaterialYou_BodyMedium);
                aboutTv.setTextColor(onSurface);
            }
            if (langRow != null) styleM3DialogRow(langRow, onSecondaryContainer);
            if (themeRow != null) styleM3DialogRow(themeRow, onSecondaryContainer);
            iconTint = onSurfaceVariant;
        } else if (CANDYCANE.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.candy_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.candy_contact_bg);
            if (langRow != null) { langRow.setBackgroundColor(0xFFD32F2F); langRow.setTextColor(Color.WHITE); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFFD32F2F); themeRow.setTextColor(Color.WHITE); }
            iconTint = Color.WHITE;
        } else if (IOS6.equals(id)) {
            if (scroll != null) scroll.setBackgroundResource(R.drawable.ios6_dialog_bg);
            if (contacts != null) contacts.setBackgroundResource(R.drawable.ios6_dialog_bg);
            if (langRow != null) { langRow.setBackgroundColor(0xFF3A6B9E); langRow.setTextColor(Color.WHITE); }
            if (themeRow != null) { themeRow.setBackgroundColor(0xFF3A6B9E); themeRow.setTextColor(Color.WHITE); }
            iconTint = 0xFF3A6B9E;
        } else if (IOS7.equals(id)) {
            root.setBackgroundResource(R.drawable.ios7_dialog_bg);
            if (scroll != null) scroll.setBackground(null);
            if (contacts != null) contacts.setBackground(null);
            if (langRow != null) { langRow.setBackgroundColor(0x00000000); langRow.setTextColor(0xFF007AFF); }
            if (themeRow != null) { themeRow.setBackgroundColor(0x00000000); themeRow.setTextColor(0xFF007AFF); }
            TextView aboutTv = (TextView) root.findViewById(R.id.aboutTv);
            if (aboutTv != null) aboutTv.setTextColor(0xFF000000);
            iconTint = 0xFF007AFF;
        } else if (IOS7_DARK.equals(id)) {
            root.setBackgroundResource(R.drawable.ios7_dark_dialog_bg);
            if (scroll != null) scroll.setBackground(null);
            if (contacts != null) contacts.setBackground(null);
            if (langRow != null) { langRow.setBackgroundColor(0x00000000); langRow.setTextColor(0xFF0A84FF); }
            if (themeRow != null) { themeRow.setBackgroundColor(0x00000000); themeRow.setTextColor(0xFF0A84FF); }
            TextView aboutTv = (TextView) root.findViewById(R.id.aboutTv);
            if (aboutTv != null) aboutTv.setTextColor(0xFFFFFFFF);
            iconTint = 0xFF0A84FF;
        }

        if (contacts instanceof LinearLayout) {
            LinearLayout ll = (LinearLayout) contacts;
            for (int i = 0; i < ll.getChildCount(); i++) {
                View child = ll.getChildAt(i);
                if (child instanceof ImageView) {
                    ((ImageView) child).setColorFilter(iconTint);
                }
            }
        }
    }

    public static void killIosRipples(View root) {
        if (root == null) return;
        String id = getThemeId(root.getContext());
        if (IOS6.equals(id) || IOS7.equals(id) || IOS7_DARK.equals(id)) {
            killRipplesRecursive(root);
        }
    }

    private static void killRipplesRecursive(View v) {
        if (v == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            v.setForeground(null);
        }
        android.graphics.drawable.Drawable bg = v.getBackground();
        if (bg instanceof android.graphics.drawable.RippleDrawable) {
            ((android.graphics.drawable.RippleDrawable) bg).setColor(
                    android.content.res.ColorStateList.valueOf(0x00000000));
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                killRipplesRecursive(g.getChildAt(i));
            }
        }
    }




    public static void styleIosGroupedHeaders(View root) {
        if (root == null) return;
        String id = getThemeId(root.getContext());
        if (!IOS7.equals(id) && !IOS7_DARK.equals(id)) return;
        styleHeadersRecursive(root, IOS7_DARK.equals(id));
    }

    private static void styleHeadersRecursive(View v, boolean dark) {
        if (v instanceof TextView) {
            Object tag = v.getTag();
            if ("ios_section_header".equals(tag)) {
                TextView tv = (TextView) v;
                tv.setText(tv.getText().toString().toUpperCase());
                tv.setTextSize(13);
                if (dark) {
                    tv.setTextColor(0xFF8E8E93);
                    tv.setBackgroundColor(0x00000000);
                } else {
                    tv.setTextColor(0xFF6D6D72);
                    tv.setBackgroundResource(R.drawable.ios7_group_header_bg);
                }
                int pad = Math.round(16 * tv.getResources().getDisplayMetrics().density);
                tv.setPadding(pad, pad / 2, pad, pad / 2);
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) styleHeadersRecursive(g.getChildAt(i), dark);
        }
    }


    public static void styleAboutRipple(View root) {
        if (root == null) return;
        String id = getThemeId(root.getContext());
        if (!HOLO.equals(id)) return;
        int rippleColor = 0x4033B5E5;
        applyRipple(root.findViewById(R.id.imageView), rippleColor, false);
        applyRipple(root.findViewById(R.id.aboutTv), rippleColor, false);
        applyRipple(root.findViewById(R.id.languageRow), rippleColor, true);
        applyRipple(root.findViewById(R.id.themeRow), rippleColor, true);
        View contacts = root.findViewById(R.id.contactPanel);
        if (contacts instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) contacts;
            for (int i = 0; i < g.getChildCount(); i++) applyRipple(g.getChildAt(i), rippleColor, false);
        }
    }

    private static void applyRipple(View v, int rippleColor, boolean keepBackground) {
        if (v == null) return;
        if (android.os.Build.VERSION.SDK_INT < 21) return;
        android.graphics.drawable.Drawable existing = keepBackground ? v.getBackground() : null;
        RippleDrawable rd = new RippleDrawable(
                ColorStateList.valueOf(rippleColor),
                existing,
                new ColorDrawable(0xFFFFFFFF));
        v.setBackground(rd);
    }


    public static int getPopupTheme(Context context) {
        String id = getThemeId(context);
        if (HOLO.equals(id) || CYANOGENMOD.equals(id) || GINGERBREAD.equals(id)
                || IOS7_DARK.equals(id) || MATERIAL.equals(id)) {
            return R.style.ThemeOverlay_Eggster_Popup_Holo;
        }
        if (HOLO_LIGHT.equals(id) || IOS6.equals(id) || IOS7.equals(id)
                || CANDYCANE.equals(id)) {
            return R.style.ThemeOverlay_AppCompat_Light;
        }
        if (MATERIAL_YOU.equals(id)) {
            return R.style.ThemeOverlay_Eggster_MaterialYou_Popup;
        }
        return R.style.ThemeOverlay_Eggster_Popup_Holo;
    }

    private static void styleM3DialogRow(TextView row, int textColor) {
        row.setBackgroundResource(R.drawable.m3_dialog_row_bg);
        row.setTextAppearance(row.getContext(), R.style.TextAppearance_Eggster_MaterialYou_LabelLarge);
        row.setTextColor(textColor);
        float density = row.getResources().getDisplayMetrics().density;
        int marginH = Math.round(12 * density);
        int marginBottom = Math.round(8 * density);
        ViewGroup.LayoutParams lp = row.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
            mlp.setMargins(marginH, 0, marginH, marginBottom);
            row.setLayoutParams(mlp);
        }
        row.setMinimumHeight(Math.round(48 * density));
    }


    public static boolean isHoneycomb() {
        return HONEYCOMB.equals(getTheme());
    }
}
