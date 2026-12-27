package Boffyz.xposed.EggsterReACTV.ui.list;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import androidx.appcompat.widget.SwitchCompat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import Boffyz.xposed.EggsterReACTV.Egg;
import Boffyz.xposed.EggsterReACTV.R;
import Boffyz.xposed.EggsterReACTV.preferences.PreferenceManager;
import Boffyz.xposed.EggsterReACTV.ThemeManager;
import java.util.ArrayList;

public class EggAdapter extends ArrayAdapter<Egg> {

    private Context context;
    private ArrayList<Egg> eggs;

    private String selected = null;

    /** Lets other parts of the screen (the Extras switch) follow the current selection. */
    public interface SelectionListener {
        void onSelectionChanged(String selectedId);
    }

    private SelectionListener selectionListener;

    public void setSelectionListener(SelectionListener listener) {
        selectionListener = listener;
    }

    /** Changes the selected egg id (or null for none) and refreshes the switches. */
    public void setSelected(String id) {
        selected = id;
        notifyDataSetChanged();
    }


    public EggAdapter(Context context, ArrayList<Egg> eggs) {
        super(context, 0, eggs);
        this.context = context;
        this.eggs = eggs;

        selected = new PreferenceManager(context).getEasterEgg();
    }
@Override
public View getView(int position, View convertView, ViewGroup parent) {
        final Egg egg = getItem(position);
        String themeId = ThemeManager.getThemeId(context);

        int layoutRes = R.layout.item_easter_egg;
        if (ThemeManager.GINGERBREAD.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_gb;
        } else if (ThemeManager.HOLO.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_holo;
        } else if (ThemeManager.HOLO_LIGHT.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_holo_light;
        } else if (ThemeManager.CYANOGENMOD.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_cm;
        } else if (ThemeManager.IOS6.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_ios6;
        } else if (ThemeManager.IOS7.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_ios7;
        } else if (ThemeManager.IOS7_DARK.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_ios7_dark;
        } else if (ThemeManager.MATERIAL_YOU.equals(themeId)) {
            layoutRes = R.layout.item_easter_egg_material_you;
        }

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(layoutRes, parent, false);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!ThemeManager.MATERIAL.equals(themeId)
                    && !ThemeManager.MATERIAL_YOU.equals(themeId)
                    && !ThemeManager.CANDYCANE.equals(themeId)) {
                convertView.setForeground(null);
            }
        }

        if (ThemeManager.HOLO.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.holo_list_selector);
        } else if (ThemeManager.HOLO_LIGHT.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.holo_light_list_selector);
        } else if (ThemeManager.CYANOGENMOD.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.cm_list_selector);
        } else if (ThemeManager.GINGERBREAD.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.gb_row_selector);
        } else if (ThemeManager.IOS6.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.ios6_row_selector);
        } else if (ThemeManager.IOS7.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.ios7_row_selector);
        } else if (ThemeManager.IOS7_DARK.equals(themeId)) {
            convertView.setBackgroundResource(R.drawable.ios7_dark_row_selector);
        } else if (!ThemeManager.MATERIAL_YOU.equals(themeId)) {
            // Material You rows are MaterialCardViews and keep their own card background.
            convertView.setBackgroundResource(0);
        }

        switchHandler(convertView, position);
        itemHandler(convertView, egg);
        return convertView;
    }


    private void itemHandler(View convertView, final Egg egg) {
        final TextView textView = (TextView) convertView.findViewById(R.id.egg_title);
        final ImageView imageView = (ImageView) convertView.findViewById(R.id.egg_image);

        String name = egg.getName();
        convertView.setTag(R.id.egg_title, name);
        textView.setText(name);
        if (ThemeManager.MATERIAL_YOU.equals(ThemeManager.getThemeId(context))) {
            textView.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                textView, com.google.android.material.R.attr.colorOnSurface));
        }
        TextView subtitle = (TextView) convertView.findViewById(R.id.egg_subtitle);
        if (subtitle != null) {
            String key = "cm_subtitle_" + egg.getId().toLowerCase(java.util.Locale.ROOT);
            int resId = context.getResources().getIdentifier(key, "string", context.getPackageName());
            subtitle.setText(resId != 0 ? resId : R.string.cm_egg_subtitle);
        }

        imageView.setImageResource(egg.getDrawableRes(context));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            imageView.setElevation(0.5f);

        convertView.setOnLongClickListener(null);
        imageView.setOnLongClickListener(null);

        imageView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                context.startActivity(new Intent(Intent.ACTION_MAIN).setFlags(
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                        .setClassName("Boffyz.xposed.EggsterReACTV",
                                egg.getPackage()));
            }
        });
    }

    private void switchHandler(View convertView, int position) {
        final android.widget.CompoundButton switchCompat = (android.widget.CompoundButton) convertView.findViewById(R.id.egg_select);

        if (!PreferenceManager.isModuleActive()) {
            switchCompat.setEnabled(false);
            return;
        } else {
            switchCompat.setEnabled(true);
        }

        final Egg egg = getItem(position);

        CompoundButton.OnCheckedChangeListener mListener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {

                PreferenceManager preferenceManager = new PreferenceManager(context);

                if (checked) {
                    preferenceManager.setEnabled(true);
                    preferenceManager.setEasterEgg(egg);

                    selected = egg.getId();
                } else {
                    preferenceManager.setEnabled(false);
                    selected = null;
                }

                if (selectionListener != null) {
                    selectionListener.onSelectionChanged(selected);
                }

                Handler handler = new Handler();
                handler.postDelayed(new Runnable() {
                    public void run() {
                        notifyDataSetChanged();
                    }
                }, 170);

            }
        };

        switchCompat.setOnCheckedChangeListener(null);
        if (egg.getId().equals(selected)) {
            switchCompat.setChecked(true);
        } else {
            switchCompat.setChecked(false);
        }
        switchCompat.setOnCheckedChangeListener(mListener);

        convertView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                switchCompat.toggle();
            }
        });
    }
}
