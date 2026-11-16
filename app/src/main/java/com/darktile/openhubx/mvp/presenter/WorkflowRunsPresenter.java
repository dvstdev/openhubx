package com.darktile.openhubx.mvp.presenter;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.R;
import com.darktile.openhubx.dao.DaoSession;
import com.darktile.openhubx.http.core.HttpObserver;
import com.darktile.openhubx.http.core.HttpResponse;
import com.darktile.openhubx.http.error.HttpForbiddenError;
import com.darktile.openhubx.http.error.HttpPageNoFoundError;
import com.darktile.openhubx.mvp.contract.IWorkflowRunsContract;
import com.darktile.openhubx.mvp.model.ActionsPages;
import com.darktile.openhubx.mvp.model.WorkflowRun;
import com.darktile.openhubx.mvp.presenter.base.BasePresenter;
import com.darktile.openhubx.util.StringUtils;

import java.util.ArrayList;

import javax.inject.Inject;

/** Loads a repo's workflow runs, newest first, 30 per page. */
public class WorkflowRunsPresenter extends BasePresenter<IWorkflowRunsContract.View>
        implements IWorkflowRunsContract.Presenter {

    private static final int PER_PAGE = 30;

    @AutoAccess String owner;
    @AutoAccess String repo;
    private ArrayList<WorkflowRun> runs;

    @Inject
    public WorkflowRunsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        if (runs == null) {
            loadRuns(1, false);
        } else {
            mView.showRuns(runs);
            mView.hideLoading();
        }
    }

    @Override
    public void loadRuns(final int page, final boolean isReload) {
        mView.showLoading();
        final boolean readCacheFirst = page == 1 && !isReload;
        HttpObserver<ActionsPages.Runs> observer = new HttpObserver<ActionsPages.Runs>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                if (error instanceof HttpForbiddenError) {
                    // 403: the token has no Actions read access. A hint, not a retryable error.
                    mView.showLoadHint(getString(R.string.actions_scope_hint));
                } else if (error instanceof HttpPageNoFoundError) {
                    mView.showRuns(new ArrayList<WorkflowRun>());
                } else if (!StringUtils.isBlankList(runs)) {
                    mView.showErrorToast(getErrorTip(error));
                } else {
                    mView.showLoadError(getErrorTip(error));
                }
            }

            @Override
            public void onSuccess(HttpResponse<ActionsPages.Runs> response) {
                mView.hideLoading();
                ArrayList<WorkflowRun> pageRuns = response.body().getRuns();
                if (isReload || runs == null || readCacheFirst) {
                    runs = pageRuns;
                } else {
                    runs.addAll(pageRuns);
                }
                if (pageRuns.size() == 0 && runs.size() != 0) {
                    mView.setCanLoadMore(false);
                } else {
                    mView.showRuns(runs);
                }
            }
        };
        generalRxHttpExecute(forceNetWork ->
                getActionsService().getRuns(forceNetWork, owner, repo, page, PER_PAGE),
                observer, readCacheFirst);
    }

    public String getOwner() {
        return owner;
    }

    public String getRepo() {
        return repo;
    }
}
