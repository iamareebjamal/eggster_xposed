package Boffyz.xposed.EggsterReACTV;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;

/**
 * Applies Material You dynamic colors when the system provides a working Monet palette,
 * and falls back to the theme's own explicit light/dark palette when it doesn't.
 *
 * The GSI case: DynamicColors.applyToActivityIfAvailable() overlays wallpaper-derived
 * values even when the ROM's tonal resources are broken (e.g. system_neutral1_900 == 0),
 * which can turn colorOnSurface into black on dark surfaces, or break any of the other
 * role pairs. We validate the complete set of role pairs the app and Material components
 * rely on (text >= 4.5:1, non-text accents >= 3:1) and re-apply the explicit safe overlay
 * when anything is missing or fails.
 *
 * Fallback idea adapted from hushenghao/AndroidEasterEggs (Apache 2.0).
 */
public final class DynamicColorHelper {
    private static final double MIN_TEXT_CONTRAST = 4.5;
    private static final double MIN_ACCENT_CONTRAST = 3.0;

    private DynamicColorHelper() {}

    public static void applyMaterialYou(Activity activity) {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                DynamicColors.applyToActivityIfAvailable(activity);
            } catch (Throwable ignored) {}
        }
        if (!hasUsablePalette(activity)) {
            try {
                activity.getTheme().applyStyle(
                        R.style.ThemeOverlay_Eggster_MaterialYou_Safe, true);
            } catch (Throwable ignored) {}
        }
    }

    public static boolean isNight(Context context) {
        int mask = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Checks that every core M3 role is present/opaque and that every foreground/background
     * pairing used by the app and Material widgets keeps accessible contrast.
     */
    private static boolean hasUsablePalette(Context context) {
        try {
            int primary = role(context, R.attr.colorPrimary);
            int onPrimary = role(context, com.google.android.material.R.attr.colorOnPrimary);
            int primaryContainer = role(context, com.google.android.material.R.attr.colorPrimaryContainer);
            int onPrimaryContainer = role(context, com.google.android.material.R.attr.colorOnPrimaryContainer);

            int secondary = role(context, com.google.android.material.R.attr.colorSecondary);
            int onSecondary = role(context, com.google.android.material.R.attr.colorOnSecondary);
            int secondaryContainer = role(context, com.google.android.material.R.attr.colorSecondaryContainer);
            int onSecondaryContainer = role(context, com.google.android.material.R.attr.colorOnSecondaryContainer);

            int tertiary = role(context, com.google.android.material.R.attr.colorTertiary);
            int onTertiary = role(context, com.google.android.material.R.attr.colorOnTertiary);
            int tertiaryContainer = role(context, com.google.android.material.R.attr.colorTertiaryContainer);
            int onTertiaryContainer = role(context, com.google.android.material.R.attr.colorOnTertiaryContainer);

            int error = role(context, R.attr.colorError);
            int onError = role(context, com.google.android.material.R.attr.colorOnError);
            int errorContainer = role(context, com.google.android.material.R.attr.colorErrorContainer);
            int onErrorContainer = role(context, com.google.android.material.R.attr.colorOnErrorContainer);

            int background = MaterialColors.getColor(context, android.R.attr.colorBackground, 0);
            int onBackground = role(context, com.google.android.material.R.attr.colorOnBackground);
            int surface = role(context, com.google.android.material.R.attr.colorSurface);
            int onSurface = role(context, com.google.android.material.R.attr.colorOnSurface);
            int surfaceVariant = role(context, com.google.android.material.R.attr.colorSurfaceVariant);
            int onSurfaceVariant = role(context, com.google.android.material.R.attr.colorOnSurfaceVariant);
            int surfaceDim = role(context, com.google.android.material.R.attr.colorSurfaceDim);
            int surfaceBright = role(context, com.google.android.material.R.attr.colorSurfaceBright);
            int containerLowest = role(context, com.google.android.material.R.attr.colorSurfaceContainerLowest);
            int containerLow = role(context, com.google.android.material.R.attr.colorSurfaceContainerLow);
            int container = role(context, com.google.android.material.R.attr.colorSurfaceContainer);
            int containerHigh = role(context, com.google.android.material.R.attr.colorSurfaceContainerHigh);
            int containerHighest = role(context, com.google.android.material.R.attr.colorSurfaceContainerHighest);

            int inverseSurface = role(context, com.google.android.material.R.attr.colorSurfaceInverse);
            int inverseOnSurface = role(context, com.google.android.material.R.attr.colorOnSurfaceInverse);
            int inversePrimary = role(context, com.google.android.material.R.attr.colorPrimaryInverse);
            int outline = role(context, com.google.android.material.R.attr.colorOutline);
            int outlineVariant = role(context, com.google.android.material.R.attr.colorOutlineVariant);

            int[] roles = {
                    primary, onPrimary, primaryContainer, onPrimaryContainer,
                    secondary, onSecondary, secondaryContainer, onSecondaryContainer,
                    tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
                    error, onError, errorContainer, onErrorContainer,
                    background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
                    surfaceDim, surfaceBright, containerLowest, containerLow, container,
                    containerHigh, containerHighest, inverseSurface, inverseOnSurface,
                    inversePrimary, outline, outlineVariant
            };
            for (int color : roles) {
                if (Color.alpha(color) != 0xFF) return false;
            }

            if (!contrast(onPrimary, primary, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onPrimaryContainer, primaryContainer, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onSecondary, secondary, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onSecondaryContainer, secondaryContainer, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onTertiary, tertiary, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onTertiaryContainer, tertiaryContainer, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onError, error, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onErrorContainer, errorContainer, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onBackground, background, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onSurface, surface, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onSurfaceVariant, surface, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(onSurfaceVariant, surfaceVariant, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(inverseOnSurface, inverseSurface, MIN_TEXT_CONTRAST)) return false;
            if (!contrast(inversePrimary, inverseSurface, MIN_TEXT_CONTRAST)) return false;

            int[] surfaces = {
                    surface, surfaceDim, surfaceBright, surfaceVariant,
                    containerLowest, containerLow, container, containerHigh, containerHighest
            };
            for (int bg : surfaces) {
                if (!contrast(onSurface, bg, MIN_TEXT_CONTRAST)) return false;
                if (!contrast(onSurfaceVariant, bg, MIN_TEXT_CONTRAST)) return false;
            }

            // Non-text accents / controls placed directly on a surface.
            int[] accents = {primary, secondary, tertiary, error, outline};
            for (int accent : accents) {
                if (!contrast(accent, surface, MIN_ACCENT_CONTRAST)) return false;
                if (!contrast(accent, containerLow, MIN_ACCENT_CONTRAST)) return false;
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static int role(Context context, int attr) {
        return MaterialColors.getColor(context, attr, 0);
    }

    private static boolean contrast(int fg, int bg, double minRatio) {
        double l1 = luminance(bg);
        double l2 = luminance(fg);
        double ratio = (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
        return ratio >= minRatio;
    }

    private static double luminance(int color) {
        double r = linearize(Color.red(color) / 255.0);
        double g = linearize(Color.green(color) / 255.0);
        double b = linearize(Color.blue(color) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
