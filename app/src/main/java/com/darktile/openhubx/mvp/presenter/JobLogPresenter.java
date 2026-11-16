package com.darktile.openhubx.mvp.presenter;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.AppData;
import com.darktile.openhubx.R;
import com.darktile.openhubx.dao.DaoSession;
import com.darktile.openhubx.http.ActionsDownloads;
import com.darktile.openhubx.mvp.contract.IJobLogContract;
import com.darktile.openhubx.mvp.presenter.base.BasePresenter;
import com.darktile.openhubx.util.StringUtils;

import java.io.IOException;

import javax.inject.Inject;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Loads one job's log. Runs its own request instead of generalRxHttpExecute so a 401 here
 * (guest or narrow token) shows a hint and never signs the user out.
 */
public class JobLogPresenter extends BasePresenter<IJobLogContract.View>
        implements IJobLogContract.Presenter {

    @AutoAccess String owner;
    @AutoAccess String repo;
    @AutoAccess long jobId;
    @AutoAccess String jobName;
    @AutoAccess String htmlUrl;
    private final CompositeDisposable requests = new CompositeDisposable();

    @Inject
    public JobLogPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        loadLog();
    }

    @Override
    public void loadLog() {
        if (StringUtils.isBlank(AppData.INSTANCE.getAccessToken())) {
            mView.showLogHint(getString(R.string.job_log_sign_in));
            return;
        }
        mView.showLoading();
        final String cutNote = getContext().getString(R.string.job_log_cut, ActionsDownloads.LOG_TAIL_BYTES / 1024);
        requests.add(getActionsService().getJobLog(owner, repo, jobId)
                .subscribeOn(Schedulers.io())
                .map(response -> {
                    if (response.isSuccessful() && response.body() != null) {
                        return ActionsDownloads.readLogTail(response.body(), cutNote);
                    }
                    throw new LogHttpError(response.code());
                })
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(text -> {
                    mView.hideLoading();
                    mView.showLog(text);
                }, error -> {
                    mView.hideLoading();
                    if (error instanceof LogHttpError) {
                        int code = ((LogHttpError) error).code;
                        if (code == 401 || code == 403) {
                            mView.showLogHint(getString(R.string.actions_scope_hint));
                        } else if (code == 404 || code == 410) {
                            mView.showLogHint(getString(R.string.job_log_gone));
                        } else {
                            mView.showLogHint(getContext().getString(R.string.request_failed, code));
                        }
                    } else {
                        mView.showLogHint(getErrorTip(error));
                    }
                }));
    }

    @Override
    public void detachView() {
        requests.clear();
        super.detachView();
    }

    public String getJobName() {
        return jobName;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    private static class LogHttpError extends IOException {
        final int code;

        LogHttpError(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }
}
