package com.dastak.app.util;

import android.os.Bundle;

/** Bundle keys shared by the Community and Chat screens. */
public final class NavArgs {
    public static final String GROUP_ID = "groupId";
    public static final String USER_ID = "userId";
    public static final String CONV_TYPE = "convType";
    public static final String CONV_ID = "convId";
    public static final String TITLE = "title";
    public static final String SUBTITLE = "subtitle";

    private NavArgs() {
    }

    public static Bundle chat(String convType, String convId, String title, String subtitle) {
        Bundle b = new Bundle();
        b.putString(CONV_TYPE, convType);
        b.putString(CONV_ID, convId);
        b.putString(TITLE, title);
        b.putString(SUBTITLE, subtitle);
        return b;
    }
}
