package com.darktile.openhubx.mvp.contract;

import com.darktile.openhubx.mvp.contract.base.IBaseContract;
import com.darktile.openhubx.mvp.model.WorkflowRun;

import java.util.ArrayList;

/** Actions page: the list of workflow runs of one repo. */
public interface IWorkflowRunsContract {

    interface View extends IBaseContract.View {
        void showRuns(ArrayList<WorkflowRun> runs);
        void setCanLoadMore(boolean canLoadMore);
        void showLoadError(String error);
        void showLoadHint(String hint);
    }

    interface Presenter extends IBaseContract.Presenter<IWorkflowRunsContract.View> {
        void loadRuns(int page, boolean isReload);
    }
}
