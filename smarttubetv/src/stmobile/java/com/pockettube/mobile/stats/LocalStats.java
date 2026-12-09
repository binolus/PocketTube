package com.pockettube.mobile.stats;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.mylogger.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The Stats page's numbers (Settings > Stats): watch time, videos, channels and downloads, kept
 * only in this app's private storage. Nothing here is sent anywhere by PocketTube; the file goes into
 * backups like any setting (Daniel's call: Android's backup and PocketTube's own zip, listed in
 * {@code Utils.BACKUP_PREFS}), so a restore or a new phone keeps them.
 *
 * <p>Nothing is recorded until the person says yes on the Stats page's first open; a no, or the
 * switch turned off later, stops recording and keeps nothing new.</p>
 */
public final class LocalStats {
    private static final String TAG = LocalStats.class.getSimpleName();
    static final String PREFS_NAME = "pockettube_local_stats";
    private static final String KEY_CONSENT = "consent";
    private static final String KEY_DATA = "data";

    public static final int CONSENT_UNASKED = 0;
    public static final int CONSENT_ON = 1;
    public static final int CONSENT_OFF = 2;

    private static final Object LOCK = new Object();
    /** One writer at a time; a save asked for while one runs is covered by the running one. */
    private static final ExecutorService SAVER =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "pockettube-stats"));
    private static boolean sSaveQueued;
    @Nullable private static StatsData sData;
    private static int sConsent = -1;

    private LocalStats() {
    }

    public static int getConsent(@NonNull Context context) {
        synchronized (LOCK) {
            if (sConsent < 0) {
                sConsent = prefs(context).getInt(KEY_CONSENT, CONSENT_UNASKED);
            }
            return sConsent;
        }
    }

    public static boolean isRecording(@NonNull Context context) {
        return getConsent(context) == CONSENT_ON;
    }

    public static void setRecording(@NonNull Context context, boolean on) {
        synchronized (LOCK) {
            sConsent = on ? CONSENT_ON : CONSENT_OFF;
            prefs(context).edit().putInt(KEY_CONSENT, sConsent).apply();
        }
    }

    /** A copy, safe to read on any thread while recording goes on. */
    @NonNull
    public static StatsData snapshot(@NonNull Context context) {
        synchronized (LOCK) {
            return data(context).copy();
        }
    }

    /** Played time of one stretch of a video; {@code countVideo} once it has played long enough. */
    static void recordWatch(@NonNull Context context, @Nullable String channelId, @Nullable String channelName,
                            boolean offline, long ms, boolean countVideo) {
        recordWatch(context, channelId, channelName, offline, ms, countVideo, StatsData.KIND_VIDEO);
    }

    static void recordWatch(@NonNull Context context, @Nullable String channelId, @Nullable String channelName,
                            boolean offline, long ms, boolean countVideo, @NonNull String kind) {
        if (!isRecording(context)) {
            return;
        }
        synchronized (LOCK) {
            data(context).addWatch(StatsCalendar.today(), System.currentTimeMillis(), channelId, channelName,
                    offline, ms, countVideo, kind, java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));
            save(context);
        }
    }

    static void recordCategory(@NonNull Context context, @NonNull String category, long ms) {
        if (!isRecording(context)) {
            return;
        }
        synchronized (LOCK) {
            data(context).addCategory(category, ms);
            save(context);
        }
    }

    /** A download finished. Called on the download thread. */
    public static void recordDownload(@NonNull Context context, boolean audio) {
        if (!isRecording(context)) {
            return;
        }
        synchronized (LOCK) {
            data(context).addDownload(StatsCalendar.today(), System.currentTimeMillis(), audio);
            save(context);
        }
    }

    public static void clear(@NonNull Context context) {
        synchronized (LOCK) {
            sData = new StatsData();
            prefs(context).edit().remove(KEY_DATA).apply();
        }
    }

    private static StatsData data(Context context) {
        if (sData == null) {
            String raw = prefs(context).getString(KEY_DATA, null);
            StatsData loaded = null;
            if (raw != null) {
                try {
                    loaded = StatsData.fromJson(new JSONObject(raw));
                } catch (JSONException e) {
                    Log.e(TAG, "Unreadable stats, starting over: %s", e.getMessage());
                }
            }
            sData = loaded != null ? loaded : new StatsData();
        }
        return sData;
    }

    /**
     * Writes the data on the saver thread, not on the one that recorded it (the player's):
     * serialising the whole JSON for every watch segment was work the caller paid for. One write
     * at a time - changes made while it runs are in the data the next write reads.
     */
    private static void save(Context context) {
        if (sSaveQueued) {
            return;
        }
        sSaveQueued = true;
        Context app = context.getApplicationContext();
        SAVER.execute(() -> {
            synchronized (LOCK) {
                sSaveQueued = false;
                try {
                    prefs(app).edit().putString(KEY_DATA, data(app).toJson().toString()).apply();
                } catch (JSONException e) {
                    Log.e(TAG, "Stats not saved: %s", e.getMessage());
                }
            }
        });
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Tests only. */
    static void resetForTest() {
        try {
            SAVER.submit(() -> { }).get(); // a queued save writes first: the test reads like a new process
        } catch (Exception ignored) {
        }
        synchronized (LOCK) {
            sData = null;
            sConsent = -1;
        }
    }
}
