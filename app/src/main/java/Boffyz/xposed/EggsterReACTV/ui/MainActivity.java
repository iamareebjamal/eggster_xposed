package Boffyz.xposed.EggsterReACTV.ui;
import android.view.ViewGroup;
import android.graphics.drawable.Drawable;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuff;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.Bitmap;

import android.app.Dialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.TypedArray;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;

import Boffyz.xposed.EggsterReACTV.ThemeManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import androidx.vectordrawable.graphics.drawable.VectorDrawableCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import android.util.TypedValue;
import android.view.*;
import android.widget.*;

import Boffyz.xposed.EggsterReACTV.BuildConfig;
import Boffyz.xposed.EggsterReACTV.Egg;
import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.preferences.PreferenceManager;
import Boffyz.xposed.EggsterReACTV.ui.list.Contact;
import Boffyz.xposed.EggsterReACTV.ui.list.EggAdapter;

import de.psdev.licensesdialog.LicensesDialog;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ListView eggList;
    private int ayy; // lmao
    private int iconTaps;
    private static boolean lineageCustomRevealed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);

        // Earlier versions switched the whole app's language. Clear that once: the language now
        // only applies to the Screensavers (and the About text).
        final android.content.SharedPreferences langPrefs =
                getSharedPreferences("language_prefs", MODE_PRIVATE);

        if (!langPrefs.getBoolean("app_locale_reset", false)) {
            langPrefs.edit().putBoolean("app_locale_reset", true).apply();
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.getEmptyLocaleList());
        }

        if (langPrefs.getBoolean("reopen_about", false)) {
            langPrefs.edit().remove("reopen_about").apply();
            getWindow().getDecorView().post(new Runnable() {
                @Override
                public void run() {
                    showAbout(); // so the new language is visible right away
                }
            });
        }

        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            setContentView(R.layout.activity_main_material_you);
        } else {
            setContentView(R.layout.activity_main);
        }
        ThemeManager.killIosRipples(getWindow().getDecorView());
        getWindow().getDecorView().post(new Runnable() { @Override public void run() { ThemeManager.killIosRipples(getWindow().getDecorView()); } });

        handleOldPreferences();

        Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
        toolbar.setPopupTheme(ThemeManager.getPopupTheme(this));
        setSupportActionBar(toolbar);

        String themeId = ThemeManager.getThemeId(this);
        ThemeManager.styleToolbar(toolbar);

        eggList = (ListView) findViewById(R.id.egg_list);
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            try {
                int surface = com.google.android.material.color.MaterialColors.getColor(
                        eggList, com.google.android.material.R.attr.colorSurface);
                eggList.setBackgroundColor(surface);
            } catch (Throwable ignored) {
            }
        }

        if (ThemeManager.GINGERBREAD.equals(themeId)) {
            eggList.setSelector(R.drawable.gb_list_selector);
        }

        if (ThemeManager.IOS6.equals(ThemeManager.getThemeId(this))) {
            eggList.setBackgroundColor(0xFFE8E8E8);
        } else if (ThemeManager.IOS7.equals(ThemeManager.getThemeId(this))) {
            eggList.setBackgroundResource(R.drawable.ios7_grouped_bg);
        } else if (ThemeManager.IOS7_DARK.equals(ThemeManager.getThemeId(this))) {
            eggList.setBackgroundColor(0xFF000000);
        }
        ArrayList<Egg> eggs = new ArrayList<>();

        for (Egg e : Egg.values()) {
            if (e != Egg.LINEAGE) {
                eggs.add(e);
            }
        }

        final EggAdapter eggAdapter = new EggAdapter(this, eggs);


        // "Extras" section (banner) at the bottom of the list
        int footerLayout = ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))
                ? R.layout.extras_footer_material_you
                : R.layout.extras_footer;
        View extrasFooter = getLayoutInflater().inflate(
                footerLayout, eggList, false);

        eggList.addFooterView(extrasFooter, null, false);

        setupExtrasLineage(extrasFooter, eggAdapter);

        ((TextView) extrasFooter.findViewById(
                R.id.extras_screensavers_title_text))
                .setText(Boffyz.xposed.EggsterReACTV.Languages.text(
                        MainActivity.this,
                        R.string.extras_screensavers_title));

        ((TextView) extrasFooter.findViewById(
                R.id.extras_screensavers_summary_text))
                .setText(Boffyz.xposed.EggsterReACTV.Languages.text(
                        MainActivity.this,
                        R.string.extras_screensavers_summary));

        extrasFooter.findViewById(R.id.extras_screensavers)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(
                                MainActivity.this,
                                Boffyz.xposed.EggsterReACTV.screensavers.ScreensaversActivity.class));
                    }
                });

        eggList.setAdapter(eggAdapter);

        handleActivation();
        handleWarnings();
    }

    private CompoundButton.OnCheckedChangeListener lineageListener;

    /** The LineageOS row in Extras: tap the logo to open it, flip the switch to use it as the egg. */

    private CompoundButton getLineageSwitch(View footer) {
        CompoundButton sw = (CompoundButton) footer.findViewById(R.id.extras_lineage_select);
        String id = ThemeManager.getThemeId(this);
        boolean ios = ThemeManager.IOS6.equals(id)
                || ThemeManager.IOS7.equals(id)
                || ThemeManager.IOS7_DARK.equals(id);
        if (ios && sw != null && !(sw instanceof Boffyz.xposed.EggsterReACTV.ui.IosSwitch)) {
            SwitchCompat old = (SwitchCompat) sw;
            Boffyz.xposed.EggsterReACTV.ui.IosSwitch replacement =
                    new Boffyz.xposed.EggsterReACTV.ui.IosSwitch(this);
            replacement.setId(R.id.extras_lineage_select);
            replacement.setLayoutParams(old.getLayoutParams());
            replacement.setChecked(old.isChecked());
            replacement.setEnabled(old.isEnabled());
            ViewGroup parent = (ViewGroup) old.getParent();
            int idx = parent.indexOfChild(old);
            parent.removeView(old);
            parent.addView(replacement, idx);
            sw = replacement;
        }
        return sw;
    }

    private void setupExtrasLineage(View footer, final EggAdapter adapter) {

        final CompoundButton lineageSwitch = getLineageSwitch(footer);

        final View row = footer.findViewById(R.id.extras_lineage);

        final ImageView lineageImage = (ImageView) footer.findViewById(R.id.extras_lineage_image);
        final TextView lineageTitle = (TextView) footer.findViewById(R.id.extras_lineage_title);

        applyLineageReveal(lineageImage, lineageTitle);

        lineageImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (lineageCustomRevealed) {
                    startActivity(new Intent(MainActivity.this,
                            Boffyz.xposed.EggsterReACTV.eggs.lineage.custom.CustomLineageActivity.class));
                } else {
                    startActivity(new Intent(MainActivity.this,
                            Boffyz.xposed.EggsterReACTV.eggs.lineage.PlatLogoActivity.class));
                }
            }
        });

        View.OnLongClickListener reveal = new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                lineageCustomRevealed = true;
                applyLineageReveal(lineageImage, lineageTitle);
                return true;
            }
        };
        lineageImage.setOnLongClickListener(reveal);
        row.setOnLongClickListener(reveal);

        if (!PreferenceManager.isModuleActive()) {
            lineageSwitch.setEnabled(false);
            return;
        }

        lineageSwitch.setEnabled(true);

        lineageListener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(
                    CompoundButton button, boolean checked) {

                PreferenceManager pm =
                        new PreferenceManager(MainActivity.this);

                if (checked) {
                    pm.setEnabled(true);
                    pm.setEasterEgg(Egg.LINEAGE);
                } else {
                    pm.setEnabled(false);
                }

                adapter.setSelected(
                        checked ? Egg.LINEAGE.getId() : null);
            }
        };

        lineageSwitch.setChecked(
                Egg.LINEAGE.getId().equals(
                        new PreferenceManager(this).getEasterEgg()));

        lineageSwitch.setOnCheckedChangeListener(lineageListener);

        // picking an egg in the main list switches this one off, and vice versa
        adapter.setSelectionListener(new EggAdapter.SelectionListener() {
            @Override
            public void onSelectionChanged(String selectedId) {

                lineageSwitch.setOnCheckedChangeListener(null);

                lineageSwitch.setChecked(
                        Egg.LINEAGE.getId().equals(selectedId));

                lineageSwitch.setOnCheckedChangeListener(lineageListener);
            }
        });

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                lineageSwitch.toggle();
            }
        });
    }

    private void applyLineageReveal(ImageView image, TextView title) {
        if (image == null || title == null) return;
        if (lineageCustomRevealed) {
            title.setText("???");
            Bitmap outlined = getOutlinedLineageIcon();
            if (outlined != null) {
                image.setImageBitmap(outlined);
                image.clearColorFilter();
            } else {
                image.setImageResource(R.drawable.custom_lineage_icon);
                image.setColorFilter(0xFF000000);
            }
        } else {
            title.setText(R.string.extras_lineage_title);
            image.setImageResource(R.drawable.logo_lineage);
            image.clearColorFilter();
        }
    }

