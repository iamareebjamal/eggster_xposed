package Boffyz.xposed.EggsterReACTV.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import Boffyz.xposed.EggsterReACTV.Egg;
import Boffyz.xposed.EggsterReACTV.EggsPoached;
import com.crossbowffs.remotepreferences.RemotePreferences;

public class XPreferenceManager {

    private SharedPreferences preferences;

    public XPreferenceManager(Context context) {
        preferences = new RemotePreferences(context, EggsPoached.PACKAGE_NAME, PreferenceManager.PREF_NAME);
    }

    public boolean isEnabled() {
        return preferences.getBoolean(PreferenceManager.ENABLED, true);
    }

    public boolean isLoggingEnable() {
        return preferences.getBoolean(PreferenceManager.LOGGING, false);
    }

    public String getEasterEgg() {
        Egg systemEgg = Egg.getSystemEgg();
        return preferences.getString(PreferenceManager.EGG_NAME, systemEgg == null ? null : systemEgg.getId());
    }
}public static boolean isLoggingEnable() {
        try {
            if (xpref == null) {
                xpref = new XSharedPreferences(BuildConfig.APPLICATION_ID, PREF_NAME);
                xpref.makeWorldReadable();
            }
            return xpref.getBoolean(KEY_ENABLE_LOGGING, false);
        } catch (Throwable t) {
            return false;
        }
    }
