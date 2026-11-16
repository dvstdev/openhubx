package com.darktile.openhubx.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.R;
import com.darktile.openhubx.mvp.contract.base.IBaseContract;
import com.darktile.openhubx.ui.activity.base.SingleFragmentActivity;
import com.darktile.openhubx.ui.fragment.WorkflowRunsFragment;
import com.darktile.openhubx.util.BundleHelper;

/** GitHub Actions page of a repo: the list of workflow runs. */
public class ActionsActivity extends SingleFragmentActivity<IBaseContract.Presenter, WorkflowRunsFragment> {

    public static void show(Activity activity, String owner, String repo) {
        activity.startActivity(createIntent(activity, owner, repo));
    }

    public static Intent createIntent(Activity activity, String owner, String repo) {
        return new Intent(activity, ActionsActivity.class)
                .putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo).build());
    }

    @AutoAccess String owner;
    @AutoAccess String repo;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.actions), owner.concat("/").concat(repo));
        setToolbarScrollAble(true);
    }

    @Override
    protected WorkflowRunsFragment createFragment() {
        return WorkflowRunsFragment.create(owner, repo);
    }
}
