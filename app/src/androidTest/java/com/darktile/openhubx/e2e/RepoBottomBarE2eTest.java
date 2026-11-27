package com.darktile.openhubx.e2e;

import android.content.Intent;
import android.graphics.Rect;
import android.os.SystemClock;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.uiautomator.Direction;
import androidx.test.uiautomator.UiObject2;

import com.darktile.openhubx.ui.activity.CommitsListActivity;
import com.darktile.openhubx.ui.activity.RepositoryActivity;
import com.darktile.openhubx.util.PrefUtils;

import org.junit.Test;
import org.junit.runner.RunWith;

import static com.darktile.openhubx.e2e.E2e.*;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Bottom bar on repo and list pages: shown, hides on scroll down, back on scroll up, opens main cards. */
@RunWith(AndroidJUnit4.class)
public class RepoBottomBarE2eTest {

    private static final String OWNER = "dvstdev";
    private static final String REPO = "openhubx";

    /** Guest, no token, runs in CI. Bug: the repo page had no bottom bar. */
    @Test
    public void guest_barHidesOnScrollDownAndShowsOnScrollUp() {
        resetToSignedOut();
        PrefUtils.set(PrefUtils.BROWSE_ANONYMOUS, true);
        app().startActivity(RepositoryActivity.createIntent(app(), OWNER, REPO)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        waitFor("bn_bar");
        assertTrue("Bar not on screen at start", barOnScreen(true));

        assertTrue("Bar still on screen after scrolling down", swipeUntilBar("view_pager", Direction.UP, false));
        assertTrue("Bar not back after scrolling up", swipeUntilBar("view_pager", Direction.DOWN, true));

        tap("bn_discover");
        assertTrue("Discover card not opened on the main page", shows("card_discover", WAIT_MS));
        assertFalse("Still on the repo page", shows("view_pager", 1_000));
        assertTrue("App left the screen (crash?)", appInFront());
    }

    /** Guest, runs in CI. A list page (commits) gets the same bar as the repo page. */
    @Test
    public void guest_commitsListBarHidesAndShows() {
        resetToSignedOut();
        PrefUtils.set(PrefUtils.BROWSE_ANONYMOUS, true);
        app().startActivity(CommitsListActivity.createIntentForRepo(app(), OWNER, REPO, null)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        waitFor("bn_bar");
        assertTrue("Bar not on screen at start", barOnScreen(true));
        assertTrue("Bar still on screen after scrolling down", swipeUntilBar("container", Direction.UP, false));
        assertTrue("Bar not back after scrolling up", swipeUntilBar("container", Direction.DOWN, true));
        assertTrue("App left the screen (crash?)", appInFront());
    }

    /**
     * Swipes the content (UP = content scrolls down) until the bar is on or off screen.
     * Several swipes may be needed: the first ones only fold the toolbar header, and the
     * bar moves only once the list itself scrolls.
     */
    private static boolean swipeUntilBar(String content, Direction dir, boolean wantOn) {
        for (int i = 0; i < 4; i++) {
            waitFor(content).swipe(dir, 0.8f);
            if (barOnScreen(wantOn, 1_500)) return true;
        }
        return false;
    }

    /** Waits until the bar is fully on screen (want=true) or fully off it (want=false). */
    private static boolean barOnScreen(boolean want) {
        return barOnScreen(want, 5_000);
    }

    private static boolean barOnScreen(boolean want, long ms) {
        long deadline = SystemClock.uptimeMillis() + ms;
        while (SystemClock.uptimeMillis() < deadline) {
            UiObject2 bar = device().findObject(id("bn_bar"));
            boolean on = false;
            if (bar != null) {
                Rect r = bar.getVisibleBounds();
                on = r.height() > 0 && r.bottom <= device().getDisplayHeight();
            }
            if (on == want) return true;
            SystemClock.sleep(200);
        }
        return false;
    }
}
