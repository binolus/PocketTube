package com.pockettube.mobile.ui.playback;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.pockettube.mobile.ui.common.MobileSheets;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * POCKETTUBE(theme): the sheets shown over the player, closed by a theme change (onThemeChanged)
 * and by a turn to the other orientation (onConfigurationChanged).
 *
 * <p>Split out of {@code MobilePlaybackActivity} (audit item 5). It owns only its own state; the
 * activity supplies what it is: the layout orientation, its dp size and what to do when the last
 * sheet closes.
 */
final class PlayerSheetManager {
    /** The free space left above a sheet over the fullscreen video (see showPlayerSheet). */
    private static final int LANDSCAPE_SHEET_TOP_GAP_DP = 48;

    /** Longest a sheet waits for the picker its row opened before it leaves anyway. */
    private static final long SHEET_HAND_OFF_TIMEOUT_MS = 1_000;

    private final Activity mActivity;
    private final IntSupplier mLayoutOrientation;
    private final Runnable mCancelAutoHide;
    private final Runnable mOnAllSheetsClosed;

    /** The sheets shown over this screen. */
    private final List<WeakReference<BottomSheetDialog>> mShownSheets = new ArrayList<>();

    /** The layout orientation the last sheet opened in. */
    private int mSheetsOrientation = Configuration.ORIENTATION_UNDEFINED;

    /** POCKETTUBE(sheet-landscape): the sheet waiting for what one of its rows opened (handOffSheet). */
    @Nullable
    private BottomSheetDialog mSheetHandingOff;

    PlayerSheetManager(Activity activity, IntSupplier layoutOrientation,
            Runnable cancelAutoHide, Runnable onAllSheetsClosed) {
        mActivity = activity;
        mLayoutOrientation = layoutOrientation;
        mCancelAutoHide = cancelAutoHide;
        mOnAllSheetsClosed = onAllSheetsClosed;
    }

    void dismissAll() {
        for (WeakReference<BottomSheetDialog> ref : mShownSheets) {
            BottomSheetDialog sheet = ref.get();
            if (sheet != null && sheet.isShowing()) {
                sheet.dismiss();
            }
        }
        mShownSheets.clear();
    }

    /** Whether the layout shape changed since the last sheet opened (the caller dismisses then). */
    boolean needsDismissForOrientation(int orientation) {
        return orientation != mSheetsOrientation;
    }

    /** Whether any row's next level is still opening (a footer row guard). */
    boolean isHandingOffAny() {
        return mSheetHandingOff != null;
    }

