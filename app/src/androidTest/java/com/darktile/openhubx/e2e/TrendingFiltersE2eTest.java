package com.darktile.openhubx.e2e;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.darktile.openhubx.R;
import com.darktile.openhubx.util.PrefUtils;

import org.junit.Test;
import org.junit.runner.RunWith;

import static com.darktile.openhubx.e2e.E2e.*;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

/** Bottom-bar Trending filters: Daily / Weekly / Monthly tabs and language. */
@RunWith(AndroidJUnit4.class)
public class TrendingFiltersE2eTest {

    private static final String LANGUAGE = "Java";

    /**
     * Guest, no token, runs in CI. One flow covers: tabs select, language picks and shows
     * in the toolbar, tabs and language leave on another page, both kept on return.
     */
    @Test
    public void guest_timeTabsAndLanguageFilter() {
        resetToSignedOut();
        PrefUtils.set(PrefUtils.BROWSE_ANONYMOUS, true);
        launchFromIcon();
        waitFor("bn_bar");

        assertTrendingShown();
        assertTrue("Daily tab not selected", tab(R.string.daily).isSelected());
        tab(R.string.weekly).click();
        assertTrue("Weekly tab not selected", tab(R.string.weekly).isSelected());
        tab(R.string.monthly).click();
        assertTrue("Monthly tab not selected", tab(R.string.monthly).isSelected());
        assertTrue("App left the screen (crash?)", appInFront());

        assertTrue("No all-languages subtitle", toolbarShows(text(R.string.all_languages)));
        tap("nav_languages");
        UiObject2 java = device().wait(Until.findObject(By.text(LANGUAGE)), WAIT_MS);
        assertNotNull("Language list did not open", java);
        java.click();
        device().waitForIdle();
        assertTrue("Picked language not in toolbar", toolbarShows(LANGUAGE));

        // Bug: tabs stayed on other pages after leaving Trending from the bottom bar.
        openFromCard("bn_discover", "cell_topics");
        assertTrendingGone("Topics");

        openFromCard("bn_discover", "cell_trending");
        assertTrendingShown();
        assertTrue("Monthly tab not kept", tab(R.string.monthly).isSelected());
        assertTrue("Language not kept", toolbarShows(LANGUAGE));
    }

    /**
     * Bug: Daily / Weekly / Monthly stayed on My repos, Starred, Bookmarks and others.
     * Leaves Trending for every bottom-bar page and checks the tabs are gone each time.
     * Needs a token (signed-in pages); skipped without one.
     */
    @Test
    public void signedIn_tabsOnlyOnTrending() {
        String tok = token();
        assumeTrue("No ghToken given; skipping signed-in test", tok != null);
        resetToSignedOut();
        signInWithToken(tok);

        String[][] pages = {
                {"bn_profile", "cell_my_repos", "My repos"},
                {"bn_profile", "cell_starred", "Starred"},
                {"bn_profile", "cell_bookmarks", "Bookmarks"},
                {"bn_profile", "cell_notifications", "Notifications"},
                {"bn_discover", "cell_random", "Random"},
                {"bn_discover", "cell_following", "Following"},
                {"bn_discover", "cell_topics", "Topics"},
        };
        for (String[] page : pages) {
            openFromCard("bn_discover", "cell_trending");
            assertTrendingShown();
            openFromCard(page[0], page[1]);
            assertTrendingGone(page[2]);
        }
    }

    /** Opens a bottom-bar card and taps one of its cells; opens the card only if it is closed. */
    private static void openFromCard(String barButton, String cell) {
        if (!shows(cell, 500)) tap(barButton);
        tap(cell);
    }

    private static void assertTrendingShown() {
        assertTrue("Trending tabs not shown", shows("tab_layout", WAIT_MS));
        assertTrue("Language button not shown", shows("nav_languages", WAIT_MS));
    }

    private static void assertTrendingGone(String page) {
        assertFalse("Daily/Weekly/Monthly tabs still shown on " + page, shows("tab_layout", 2_000));
        assertFalse("Language button still shown on " + page, shows("nav_languages", 1_000));
        assertTrue("App left the screen (crash?) on " + page, appInFront());
    }

    private static UiObject2 tab(int labelRes) {
        UiObject2 tab = device().wait(Until.findObject(By.text(text(labelRes))), WAIT_MS);
        assertNotNull("Tab not shown: " + text(labelRes), tab);
        return tab;
    }

    private static boolean toolbarShows(String label) {
        return waitFor("toolbar").wait(Until.hasObject(By.text(label)), WAIT_MS);
    }
}
