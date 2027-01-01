package Boffyz.xposed.EggsterReACTV.ui.list;

import Boffyz.xposed.EggsterReACTV.R;

public class Contact {
    public String url;
    public int descriptionRes, resId;

    public Contact(String url, int descriptionRes, int resId) {
        this.url = url;
        this.descriptionRes = descriptionRes;
        this.resId = resId;
    }

    public static Contact[] getContacts() {
        Contact[] contacts = {
                new Contact("https://github.com/Boffyz/EggsterReACTV",
                        R.string.contact_source_fork, R.drawable.ic_git),
                new Contact("https://boffy.neocities.org",
                        R.string.contact_website, R.drawable.ic_website),
                new Contact("https://github.com/iamareebjamal/eggster_xposed",
                        R.string.contact_original, R.drawable.ic_git),
                new Contact("http://forum.xda-developers.com/xposed/modules/xposed-eggster-1-2-replace-easter-eggs-t2758583",
                        R.string.contact_xda, R.drawable.ic_xda),
        };

        return contacts;
    }
}

