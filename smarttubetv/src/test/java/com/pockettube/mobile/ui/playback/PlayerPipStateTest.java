package com.pockettube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * POCKETTUBE(pip): the player's PiP state machine on its own - entry accepted before the mode
 * callback, an entry undone by a resume, dismissal vs. expand, orientation capture and the
 * routed-in expand.
 */
public class PlayerPipStateTest {

    @Test
    public void anAcceptedEntryCountsAsPinnedBeforeTheCallback() {
        PlayerPipState state = new PlayerPipState();
        assertFalse(state.isPinnedOrEntering());

        state.onEnterAccepted();
        assertTrue("the task is already on its way to pinned", state.isPinnedOrEntering());
        assertTrue(state.isLayoutHold());
        assertFalse("but the platform has not confirmed it", state.isInPip());
    }

    @Test
    public void theModeCallbackSettlesEntryAndClearsTheStaleWord() {
        PlayerPipState state = new PlayerPipState();
        state.onEnterAccepted();
        state.markStateStale(true);

        state.onModeChanged(true);
        assertTrue(state.isInPip());
        assertFalse(state.isEnterPending());
        assertFalse(state.isStateStale());
    }

    @Test
    public void anUndoneEntryIsSettledByTheResume() {
        PlayerPipState state = new PlayerPipState();
        state.onEnterAccepted();

        assertTrue("still pending when onResume runs: it was undone", state.isEnterPending());
        state.settleEntryOnResume();
        assertFalse(state.isPinnedOrEntering());
    }

    @Test
    public void aResumeInsidePipKeepsTheLayoutHold() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(true);

        state.endLayoutHold();
        assertTrue(state.isInPip());
        assertTrue("the PiP window's config is still the one being read", state.isLayoutHold());
    }

    @Test
    public void aResumeOutsidePipEndsTheLayoutHold() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(false);

        state.endLayoutHold();
        assertFalse(state.isLayoutHold());
    }

    @Test
    public void aDismissalIsConsumedOnceByTheStop() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(false);
        state.markDismissPending();

        assertTrue(state.takeDismissPending());
        assertFalse("the second stop is not another dismissal", state.takeDismissPending());
    }

    @Test
    public void aResumeAfterTheExitWasAnExpandNotADismiss() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(false);
        state.markDismissPending();

        state.confirmExpand();
        assertFalse(state.takeDismissPending());
    }

    @Test
    public void enteringAgainDropsADismissalLeftFromThePreviousStint() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(false);
        state.markDismissPending();

        state.onModeChanged(true);
        assertFalse(state.takeDismissPending());
    }

    @Test
    public void theMinimizeHandOffSuppressesAutoPipUntilTheFront() {
        PlayerPipState state = new PlayerPipState();
        state.suppressAutoPip();
        assertTrue(state.isAutoPipSuppressed());

        state.endMinimizeHandOff();
        assertFalse(state.isAutoPipSuppressed());
    }

    @Test
    public void aRoutedInPipIsExpandedABoundedNumberOfTimes() {
        PlayerPipState state = new PlayerPipState();
        state.onModeChanged(true);
        state.markRoutedInWhileLeaving();
        state.startRoutedInRestore();
        assertFalse(state.isRoutedInWhileLeaving());

        for (int i = 1; i <= 3; i++) {
            assertTrue(state.beginRoutedInRestore());
            assertEquals(i, state.routedInRestoreAttempts());
        }
        assertFalse("exhausted: no fourth attempt", state.beginRoutedInRestore());
    }

    @Test
    public void aRoutedInRestoreNeverStartsOutsidePip() {
        PlayerPipState state = new PlayerPipState();
        assertFalse(state.beginRoutedInRestore());
    }

    @Test
    public void thePrePipOrientationIsConsumedOnce() {
        PlayerPipState state = new PlayerPipState();
        assertEquals(PlayerPipState.ORIENTATION_NONE, state.prePipOrientation());

        state.capturePrePipOrientation(6);
        assertEquals(6, state.takePrePipOrientation());
        assertEquals(PlayerPipState.ORIENTATION_NONE, state.takePrePipOrientation());
    }

    @Test
    public void aStalePinnedWordAfterAnAbortedEntryIsNotTrusted() {
        assertTrue(PlayerPipState.pinnedForRestore(/* platformSaysPinned= */ true, /* stateStale= */ false));
        assertFalse("undone entry, no callbacks: the fullscreen player still reads as pinned",
                PlayerPipState.pinnedForRestore(true, true));
        assertFalse(PlayerPipState.pinnedForRestore(false, false));
    }

    @Test
    public void onlyARoutingWhileLeavingMarksThePipAsUnwanted() {
        assertTrue(PlayerPipState.routedInWhileLeaving(
                /* resumed= */ false, /* inPip= */ false, /* ownRestoreRequest= */ false));
        assertFalse(PlayerPipState.routedInWhileLeaving(true, false, false));
        assertFalse(PlayerPipState.routedInWhileLeaving(false, true, false));
        assertFalse(PlayerPipState.routedInWhileLeaving(false, false, true));
    }
}
