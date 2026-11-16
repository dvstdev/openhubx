package com.darktile.openhubx.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

import com.darktile.openhubx.R;
import com.darktile.openhubx.inject.component.AppComponent;
import com.darktile.openhubx.inject.component.DaggerActivityComponent;
import com.darktile.openhubx.inject.module.ActivityModule;
import com.darktile.openhubx.mvp.contract.IWorkflowRunContract;
import com.darktile.openhubx.mvp.model.WorkflowArtifact;
import com.darktile.openhubx.mvp.model.WorkflowJob;
import com.darktile.openhubx.mvp.model.WorkflowRun;
import com.darktile.openhubx.mvp.presenter.WorkflowRunPresenter;
import com.darktile.openhubx.ui.activity.base.BaseActivity;
import com.darktile.openhubx.util.ActionsStatus;
import com.darktile.openhubx.util.AppOpener;
import com.darktile.openhubx.util.BundleHelper;
import com.darktile.openhubx.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;

/**
 * One workflow run: summary, jobs (tap to show steps, "Log" to read the log) and artifacts
 * (tap to download the zip). Failed jobs open their steps by default.
 */
public class WorkflowRunActivity extends BaseActivity<WorkflowRunPresenter>
        implements IWorkflowRunContract.View {

    public static void show(Activity activity, @NonNull String owner, @NonNull String repo,
                            long runId) {
        activity.startActivity(new Intent(activity, WorkflowRunActivity.class)
                .putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo)
                        .put("runId", runId).build()));
    }

    NestedScrollView scrollView;
    TextView statusDot;
    TextView runTitle;
    TextView runMeta;
    TextView jobsHint;
    LinearLayout jobsContainer;
    TextView artifactsEmpty;
    LinearLayout artifactsContainer;
    ProgressBar loader;

    @Override
    protected void bindViews(View root) {
        super.bindViews(root);
        scrollView = root.findViewById(R.id.scroll_view);
        statusDot = root.findViewById(R.id.status_dot);
        runTitle = root.findViewById(R.id.run_title);
        runMeta = root.findViewById(R.id.run_meta);
        jobsHint = root.findViewById(R.id.jobs_hint);
        jobsContainer = root.findViewById(R.id.jobs_container);
        artifactsEmpty = root.findViewById(R.id.artifacts_empty);
        artifactsContainer = root.findViewById(R.id.artifacts_container);
        loader = root.findViewById(R.id.loader);
    }

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(this))
                .build()
                .inject(this);
    }

    @Nullable
    @Override
    protected int getContentView() {
        return R.layout.activity_workflow_run;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarBackEnable();
        setToolbarTitle(getString(R.string.actions),
                mPresenter.getOwner().concat("/").concat(mPresenter.getRepo()));
        setToolbarScrollAble(true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_workflow_run, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_refresh) {
            mPresenter.load(true);
            return true;
        } else if (item.getItemId() == R.id.action_open_in_browser) {
            WorkflowRun run = mPresenter.getRun();
            if (run != null) AppOpener.openInCustomTabsOrBrowser(getActivity(), run.getHtmlUrl());
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void showRun(WorkflowRun run) {
        ActionsStatus.bindDot(statusDot, run.getStatus(), run.getConclusion());
        runTitle.setText(StringUtils.isBlank(run.getDisplayTitle())
                ? run.getName() : run.getDisplayTitle());
        setToolbarTitle(getString(R.string.workflow_run_number, run.getName(), run.getRunNumber()),
                mPresenter.getOwner().concat("/").concat(mPresenter.getRepo()));

        String sha = run.getHeadSha() == null ? "" : run.getHeadSha().substring(0,
                Math.min(7, run.getHeadSha().length()));
        String actor = run.getActor() == null ? "" : run.getActor().getLogin();
        Date end = "completed".equals(run.getStatus()) ? run.getUpdatedAt() : null;
        StringBuilder meta = new StringBuilder()
                .append(getString(R.string.workflow_run_status,
                        ActionsStatus.label(run.getStatus(), run.getConclusion())))
                .append('\n').append(getString(R.string.workflow_run_branch, run.getHeadBranch(), sha))
                .append('\n').append(getString(R.string.workflow_run_trigger, run.getEvent(), actor))
                .append('\n').append(getString(R.string.workflow_run_started,
                        ActionsStatus.timeAgo(getActivity(), run.getRunStartedAt())))
                .append('\n').append(getString(R.string.workflow_run_duration,
                        ActionsStatus.duration(run.getRunStartedAt(), end)));
        if (run.getRunAttempt() > 1) {
            meta.append('\n').append(getString(R.string.workflow_run_attempt, run.getRunAttempt()));
        }
        runMeta.setText(meta);
    }

    @Override
    public void showJobs(ArrayList<WorkflowJob> jobs) {
        jobsContainer.removeAllViews();
        jobsHint.setVisibility(jobs.isEmpty() ? View.VISIBLE : View.GONE);
        if (jobs.isEmpty()) jobsHint.setText(R.string.no_jobs);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (final WorkflowJob job : jobs) {
            View row = inflater.inflate(R.layout.layout_item_workflow_job, jobsContainer, false);
            ActionsStatus.bindDot(row.findViewById(R.id.status_dot), job.getStatus(), job.getConclusion());
            ((TextView) row.findViewById(R.id.job_name)).setText(job.getName());
            ((TextView) row.findViewById(R.id.job_duration)).setText(
                    ActionsStatus.duration(job.getStartedAt(), job.getCompletedAt()));

            final LinearLayout steps = row.findViewById(R.id.steps_container);
            if (job.getSteps() != null) {
                for (WorkflowJob.Step step : job.getSteps()) {
                    steps.addView(stepView(inflater, steps, step));
                }
            }
            boolean failed = ActionsStatus.colorRes(job.getStatus(), job.getConclusion())
                    == R.color.material_red_600;
            steps.setVisibility(failed ? View.VISIBLE : View.GONE);
            row.findViewById(R.id.job_header).setOnClickListener(v -> steps.setVisibility(
                    steps.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
            row.findViewById(R.id.job_log_bn).setOnClickListener(v -> JobLogActivity.show(
                    getActivity(), mPresenter.getOwner(), mPresenter.getRepo(), job));
            jobsContainer.addView(row);
        }
    }

    private View stepView(LayoutInflater inflater, LinearLayout parent, WorkflowJob.Step step) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        TextView dot = new TextView(this);
        ActionsStatus.bindDot(dot, step.getStatus(), step.getConclusion());
        dot.setTextSize(10);
        dot.setPadding(0, 0, dp(6), 0);
        TextView name = new TextView(this);
        name.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        name.setText(getString(R.string.workflow_step, step.getNumber(), step.getName()));
        name.setTextSize(13);
        TextView time = new TextView(this);
        time.setText(ActionsStatus.duration(step.getStartedAt(), step.getCompletedAt()));
        time.setTextSize(11);
        line.addView(dot);
        line.addView(name);
        line.addView(time);
        line.setPadding(0, dp(3), dp(4), dp(3));
        return line;
    }

    @Override
    public void showArtifacts(ArrayList<WorkflowArtifact> artifacts) {
        artifactsContainer.removeAllViews();
        artifactsEmpty.setVisibility(artifacts.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (final WorkflowArtifact artifact : artifacts) {
            View row = inflater.inflate(R.layout.layout_item_workflow_artifact,
                    artifactsContainer, false);
            ((TextView) row.findViewById(R.id.artifact_name)).setText(artifact.getName());
            String size = StringUtils.getSizeString(artifact.getSizeInBytes());
            ((TextView) row.findViewById(R.id.artifact_meta)).setText(artifact.isExpired()
                    ? getString(R.string.artifact_meta_expired, size)
                    : getString(R.string.artifact_meta, size,
                            artifact.getExpiresAt() == null ? "" : StringUtils.getDateStr(artifact.getExpiresAt())));
            row.findViewById(R.id.artifact_download)
                    .setVisibility(artifact.isExpired() ? View.INVISIBLE : View.VISIBLE);
            row.setAlpha(artifact.isExpired() ? 0.5f : 1f);
            row.setOnClickListener(v -> mPresenter.downloadArtifact(artifact));
            artifactsContainer.addView(row);
        }
    }

    @Override
    public void showSectionHint(String hint) {
        jobsHint.setText(hint);
        jobsHint.setVisibility(View.VISIBLE);
    }

    @Override
    public void startArtifactDownload(String url, String fileName) {
        AppOpener.startDownload(getActivity(), url, fileName);
    }

    @Override
    public void showLoading() {
        super.showLoading();
        loader.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        loader.setVisibility(View.GONE);
    }

    @Override
    protected void onToolbarDoubleClick() {
        super.onToolbarDoubleClick();
        scrollView.scrollTo(0, 0);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