private static Bitmap outlinedLineageIconCache;
    private Bitmap getOutlinedLineageIcon() {
        if (outlinedLineageIconCache != null) return outlinedLineageIconCache;
        try {
            Drawable d = getResources().getDrawable(R.drawable.custom_lineage_icon, getTheme());
            int w = Math.max(1, d.getIntrinsicWidth());
            int h = Math.max(1, d.getIntrinsicHeight());
            int max = 128;
            float scale = Math.min((float) max / w, (float) max / h);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap src = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(src);
            d.setBounds(0, 0, bw, bh);
            d.draw(c);
            int pad = Math.max(2, Math.round(2 * getResources().getDisplayMetrics().density));
            Bitmap out = Bitmap.createBitmap(bw + pad * 2, bh + pad * 2, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint white = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            white.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            Paint black = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            black.setColorFilter(new PorterDuffColorFilter(0xFF000000, PorterDuff.Mode.SRC_IN));
            int step = Math.max(1, pad / 2);
            for (int dx = -pad; dx <= pad; dx += step) {
                for (int dy = -pad; dy <= pad; dy += step) {
                    if (dx == 0 && dy == 0) continue;
                    oc.drawBitmap(src, pad + dx, pad + dy, white);
                }
            }
            oc.drawBitmap(src, pad, pad, black);
            outlinedLineageIconCache = out;
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private boolean isAppInstalled(String uri) {

        PackageManager pm = getPackageManager();
        boolean app_installed;

        try {
            pm.getPackageInfo(uri, PackageManager.GET_ACTIVITIES);
            app_installed = true;
        } catch (PackageManager.NameNotFoundException e) {
            app_installed = false;
        }

        return app_installed;
    }

    private void handleActivation() {

        if (!PreferenceManager.isModuleActive()) {

            Snackbar snackbar = Snackbar.make(
                    eggList,
                    R.string.xposed_not_enabled,
                    Snackbar.LENGTH_INDEFINITE);

            PackageManager packageManager = getPackageManager();

            final Intent intent = new Intent(
                    "de.robv.android.xposed.installer.OPEN_SECTION");

            intent.setPackage("de.robv.android.xposed.installer");
            intent.putExtra("section", "modules");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            List activities = packageManager.queryIntentActivities(
                    intent,
                    PackageManager.MATCH_DEFAULT_ONLY);

            boolean isIntentSafe = activities.size() > 0;

            if (isIntentSafe) {
                snackbar.setAction(
                        R.string.xposed_enable,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                startActivity(intent);
                            }
                        });
            }

            snackbar.show();
        }
    }

    private void handleWarnings() {

        // Warning 1 : Android N-ify module
        final PreferenceManager pref = new PreferenceManager(this);

        if (isAppInstalled("tk.wasdennnoch.androidn_ify")
                && !pref.hasWarned()) {

            AlertDialog.Builder alert = dialogBuilder();

            alert.setTitle(R.string.warn_title);
            alert.setMessage(R.string.warn_message);

            alert.setPositiveButton(
                    R.string.warn_idk,
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(
                                DialogInterface dialogInterface, int i) {
                            pref.setWarned(false);
                        }
                    });

            alert.setNegativeButton(
                    R.string.warn_got_it,
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(
                                DialogInterface dialogInterface, int i) {
                            pref.setWarned(true);
                        }
                    });

            alert.show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main, menu);

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        // Handle item selection (if/else: R.id values aren't constants in AGP 8+, so no switch)
        int id = item.getItemId();

        if (id == R.id.egg) {
            startActivity(new Intent(
                    android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS));
            return true;

        } else if (id == R.id.licences) {
            showLicenses();
            return true;

        } else if (id == R.id.about) {
            showAbout();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    /** The "Screensaver language" row in the About dialog (see Languages). */
    private void setupLanguageRow(View root, final android.app.Dialog dialog) {

        final TextView row =
                (TextView) root.findViewById(R.id.languageRow);

        row.setText(Boffyz.xposed.EggsterReACTV.Languages.text(
                MainActivity.this,
                R.string.lang_row,
                Boffyz.xposed.EggsterReACTV.Languages.currentLabel(MainActivity.this)));

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                dialogBuilder()
                        .setTitle(Boffyz.xposed.EggsterReACTV.Languages.text(
                                MainActivity.this,
                                R.string.lang_dialog_title))

                        .setSingleChoiceItems(
                                Boffyz.xposed.EggsterReACTV.Languages.labels(MainActivity.this),
                                Boffyz.xposed.EggsterReACTV.Languages.currentIndex(MainActivity.this),

                                new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(
                                            android.content.DialogInterface picker,
                                            int which) {

                                        picker.dismiss();
                                        dialog.dismiss();

                                        Boffyz.xposed.EggsterReACTV.Languages.apply(
                                                MainActivity.this, which);

                                        getSharedPreferences(
                                                "language_prefs", MODE_PRIVATE)
                                                .edit()
                                                .putBoolean("reopen_about", true)
                                                .apply();

// language
Toast.makeText(
        getApplicationContext(),
        Boffyz.xposed.EggsterReACTV.Languages.text(
                MainActivity.this,
                R.string.lang_toast,
                Boffyz.xposed.EggsterReACTV.Languages.currentLabel(MainActivity.this)),
        Toast.LENGTH_SHORT).show();

                                        recreate();
                                    }
                                })
                        .show();
            }
        });
    }

    private void setupThemeRow(View root, final Dialog dialog) {

        final TextView row = (TextView) root.findViewById(R.id.themeRow);

        row.setText("Theme: " + ThemeManager.labels()[ThemeManager.currentIndex(this)]);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                dialogBuilder()
                        .setTitle("Theme")
                        .setSingleChoiceItems(
                                ThemeManager.labels(),
                                ThemeManager.currentIndex(MainActivity.this),
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface picker, int which) {

                                        picker.dismiss();
                                        dialog.dismiss();

                                        ThemeManager.setThemeId(
                                                MainActivity.this,
                                                ThemeManager.ids()[which]);

                                        recreate();
                                    }
                                })
                        .show();
            }
        });
    }

    private void showAbout() {

        ayy = 0;
        iconTaps = 0;

        final View root = getLayoutInflater().inflate(
                R.layout.about, null);

        // App Name
        ((TextView) root.findViewById(R.id.appName))
                .setText(getString(R.string.app_name)
                        + " " + BuildConfig.VERSION_NAME);

        root.findViewById(R.id.aboutTv)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {

                        TextView tv = (TextView) view;

                        if (ayy < 3)
                            tv.setText(tv.getText()
                                    + "\n\nthe plush on top of this text is a meowth plush from Japan");
                        else if (ayy == 3)
                            tv.setText(tv.getText()
                                    + "\n\nbro");

                        ayy++;

                        ((ScrollView) root.findViewById(R.id.scroll))
                                .fullScroll(View.FOCUS_DOWN);
                    }
                });

        // custom easter egg based on ICS 
        root.findViewById(R.id.imageView)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {

                        iconTaps++;

                        if (iconTaps >= 6) {
                            iconTaps = 0;

                            startActivity(new Intent(
                                    MainActivity.this,
                                    Boffyz.xposed.EggsterReACTV.eggs.custom.CustomLogoActivity.class));
                        }
                    }
                });

        populateContacts(root);

        Dialog dialog = new Dialog(this);

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        dialog.getWindow().setBackgroundDrawable(
                new ColorDrawable(android.graphics.Color.TRANSPARENT));

        dialog.setContentView(root);

        ThemeManager.styleAboutDialog(root, MainActivity.this);
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            squishMaterialYouAbout(root);
        }
        ThemeManager.styleAboutRipple(root);

        int dlgW = getResources().getDisplayMetrics().widthPixels;
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(this))) {
            dlgW = (int) (dlgW * 0.86f);
        }
        dialog.getWindow().setLayout(dlgW, FrameLayout.LayoutParams.WRAP_CONTENT);

        ((TextView) root.findViewById(R.id.aboutTv))
                .setText(Boffyz.xposed.EggsterReACTV.Languages.text(
                        this, R.string.app_about));

        setupLanguageRow(root, dialog);
        setupThemeRow(root, dialog);
        dialog.show();
    }

    private void populateContacts(View view) {

        LinearLayout contactPanel =
                (LinearLayout) view.findViewById(R.id.contactPanel);

        Contact[] contacts = Contact.getContacts();

        for (Contact c : contacts) {

            ImageView im = new ImageView(getApplicationContext());

            im.setImageDrawable(
                    VectorDrawableCompat.create(getResources(), c.resId, null));

            int iconSize = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 40,
                    getResources().getDisplayMetrics());
            im.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));
            im.setScaleType(ImageView.ScaleType.FIT_CENTER);

            int padding = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    8,
                    getResources().getDisplayMetrics());
            im.setPadding(padding, padding, padding, padding);

            setBorderlessBackground(im);
            setClickHandlers(im, c);

            contactPanel.addView(im);
        }
    }

    private void setClickHandlers(View view, final Contact c) {

        view.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View view) {

                Toast.makeText(
                        MainActivity.this,
                        Boffyz.xposed.EggsterReACTV.Languages.text(
                                MainActivity.this,
                                c.descriptionRes),
                        Toast.LENGTH_SHORT).show();

                return false;
            }
        });

        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                String url = c.url;
                Intent i;

                if (url.startsWith("mailto:")) {

                    String mail = url.replaceFirst("mailto:", "");

                    i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_EMAIL, mail);
                    i.putExtra(Intent.EXTRA_SUBJECT, "Eggster Dev Request");

                } else {

                    i = new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(url));
                }

                try {
                    startActivity(i);
                } catch (ActivityNotFoundException ane) {

                    Toast.makeText(
                            getApplicationContext(),
                            R.string.no_app_handles,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void setBorderlessBackground(View view) {

        int[] attrs = new int[]{R.attr.selectableItemBackground};

        TypedArray typedArray = obtainStyledAttributes(attrs);

        int backgroundResource = typedArray.getResourceId(0, 0);

        view.setBackgroundResource(backgroundResource);
        view.setClickable(true);

        typedArray.recycle();
    }

    private void showLicenses() {
        final StringBuilder html = new StringBuilder();
        try {
            org.xmlpull.v1.XmlPullParser parser = android.util.Xml.newPullParser();
            parser.setInput(getResources().openRawResource(R.raw.notices), null);
            int event = parser.getEventType();
            String name = null, copyright = null, license = null, url = null;
            while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                    String tag = parser.getName();
                    if ("notice".equals(tag)) {
                        name = copyright = license = url = null;
                    } else if ("name".equals(tag)) {
                        name = parser.nextText();
                    } else if ("copyright".equals(tag)) {
                        copyright = parser.nextText();
                    } else if ("license".equals(tag)) {
                        license = parser.nextText();
                    } else if ("url".equals(tag)) {
                        url = parser.nextText();
                    }
                } else if (event == org.xmlpull.v1.XmlPullParser.END_TAG
                        && "notice".equals(parser.getName())) {
                    if (name != null && name.length() > 0) {
                        html.append("<p><b>").append(escapeHtml(name)).append("</b><br>");
                        if (copyright != null && copyright.length() > 0)
                            html.append(escapeHtml(copyright)).append("<br>");
                        if (license != null && license.length() > 0)
                            html.append(escapeHtml(license)).append("<br>");
                        if (url != null && url.length() > 0) {
                            String u = escapeHtml(url);
                            html.append("<a href='").append(u).append("'>").append(u).append("</a>");
                        }
                        html.append("</p>");
                    }
                }
                event = parser.next();
            }
        } catch (Exception e) {
            html.append("<p>Could not load notices: ").append(escapeHtml(String.valueOf(e.getMessage()))).append("</p>");
        }
        CharSequence formatted = androidx.core.text.HtmlCompat.fromHtml(
                html.toString(), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY);
        AlertDialog dlg = dialogBuilder()
                .setTitle("Licences")
                .setMessage(formatted)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dlg.show();
        TextView msg = dlg.findViewById(android.R.id.message);
        if (msg != null) {
            msg.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        }
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;");
    }

    private void handleOldPreferences() {

        SharedPreferences pref = getSharedPreferences(
                "ver_info", Context.MODE_PRIVATE);

        int ver = pref.getInt("version", 0);

        if (ver < 11) {
            new PreferenceManager(getApplicationContext()).clear();
        }

        pref.edit()
                .putInt("version", BuildConfig.VERSION_CODE)
                .commit();
    }
