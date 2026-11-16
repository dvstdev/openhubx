package com.darktile.openhubx.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

import com.darktile.openhubx.R;
import com.darktile.openhubx.inject.component.AppComponent;
import com.darktile.openhubx.inject.component.DaggerActivityComponent;
import com.darktile.openhubx.inject.module.ActivityModule;
import com.darktile.openhubx.mvp.contract.IJobLogContract;
import com.darktile.openhubx.mvp.model.WorkflowJob;
import com.darktile.openhubx.mvp.presenter.JobLogPresenter;
import com.darktile.openhubx.ui.activity.base.BaseActivity;
import com.darktile.openhubx.util.AppOpener;
import com.darktile.openhubx.util.BundleHelper;
import com.darktile.openhubx.util.StringUtils;

/** Plain-text log of one Actions job, scrolled to the end where failures usually are. */
public class JobLogActivity extends BaseActivity<JobLogPresenter> implements IJobLogContract.View {

    public static void show(Activity activity, @NonNull String owner, @NonNull String repo,
                            @NonNull WorkflowJob job) {
        activity.startActivity(new Intent(activity, JobLogActivity.class)
                .putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo)
                        .put("jobId", job.getId()).put("jobName", job.getName())
                        .put("htmlUrl", job.getHtmlUrl()).build()));
    }

    NestedScrollView scrollView;
    TextView logText;
    TextView logHint;
    ProgressBar loader;

    @Override
    protected void bindViews(View root) {
        super.bindViews(root);
        scrollView = root.findViewById(R.id.scroll_view);
        logText = root.findViewById(R.id.log_text);
        logHint = root.findViewById(R.id.log_hint);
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
        return R.layout.activity_job_log;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarBackEnable();
        setToolbarTitle(mPresenter.getJobName(), getString(R.string.view_log));
        setToolbarScrollAble(true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_workflow_run, menu);
        menu.findItem(R.id.action_open_in_browser)
                .setVisible(!StringUtils.isBlank(mPresenter.getHtmlUrl()));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_refresh) {
            mPresenter.loadLog();
            return true;
        } else if (item.getItemId() == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getHtmlUrl());
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void showLog(String text) {
        if (StringUtils.isBlank(text)) {
            showLogHint(getString(R.string.job_log_empty));
            return;
        }
        logHint.setVisibility(View.GONE);
        scrollView.setVisibility(View.VISIBLE);
        logText.setText(text);
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    public void showLogHint(String hint) {
        scrollView.setVisibility(View.GONE);
        logHint.setText(hint);
        logHint.setVisibility(View.VISIBLE);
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
}
