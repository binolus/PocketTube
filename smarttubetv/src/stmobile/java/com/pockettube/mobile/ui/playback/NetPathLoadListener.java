package com.pockettube.mobile.ui.playback;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.misc.NetPath;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * POCKETTUBE(diagnostics): debug-only per-chunk load logging under tag {@code NetPath}. media3's
 * stock {@code EventLogger} prints loadError only - loadStarted/loadCompleted (bytes, duration,
 * media position per chunk) never reach logcat with it. One dense line per event:
 * {@code load[S|C|X|E] <dataType>/<trackType> <uri-tail> bytes=<n> ms=<n> pos=<n>}
 * (S=started, C=completed, X=canceled, E=error; E appends the exception class+message).
 * Registered next to EventLogger in {@code MobilePlaybackActivity.createPlayerObjects()} behind
 * the same {@code BuildConfig.DEBUG} gate. Uses android.util.Log directly so lines always reach
 * logcat.
 */
final class NetPathLoadListener implements androidx.media3.exoplayer.analytics.AnalyticsListener {
    private final Context mContext;

    NetPathLoadListener(Context context) {
        mContext = context.getApplicationContext();
    }

    @Override
    public void onLoadStarted(EventTime eventTime, androidx.media3.exoplayer.source.LoadEventInfo loadEventInfo,
            androidx.media3.exoplayer.source.MediaLoadData mediaLoadData, int retryCount) {
        log("load[S]", loadEventInfo, mediaLoadData, null);
    }

    @Override
    public void onLoadCompleted(EventTime eventTime, androidx.media3.exoplayer.source.LoadEventInfo loadEventInfo,
            androidx.media3.exoplayer.source.MediaLoadData mediaLoadData) {
        log("load[C]", loadEventInfo, mediaLoadData, null);
    }

    @Override
    public void onLoadCanceled(EventTime eventTime, androidx.media3.exoplayer.source.LoadEventInfo loadEventInfo,
            androidx.media3.exoplayer.source.MediaLoadData mediaLoadData) {
        log("load[X]", loadEventInfo, mediaLoadData, null);
    }

    @Override
    public void onLoadError(EventTime eventTime, androidx.media3.exoplayer.source.LoadEventInfo loadEventInfo,
            androidx.media3.exoplayer.source.MediaLoadData mediaLoadData, java.io.IOException error,
            boolean wasCanceled) {
        log("load[E]", loadEventInfo, mediaLoadData, error);
    }

    @Override
    public void onPositionDiscontinuity(EventTime eventTime,
            androidx.media3.common.Player.PositionInfo oldPosition,
            androidx.media3.common.Player.PositionInfo newPosition, int reason) {
        android.util.Log.d(NetPath.TAG,
                NetPath.context()
                        + " position-discontinuity reason=" + discontinuityReason(reason)
                        + " from=" + oldPosition.positionMs + " to=" + newPosition.positionMs
                        + " delta=" + (newPosition.positionMs - oldPosition.positionMs));
    }

    @Override
    public void onDownstreamFormatChanged(EventTime eventTime,
            androidx.media3.exoplayer.source.MediaLoadData mediaLoadData) {
        androidx.media3.common.Format format = mediaLoadData.trackFormat;
        if (format == null) {
            return;
        }
        android.util.Log.d(NetPath.TAG,
                NetPath.context()
                        + " track-selected type=" + mediaLoadData.trackType
                        + " id=" + NetPath.trunc(format.id, 32)
                        + " mime=" + format.sampleMimeType
                        + " bitrate=" + format.bitrate
                        + " size=" + format.width + 'x' + format.height
                        + " fps=" + format.frameRate);
    }

    private void log(String event,
            androidx.media3.exoplayer.source.LoadEventInfo info,
            androidx.media3.exoplayer.source.MediaLoadData data,
            @Nullable Exception error) {
        StringBuilder line = new StringBuilder(
                NetPath.context())
                .append(' ').append(event)
                .append(" lid=").append(info.loadTaskId)
                .append(' ').append(data.dataType).append('/').append(data.trackType)
                .append(" host=").append(info.uri.getHost())
                .append(' ').append(uriTail(info.uri))
                .append(" req=").append(info.dataSpec.position).append('+').append(info.dataSpec.length)
                .append(" bytes=").append(info.bytesLoaded)
                .append(" ms=").append(info.loadDurationMs)
                .append(" pos=").append(data.mediaStartTimeMs)
                .append(" net=").append(activeNetwork());
        appendResponseSummary(line, info.responseHeaders);
        if (error != null) {
            // Errors get the request's byte range plus the URL's declared length/version
            // params: a req beyond clen, or an lmt that differs between /player mints, each
            // pin a distinct failure mode of a deterministic per-range 403 (seen on-device).
            if (info.uri.isHierarchical()) {
                appendQueryParam(line, info.uri, "clen");
                appendQueryParam(line, info.uri, "lmt");
            }
            line.append(' ').append(error.getClass().getSimpleName()).append(": ")
                    .append(NetPath.trunc(error.getMessage(), 120));
            android.util.Log.w(NetPath.TAG, line.toString());
            // On HTTP errors log the rejection body plus a replay-useful but credential-safe
            // URL fingerprint. Complete googlevideo URLs contain signed credentials and must
            // never enter logcat.
            androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException http =
                    findInvalidResponseCode(error);
            if (http != null) {
                StringBuilder detail = new StringBuilder(
                        NetPath.context())
                        .append(" load[E-http] code=").append(http.responseCode);
                byte[] body = http.responseBody;
                if (body != null && body.length > 0) {
                    detail.append(" body[").append(body.length).append("] hash=")
                            .append(fingerprint(body)).append(" text=").append(printable(body, 240));
                }
                android.util.Log.w(NetPath.TAG, detail.toString());
                android.util.Log.w(NetPath.TAG,
                        NetPath.context()
                                + " load[E-request] " + safeRequestFingerprint(info));
            }
        } else {
            android.util.Log.d(NetPath.TAG, line.toString());
        }
    }