private AlertDialog.Builder dialogBuilder() {
        String id = ThemeManager.getThemeId(this);
        if (ThemeManager.MATERIAL_YOU.equals(id)) {
            return new MaterialAlertDialogBuilder(this);
        }
        if (ThemeManager.HOLO.equals(id) || ThemeManager.CYANOGENMOD.equals(id)) {
            return new HoloAlertDialogBuilder(this);
        }
        return new AlertDialog.Builder(this);
    }

    private static class HoloAlertDialogBuilder extends AlertDialog.Builder {
        HoloAlertDialogBuilder(Context context) { super(context); }

        @Override
        public AlertDialog show() {
            AlertDialog dialog = super.show();
            if (dialog != null) applyTitleDivider(dialog);
            return dialog;
        }

        private void applyTitleDivider(AlertDialog dialog) {
            try {
                Context ctx = dialog.getContext();
                float d = ctx.getResources().getDisplayMetrics().density;
                int dividerId = ctx.getResources().getIdentifier(
                        "titleDivider", "id", "androidx.appcompat");
                View divider = dividerId != 0 ? dialog.findViewById(dividerId) : null;
                if (divider == null) {
                    dividerId = ctx.getResources().getIdentifier(
                            "titleDivider", "id", "android");
                    if (dividerId != 0) divider = dialog.findViewById(dividerId);
                }
                if (divider != null) {
                    divider.setBackgroundColor(0xFF33B5E5);
                    ViewGroup.LayoutParams lp = divider.getLayoutParams();
                    if (lp != null) {
                        lp.height = Math.max(1, Math.round(2 * d));
                        divider.setLayoutParams(lp);
                    }
                    divider.setVisibility(View.VISIBLE);
                }
            } catch (Throwable ignored) {}
        }
    }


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

}
