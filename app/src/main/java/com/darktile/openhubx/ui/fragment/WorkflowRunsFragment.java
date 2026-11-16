package com.darktile.openhubx.ui.fragment;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;

import com.darktile.openhubx.R;
import com.darktile.openhubx.inject.component.AppComponent;
import com.darktile.openhubx.inject.component.DaggerFragmentComponent;
import com.darktile.openhubx.inject.module.FragmentModule;
import com.darktile.openhubx.mvp.contract.IWorkflowRunsContract;
import com.darktile.openhubx.mvp.model.WorkflowRun;
import com.darktile.openhubx.mvp.presenter.WorkflowRunsPresenter;
import com.darktile.openhubx.ui.activity.WorkflowRunActivity;
import com.darktile.openhubx.ui.adapter.WorkflowRunsAdapter;
import com.darktile.openhubx.ui.fragment.base.ListFragment;
import com.darktile.openhubx.util.BundleHelper;

import java.util.ArrayList;

/** Workflow runs of one repo; tap a run to see its jobs, logs and artifacts. */
public class WorkflowRunsFragment extends ListFragment<WorkflowRunsPresenter, WorkflowRunsAdapter>
        implements IWorkflowRunsContract.View {

    public static WorkflowRunsFragment create(String owner, String repo) {
        WorkflowRunsFragment fragment = new WorkflowRunsFragment();
        fragment.setArguments(BundleHelper.builder().put("owner", owner).put("repo", repo).build());
        return fragment;
    }

    @Override
    public void showRuns(ArrayList<WorkflowRun> runs) {
        adapter.setData(runs);
        postNotifyDataSetChanged();
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_list;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        DaggerFragmentComponent.builder()
                .appComponent(appComponent)
                .fragmentModule(new FragmentModule(this))
                .build()
                .inject(this);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        super.initFragment(savedInstanceState);
        setLoadMoreEnable(true);
    }

    @Override
    protected void onReLoadData() {
        mPresenter.loadRuns(1, true);
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_workflow_runs);
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        WorkflowRunActivity.show(getActivity(), mPresenter.getOwner(), mPresenter.getRepo(),
                adapter.getData().get(position).getId());
    }

    @Override
    protected void onLoadMore(int page) {
        super.onLoadMore(page);
        mPresenter.loadRuns(page, false);
    }
}
