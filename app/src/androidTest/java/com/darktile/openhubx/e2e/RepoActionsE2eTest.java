package com.darktile.openhubx.e2e;

import android.content.Intent;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.darktile.openhubx.R;
import com.darktile.openhubx.ui.activity.RepositoryActivity;
import com.darktile.openhubx.util.PrefUtils;

import java.util.regex.Pattern;

import org.junit.Test;
import org.junit.runner.RunWith;

import static com.darktile.openhubx.e2e.E2e.*;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

/** Repo page → Actions: run list, run detail (jobs, steps, artifacts) and job log. */
@RunWith(AndroidJUnit4.class)
public class RepoActionsE2eTest {

    /**
     * This app's own public repo. Its "Debug APK" workflow uploads the debug APK as an
     * artifact in the build job, before the e2e job runs, so the newest run has one.
     */
    private static final String OWNER = "dvstdev";
    private static final String REPO = "openhubx";

    /**
     * Guest, no token, runs in CI. One flow: menu entry opens the run list, a run opens
     * with jobs and an artifacts section, and Log shows a sign-in hint without leaving the app.
     */
    @Test
    public void guest_actionsRunsJobsAndLogHint() {
        resetToSignedOut();
        PrefUtils.set(PrefUtils.BROWSE_ANONYMOUS, true);
        openRunFromRepoMenu();

        tap("job_log_bn");
        UiObject2 hint = waitFor("log_hint");
        assertTrue("Guest log hint wrong: " + hint.getText(),
                hint.getText().equals(text(R.string.job_log_sign_in)));
        assertFalse("Retry shown for a sign-in hint", shows("retry_bn", 1_000));
        assertTrue("App left the screen (crash?)", appInFront());
    }

    /** Signed in: the job log loads as text. Needs a token; skipped without one. */
    @Test
    public void signedIn_jobLogShowsText() {
        String tok = token();
        assumeTrue("No ghToken given; skipping signed-in test", tok != null);
        resetToSignedOut();
        signInWithToken(tok);
        openRunFromRepoMenu();

        tap("job_log_bn");
        UiObject2 log = device().wait(Until.findObject(
                id("log_text").text(Pattern.compile("(?s).+"))), WAIT_MS);
        if (log == null && shows("log_hint", 1_000)) {
            throw new AssertionError("Log hint instead of log: " + waitFor("log_hint").getText());
        }
        assertNotNull("Log never showed", log);
        assertTrue("App left the screen (crash?)", appInFront());
    }

    /** Opens the repo page, picks Actions from the overflow menu and opens the newest run. */
    private static void openRunFromRepoMenu() {
        app().startActivity(RepositoryActivity.createIntent(app(), OWNER, REPO)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        device().waitForIdle();
        waitFor("desc");

        UiObject2 more = device().wait(Until.findObject(By.desc("More options")), WAIT_MS);
        assertNotNull("No overflow menu on the repo page", more);
        more.click();
        UiObject2 actions = device().wait(Until.findObject(By.text(text(R.string.actions))), WAIT_MS);
        assertNotNull("No Actions item in the repo menu", actions);
        actions.click();

        tap("run_card");
        waitFor("run_title");
        assertTrue("No jobs shown", shows("job_name", WAIT_MS) || shows("jobs_hint", 1_000));
        UiObject2 artifact = device().wait(Until.findObject(id("artifact_name")), WAIT_MS);
        assertNotNull("No artifact row (expected the debug APK)", artifact);
        assertTrue("Artifact is not the debug APK: " + artifact.getText(),
                artifact.getText().startsWith("openhubx-debug-"));
        assertTrue("App left the screen (crash?)", appInFront());
    }
}
