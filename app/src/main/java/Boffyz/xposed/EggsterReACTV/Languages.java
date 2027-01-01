package Boffyz.xposed.EggsterReACTV;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * The language of the Screensavers pages (the rest of the app stays as it is). The choice is saved
 * here, and each Screensavers page wraps its context with wrap() so its text comes from that
 * language. Index 0 is "System default"; the other languages are named in their own language.
 *
 * To add a language: add it below, then add a res/values-XX/ folder with the translated text.
 */
public final class Languages {

    private static final String FILE = "language_prefs";
    private static final String KEY = "screensaver_language";

    /** Language tags, in the same order as the labels ("" means follow the system). */
    private static final String[] TAGS = {"", "en", "az", "ru"};

    private static final String[] NAMES = {null, "English", "Az\u0259rbaycanca", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439"};

    private Languages() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** The names shown in the picker. */
    public static String[] labels(Context context) {
        final String[] labels = new String[TAGS.length];
        labels[0] = text(context, R.string.lang_system);
        for (int i = 1; i < labels.length; i++) {
            labels[i] = NAMES[i];
        }
        return labels;
    }

    /** Which entry of labels() is chosen. */
    public static int currentIndex(Context context) {
        final String tag = prefs(context).getString(KEY, "");
        for (int i = 1; i < TAGS.length; i++) {
            if (TAGS[i].equals(tag)) {
                return i;
            }
        }
        return 0;
    }

    public static String currentLabel(Context context) {
        return labels(context)[currentIndex(context)];
    }

    /** Saves the choice. Screens must be recreated to show it. */
    public static void apply(Context context, int index) {
        prefs(context).edit()
                .putString(KEY, index <= 0 || index >= TAGS.length ? "" : TAGS[index])
                .apply();
    }

    /**
     * Resources whose text comes from the chosen language (the same object if "System default").
     * Made with Android's own createConfigurationContext, with the language forced, so it doesn't
     * depend on the phone's per-app language handling and doesn't touch the rest of the app.
     */
    public static Resources localize(Resources base, Context context) {
        final String tag = prefs(context).getString(KEY, "");
        if (tag.isEmpty()) {
            return base;
        }
        final Configuration config = new Configuration(base.getConfiguration());
        config.setLocale(new Locale(tag));
        return context.createConfigurationContext(config).getResources();
    }

    /** One piece of text in the chosen language. */
    public static String text(Context context, int resId, Object... args) {
        final Resources resources = localize(context.getResources(), context);
        return args.length == 0 ? resources.getString(resId) : resources.getString(resId, args);
    }
}