    /**
     * A bare BottomSheetDialog over the player misbehaves two ways: it opens half-collapsed at the
     * default auto peek height (tall content ends up cut off below the screen edge), and in the
     * immersive landscape player its focusable window re-summons the system bars, shifting the
     * sheet's layout so it lands partly off-screen. Every in-player sheet must open through here:
     * expanded and never collapsible, shown focus-less first with the player's hidden bars asked
     * for on its own window too (focus is restored right after, per the standard immersive-dialog
     * recipe) so the bars stay hidden.
     */
    void show(BottomSheetDialog dialog) {
        prune();
        mShownSheets.add(new WeakReference<>(dialog));
        mSheetsOrientation = mLayoutOrientation.getAsInt();
        Window window = dialog.getWindow();
        boolean immersive = mSheetsOrientation == Configuration.ORIENTATION_LANDSCAPE;
        if (immersive && window != null) {
            window.setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
            window.getDecorView().setSystemUiVisibility(
                    mActivity.getWindow().getDecorView().getSystemUiVisibility());
            // POCKETTUBE(sheet-landscape): the copy above carries nothing from Android 12 on (the
            // player hides its bars through the insets controller): the bars came back over the
            // video and the sheet jumped up a moment after its entrance.
            MobileSheets.keepSystemBarsHidden(window);
        }
        if (immersive) {
            // POCKETTUBE(sheet-landscape): most of these sheets are taller than a phone held sideways.
            // Uncapped, a sheet that did not fit filled the screen up to its top edge; capped, it
            // stops short of it, the video stays in sight above, and its list scrolls.
            int cap = landscapeSheetMaxHeight();
            if (cap > 0) {
                MobileSheets.capHeight(dialog, cap);
            }
        }

        // POCKETTUBE(sheet-landscape): the controls stay as they were for as long as a sheet is up -
        // neither timer pulls them out from under it (showOverlay, onAutoHideTick) - and their
        // countdown starts again when the last sheet closes. The shared UI timer hid them ~2 s
        // into a sheet, so the whole picture behind it changed while the person was choosing.
        // Hooked on the window, not a dismiss listener: callers (chapters, cast) keep their own.
        mCancelAutoHide.run();
        if (window != null) {
            View decor = window.getDecorView();
            decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View v) {
                }

                @Override
                public void onViewDetachedFromWindow(@NonNull View v) {
                    v.removeOnAttachStateChangeListener(this);
                    // Posted: a row that opens the next sheet dismisses this one first.
                    Utils.post(PlayerSheetManager.this::onSheetClosed);
                }
            });
        }

        // POCKETTUBE(sheet-landscape): expanded before the first layout. Asked for in the show
        // listener, it came too late for that layout: a sheet taller than its peek opened as a
        // stub (one row, or just its title) and only snapped fully open on the next layout -
        // a second or two later, when the bars came back.
        BottomSheetBehavior<?> behavior = dialog.getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        if (immersive && window != null) {
            dialog.setOnShowListener(d -> window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE));
        }

        dialog.show();
    }

    private int landscapeSheetMaxHeight() {
        View decor = mActivity.getWindow().getDecorView();
        int height = decor.getHeight();
        return height > 0 ? height - dp(LANDSCAPE_SHEET_TOP_GAP_DP) : 0;
    }

    private int dp(int value) {
        return Math.round(value * mActivity.getResources().getDisplayMetrics().density);
    }

    private void prune() {
        for (int i = mShownSheets.size() - 1; i >= 0; i--) {
            BottomSheetDialog shown = mShownSheets.get(i).get();
            if (shown == null || !shown.isShowing()) {
                mShownSheets.remove(i);
            }
        }
    }

    /**
     * A sheet from {@link #show} is open over the player, or a picker screen is
     * ({@code MobileAppDialogActivity}: Repeat, Zoom, Save to playlist...), or is on its way.
     */
    boolean isShown() {
        prune();
        return !mShownSheets.isEmpty() || MobileSheets.isPickerShown()
                || AppDialogPresenter.instance(mActivity).isDialogShown(); // the screen still on its way
    }

    private void onSheetClosed() {
        if (!isShown() && mActivity != null && !mActivity.isFinishing()) {
            mOnAllSheetsClosed.run();
        }
    }

    /** Whether {@code sheet} is the one waiting for a row's next level (see {@link #handOff}). */
    boolean isHandingOff(BottomSheetDialog sheet) {
        return mSheetHandingOff == sheet;
    }

    /**
     * POCKETTUBE(sheet-landscape): {@code sheet}'s row opened the next level - another sheet, or a
     * picker screen (Repeat, Zoom, Save to playlist...). Closing the sheet first left a gap: for
     * a moment, or a second on a slow phone, the bare bright video and its controls showed between
     * the two dimmed menus. Now the next level comes up first: over a sheet already shown, this
     * one fades out under it at once; for a picker screen, it waits until that screen's sheet
     * starts sliding in. Anything else - a confirmation dialog, a message, a picker that loads
     * first (Download) - and it closes at once, as it always did: waiting for a screen that is
     * not coming kept it up a second and then took it away under whatever had opened.
     */
    void handOff(BottomSheetDialog sheet) {
        if (!sheet.isShowing()) {
            return;
        }
        prune();
        for (WeakReference<BottomSheetDialog> ref : mShownSheets) {
            if (ref.get() != null && ref.get() != sheet) {
                sheet.dismiss(); // the next sheet is already on top
                return;
            }
        }
        if (!AppDialogPresenter.instance(mActivity).isDialogShown()) { // true while its screen is pending
            sheet.dismiss();
            return;
        }
        mSheetHandingOff = sheet;
        Runnable leave = new Runnable() {
            @Override
            public void run() {
                Utils.removeCallbacks(this);
                if (mSheetHandingOff == sheet) {
                    mSheetHandingOff = null;
                    MobileSheets.setCoveringSheetListener(null);
                }
                if (sheet.isShowing()) {
                    sheet.dismiss();
                }
            }
        };
        MobileSheets.setCoveringSheetListener(leave);
        Utils.postDelayed(leave, SHEET_HAND_OFF_TIMEOUT_MS);
    }
}
