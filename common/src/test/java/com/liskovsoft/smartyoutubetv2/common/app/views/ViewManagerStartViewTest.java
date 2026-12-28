package com.liskovsoft.smartyoutubetv2.common.app.views;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * POCKETTUBE(stuck-minimize): the skip in ViewManager#startView must not trust the back stack's
 * top alone - a screen that resumed and paused again leaves it pointing at a screen that is not
 * in front, and skipping the launch then kept the player on top with its video shrunk onto the
 * mini card, every later swipe-down a no-op.
 */
public class ViewManagerStartViewTest {
    private static final Class<?> BROWSE = ViewManagerActivityStub.class;
    private static final Class<?> PLAYBACK = ViewManagerPlayerStub.class;

    @Test
    public void theStackTopInFrontIsSkipped() {
        assertTrue(ViewManager.isAlreadyOnTop(true, BROWSE, BROWSE, BROWSE, true));
    }

    @Test
    public void aStackTopThatIsNotInFrontIsLaunchedAnyway() {
        // Browse resumed and paused again under the player: the stack says Browse, the user sees
        // the player. This is the stuck case.
        assertFalse(ViewManager.isAlreadyOnTop(true, BROWSE, BROWSE, PLAYBACK, true));
    }

    @Test
    public void anotherTopAlwaysLaunches() {
        assertFalse(ViewManager.isAlreadyOnTop(true, PLAYBACK, BROWSE, PLAYBACK, true));
    }

    @Test
    public void noForegroundRegistrationKeepsTheOldStackRule() {
        // TV never registers a foreground activity: the stack rule alone stays in charge.
        assertTrue(ViewManager.isAlreadyOnTop(true, BROWSE, BROWSE, null));
    }

    @Test
    public void anEmptyForegroundWindowLaunchesAnywayOnceTrackingIsOn() {
        // Mobile: Browse resumed (stack top = Browse), then paused - its onPause cleared the
        // foreground registration, and the player underneath never re-registered because it
        // never resumed again. Foreground is empty, the stack lies, minimize must launch anyway.
        assertFalse(ViewManager.isAlreadyOnTop(true, BROWSE, BROWSE, null, true));
    }

    @Test
    public void anEmptyForegroundWindowKeepsTheOldStackRuleWhenTrackingIsOff() {
        // TV: foreground tracking is never enabled, so an empty foreground still trusts the stack.
        assertTrue(ViewManager.isAlreadyOnTop(true, BROWSE, BROWSE, null, false));
    }

    @Test
    public void theAppNotInForegroundNeverSkips() {
        assertFalse(ViewManager.isAlreadyOnTop(false, BROWSE, BROWSE, BROWSE, true));
    }

    private static final class ViewManagerActivityStub {
    }

    private static final class ViewManagerPlayerStub {
    }
}
