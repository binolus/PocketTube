package com.pockettube.mobile.ui.playback;

/**
 * POCKETTUBE(pip): the player's Picture-in-Picture state, in one place.
 *
 * <p>Split out of {@code MobilePlaybackActivity} (audit item 5). Every flag here used to be a
 * field of the activity, written from a dozen different methods; the transitions below name what
 * each write means, so the ordering rules (accepted entry vs. mode callback vs. resume, dismissal
 * vs. expand, routed-in) read as states rather than as assignments. Pure Java: no Android API.
 */
final class PlayerPipState {
    /** Sentinel for {@link #prePipOrientation()}: no orientation was captured. */
    static final int ORIENTATION_NONE = Integer.MIN_VALUE;

    /** How many times a routed-in PiP is expanded back before giving up. */
    private static final int ROUTED_IN_RESTORE_LIMIT = 3;

    private boolean mInPip;
    private boolean mEnterPending;
    private boolean mLayoutHold;
    private boolean mStateStale;
    private boolean mDismissPending;
    private boolean mSuppressAutoPip;
    private boolean mRoutedInWhileLeaving;
    private int mRoutedInRestoreAttempts;
    private int mPrePipOrientation = ORIENTATION_NONE;

    /** The player is in the pinned window. */
    boolean isInPip() {
        return mInPip;
    }

    /** An entry was accepted and its mode callback is still ~15-80ms away. */
    boolean isEnterPending() {
        return mEnterPending;
    }

    /** In the pinned window or already on its way there: the minimize/rotation guards. */
    boolean isPinnedOrEntering() {
        return mInPip || mEnterPending;
    }

    /**
     * From a PiP entry until the player resumes after it: the configurations seen meanwhile
     * describe the PiP window, not a rotation.
     */
    boolean isLayoutHold() {
        return mLayoutHold;
    }

    /**
     * An accepted entry was undone without either mode callback and the platform still says
     * pinned: that word must not drive the launcher restore. (The player's own in-PiP flag
     * cannot stand in: a player recreated while pinned - font size, locale - gets no callback
     * either, yet must still be restored.)
     */
    boolean isStateStale() {
        return mStateStale;
    }

    /** PiP ended while the fullscreen UI had not resumed yet: only onStop tells dismiss from expand. */
    boolean isDismissPending() {
        return mDismissPending;
    }

    /** The in-app minimize hand-off: auto-PiP keeps its hands off until the player is in front. */
    boolean isAutoPipSuppressed() {
        return mSuppressAutoPip;
    }

    /** A video was routed in while the player was leaving: the PiP that follows is unwanted. */
    boolean isRoutedInWhileLeaving() {
        return mRoutedInWhileLeaving;
    }

    /**
     * The requested orientation captured when a PiP stint began, restored when it ends;
     * {@link #ORIENTATION_NONE} when there was nothing to restore.
     *
     * <p>A landscape lock must never ride into the pinned task: {@code toggleFullscreen()} sets
     * SCREEN_ORIENTATION_SENSOR_LANDSCAPE and nothing used to clear it, so going fullscreen and
     * then leaving the app produced a pinned task whose activity still demanded landscape. The
     * expand transition then could not complete at all: the window stayed {@code mode=pinned}
     * with {@code requestedOrientation=SCREEN_ORIENTATION_SENSOR_LANDSCAPE} forever, ignoring
     * both taps and an explicit relaunch, while rendering sideways against a portrait display.
     * Reproduced on a Pixel 9 (Android 16) as: fullscreen -&gt; home -&gt; the PiP window can no
     * longer be opened.
     */
    int prePipOrientation() {
        return mPrePipOrientation;
    }

    int routedInRestoreAttempts() {
        return mRoutedInRestoreAttempts;
    }

    // ---------------------------------------------------------------------------------
    // Transitions
    // ---------------------------------------------------------------------------------

    /** {@code enterPictureInPictureMode()} was accepted; the mode callback has not landed yet. */
    void onEnterAccepted() {
        mEnterPending = true;
        mLayoutHold = true;
    }

    /**
     * The mode callback, entering or leaving: the platform's word is now the truth. Entering
     * also drops any dismissal left over from the previous stint.
     */
    void onModeChanged(boolean inPip) {
        mInPip = inPip;
        mStateStale = false;
        mLayoutHold = true;
        mEnterPending = false;
        if (inPip) {
            mDismissPending = false;
        }
    }

    /** The platform still said pinned after an undone entry; cleared by the next real callback. */
    void markStateStale(boolean platformSaysPinned) {
        mStateStale = platformSaysPinned;
    }

    /** onResume while an entry was pending: an activity in PiP is paused, not resumed, so it was undone. */
    void settleEntryOnResume() {
        mEnterPending = false;
    }

    /** In the foreground again: auto-PiP behaves normally from here on. */
    void endMinimizeHandOff() {
        mSuppressAutoPip = false;
    }

    /** A minimize hand-off started: keep auto-PiP off. */
    void suppressAutoPip() {
        mSuppressAutoPip = true;
    }

    /** PiP ended, but the fullscreen UI has not resumed: only onStop can tell dismiss from expand. */
    void markDismissPending() {
        mDismissPending = true;
    }

    /** onStop: the pending dismissal, consumed once. */
    boolean takeDismissPending() {
        boolean pending = mDismissPending;
        mDismissPending = false;
        return pending;
    }

    /** onResume after the exit: it was an expand, not a dismiss. */
    void confirmExpand() {
        mDismissPending = false;
    }

    /** onResume: the real window's configuration is in now. */
    void endLayoutHold() {
        mLayoutHold = mInPip;
    }

    /** onResume: the routed-in open is in front. */
    void clearRoutedIn() {
        mRoutedInWhileLeaving = false;
    }

    /** onNewIntent routed a video in while paused and not yet in PiP. */
    void markRoutedInWhileLeaving() {
        mRoutedInWhileLeaving = true;
    }

    /** The unwanted PiP started: clear the mark and the retry count. */
    void startRoutedInRestore() {
        mRoutedInWhileLeaving = false;
        mRoutedInRestoreAttempts = 0;
    }

    /** One expand attempt, bounded; false when none may start (not pinned, or exhausted). */
    boolean beginRoutedInRestore() {
        if (!mInPip || mRoutedInRestoreAttempts >= ROUTED_IN_RESTORE_LIMIT) {
            return false;
        }
        mRoutedInRestoreAttempts++;
        return true;
    }

    /** A forced orientation must not survive into the pinned task. */
    void capturePrePipOrientation(int requested) {
        mPrePipOrientation = requested;
    }

    void forgetPrePipOrientation() {
        mPrePipOrientation = ORIENTATION_NONE;
    }

    /** The captured orientation, consumed: a second stint finds nothing to restore. */
    int takePrePipOrientation() {
        int prePip = mPrePipOrientation;
        mPrePipOrientation = ORIENTATION_NONE;
        return prePip;
    }

    // ---------------------------------------------------------------------------------
    // Decisions (static halves, tested on their own)
    // ---------------------------------------------------------------------------------

    /** Pinned as far as the launcher restore is concerned (see {@link #isStateStale()}). */
    static boolean pinnedForRestore(boolean platformSaysPinned, boolean stateStale) {
        return platformSaysPinned && !stateStale;
    }

    /** Decision half of {@link #isRoutedInWhileLeaving()}; our own expand request never counts. */
    static boolean routedInWhileLeaving(boolean resumed, boolean inPip, boolean ownRestoreRequest) {
        return !resumed && !inPip && !ownRestoreRequest;
    }
}