    private static void appendResponseSummary(StringBuilder line,
            Map<String, List<String>> headers) {
        if (headers == null || headers.isEmpty()) {
            line.append(" responseHeaders=none");
            return;
        }
        line.append(" responseHeaders=y");
        appendHeader(line, headers, "content-length", "respLen");
        appendHeader(line, headers, "content-range", "contentRange");
        appendHeader(line, headers, "accept-ranges", "acceptRanges");
        appendHeader(line, headers, "content-encoding", "encoding");
        appendHeader(line, headers, "server", "server");
    }

    private static void appendHeader(StringBuilder line,
            Map<String, List<String>> headers,
            String wantedName, String logName) {
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey() != null && wantedName.equalsIgnoreCase(entry.getKey())
                    && entry.getValue() != null && !entry.getValue().isEmpty()) {
                line.append(' ').append(logName).append('=')
                        .append(NetPath.trunc(
                                entry.getValue().get(0), 80));
                return;
            }
        }
    }

    private static String discontinuityReason(int reason) {
        switch (reason) {
            case androidx.media3.common.Player.DISCONTINUITY_REASON_AUTO_TRANSITION:
                return "auto";
            case androidx.media3.common.Player.DISCONTINUITY_REASON_SEEK:
                return "seek";
            case androidx.media3.common.Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT:
                return "seek-adjust";
            case androidx.media3.common.Player.DISCONTINUITY_REASON_SKIP:
                return "skip";
            case androidx.media3.common.Player.DISCONTINUITY_REASON_REMOVE:
                return "remove";
            case androidx.media3.common.Player.DISCONTINUITY_REASON_INTERNAL:
                return "internal";
            default:
                return Integer.toString(reason);
        }
    }

    private String activeNetwork() {
        return NetPath.networkId(mContext);
    }

    /** Last path segment plus the identifying query params (itag/range/sq/rn), max ~80 chars. */
    private static String uriTail(Uri uri) {
        StringBuilder tail = new StringBuilder();
        String segment = uri.getLastPathSegment();
        tail.append(segment != null ? segment : uri);
        if (uri.isHierarchical()) {
            appendQueryParam(tail, uri, "itag");
            appendQueryParam(tail, uri, "range");
            appendQueryParam(tail, uri, "sq");
            appendQueryParam(tail, uri, "rn");
        }
        return tail.length() <= 80 ? tail.toString() : tail.substring(0, 80);
    }

    private static void appendQueryParam(StringBuilder tail, Uri uri, String name) {
        String value = uri.getQueryParameter(name);
        if (value != null) {
            tail.append(' ').append(name).append('=').append(value);
        }
    }

    private static String safeRequestFingerprint(
            androidx.media3.exoplayer.source.LoadEventInfo info) {
        Uri uri = info.uri;
        StringBuilder result = new StringBuilder("host=").append(uri.getHost())
                .append(" path=").append(uri.getLastPathSegment())
                .append(" req=").append(info.dataSpec.position).append('+').append(info.dataSpec.length);
        if (uri.isHierarchical()) {
            appendQueryParam(result, uri, "itag");
            appendQueryParam(result, uri, "range");
            appendQueryParam(result, uri, "sq");
            appendQueryParam(result, uri, "rn");
            result.append(" ipBound=").append(uri.getQueryParameter("ip") != null ? 'y' : 'n')
                    .append(" pot=").append(uri.getQueryParameter("pot") != null ? 'y' : 'n');
        }
        return result.toString();
    }

    @Nullable
    private static androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
            findInvalidResponseCode(Throwable error) {
        for (Throwable e = error; e != null; e = e.getCause()) {
            if (e instanceof androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) {
                return (androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException) e;
            }
        }
        return null;
    }

    /** Body bytes as one logcat-safe line: printable ASCII kept, everything else becomes '.'. */
    private static String printable(byte[] body, int max) {
        int n = Math.min(body.length, max);
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            char c = (char) (body[i] & 0xFF);
            sb.append(c >= 0x20 && c < 0x7F ? c : '.');
        }
        if (body.length > max) {
            sb.append("...");
        }
        return sb.toString();
    }

    private static String fingerprint(byte[] value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value);
            StringBuilder result = new StringBuilder(10);
            for (int i = 0; i < 5; i++) {
                result.append(String.format(Locale.US, "%02x", hash[i] & 0xff));
            }
            return result.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return Integer.toHexString(java.util.Arrays.hashCode(value));
        }
    }
}
