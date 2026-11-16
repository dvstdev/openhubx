package com.darktile.openhubx.mvp.presenter;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.AppData;
import com.darktile.openhubx.R;
import com.darktile.openhubx.dao.DaoSession;
import com.darktile.openhubx.http.ActionsDownloads;
import com.darktile.openhubx.http.core.HttpObserver;
import com.darktile.openhubx.http.core.HttpResponse;
import com.darktile.openhubx.http.error.HttpForbiddenError;
import com.darktile.openhubx.http.error.UnauthorizedError;
import com.darktile.openhubx.mvp.contract.IWorkflowRunContract;
import com.darktile.openhubx.mvp.model.ActionsPages;
import com.darktile.openhubx.mvp.model.WorkflowArtifact;
import com.darktile.openhubx.mvp.model.WorkflowRun;
import com.darktile.openhubx.mvp.presenter.base.BasePresenter;
import com.darktile.openhubx.util.StringUtils;

import javax.inject.Inject;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Loads one workflow run with its jobs and artifacts, and starts artifact downloads. */
public class WorkflowRunPresenter extends BasePresenter<IWorkflowRunContract.View>
        implements IWorkflowRunContract.Presenter {

    @AutoAccess String owner;
    @AutoAccess String repo;
    @AutoAccess long runId;
    private WorkflowRun run;
    private int pending;
    private final CompositeDisposable downloads = new CompositeDisposable();

    @Inject
    public WorkflowRunPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        load(false);
    }

    @Override
    public void load(boolean force) {
        pending = 3;
        mView.showLoading();
        final boolean cacheFirst = !force;

        generalRxHttpExecute(f -> getActionsService().getRun(f, owner, repo, runId),
                new HttpObserver<WorkflowRun>() {
                    @Override public void onError(Throwable error) {
                        done();
                        mView.showErrorToast(getErrorTip(error));
                    }
                    @Override public void onSuccess(HttpResponse<WorkflowRun> response) {
                        done();
                        run = response.body();
                        mView.showRun(run);
                    }
                }, cacheFirst);

        generalRxHttpExecute(f -> getActionsService().getJobs(f, owner, repo, runId),
                new HttpObserver<ActionsPages.Jobs>() {
                    @Override public void onError(Throwable error) {
                        done();
                        if (error instanceof HttpForbiddenError) {
                            mView.showSectionHint(getString(R.string.actions_scope_hint));
                        } else {
                            mView.showErrorToast(getErrorTip(error));
                        }
                    }
                    @Override public void onSuccess(HttpResponse<ActionsPages.Jobs> response) {
                        done();
                        mView.showJobs(response.body().getJobs());
                    }
                }, cacheFirst);

        generalRxHttpExecute(f -> getActionsService().getArtifacts(f, owner, repo, runId),
                new HttpObserver<ActionsPages.Artifacts>() {
                    @Override public void onError(Throwable error) {
                        done();
                        if (!(error instanceof HttpForbiddenError)) {
                            mView.showErrorToast(getErrorTip(error));
                        }
                    }
                    @Override public void onSuccess(HttpResponse<ActionsPages.Artifacts> response) {
                        done();
                        mView.showArtifacts(response.body().getArtifacts());
                    }
                }, cacheFirst);
    }

    private void done() {
        if (--pending <= 0 && mView != null) mView.hideLoading();
    }

    @Override
    public void downloadArtifact(final WorkflowArtifact artifact) {
        if (artifact.isExpired()) {
            mView.showWarningToast(getString(R.string.artifact_expired));
            return;
        }
        if (StringUtils.isBlank(AppData.INSTANCE.getAccessToken())) {
            mView.showWarningToast(getString(R.string.artifact_sign_in));
            return;
        }
        mView.showInfoToast(getString(R.string.artifact_preparing));
        downloads.add(Observable
                .fromCallable(() -> ActionsDownloads.resolveArtifactUrl(owner, repo, artifact.getId()))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        url -> mView.startArtifactDownload(url, artifact.getName() + ".zip"),
                        error -> {
                            if (error instanceof HttpForbiddenError) {
                                mView.showWarningToast(getString(R.string.actions_scope_hint));
                            } else if (error instanceof UnauthorizedError) {
                                mView.showWarningToast(getString(R.string.artifact_sign_in));
                            } else {
                                mView.showErrorToast(getErrorTip(error));
                            }
                        }));
    }

    @Override
    public void detachView() {
        downloads.clear();
        super.detachView();
    }

    public WorkflowRun getRun() {
        return run;
    }

    public String getOwner() {
        return owner;
    }

    public String getRepo() {
        return repo;
    }

    public long getRunId() {
        return runId;
    }
}
