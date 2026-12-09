package com.pockettube.mobile;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * POCKETTUBE(settings): the switches of Settings > App > PocketTube - the behaviours this fork
 * changed over the original app. The defaults are what the fork shipped before the switches
 * existed, so an untouched install behaves exactly as before.
 */
public final class PocketTubePrefs {
    private static final String PREFS_NAME = "pockettube_prefs";
    private static final String KEY_MINI_SWIPE_CLOSE = "mini_swipe_close";
    private static final String KEY_MINI_HIDE_CONTROLS = "mini_hide_controls";
    private static final String KEY_SEEK_TAP = "seek_tap";

    private PocketTubePrefs() {
    }

    /** Sideways (either way) or down swipes close the mini card. Off: a drag only moves it. */
    public static boolean isMiniSwipeClose(Context context) {
        return get(context, KEY_MINI_SWIPE_CLOSE, true);
    }

    public static void setMiniSwipeClose(Context context, boolean on) {
        set(context, KEY_MINI_SWIPE_CLOSE, on);
    }

    /** The mini card's pause/close/progress controls fade out after a few seconds. */
    public static boolean isMiniHideControls(Context context) {
        return get(context, KEY_MINI_HIDE_CONTROLS, true);
    }

    public static void setMiniHideControls(Context context, boolean on) {
        set(context, KEY_MINI_HIDE_CONTROLS, on);
    }

    /** A tap on the seek bar jumps to that position. Off: only a drag seeks, like YouTube's. */
    public static boolean isSeekTap(Context context) {
        return get(context, KEY_SEEK_TAP, true);
    }

    public static void setSeekTap(Context context, boolean on) {
        set(context, KEY_SEEK_TAP, on);
    }

    private static boolean get(Context context, String key, boolean def) {
        return prefs(context).getBoolean(key, def);
    }

    private static void set(Context context, String key, boolean value) {
        prefs(context).edit().putBoolean(key, value).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}