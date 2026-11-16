package com.darktile.openhubx.mvp.contract;

import com.darktile.openhubx.mvp.contract.base.IBaseContract;
import com.darktile.openhubx.mvp.model.WorkflowArtifact;
import com.darktile.openhubx.mvp.model.WorkflowJob;
import com.darktile.openhubx.mvp.model.WorkflowRun;

import java.util.ArrayList;

/** One workflow run: its summary, jobs with steps, and artifacts. */
public interface IWorkflowRunContract {

    interface View extends IBaseContract.View {
        void showRun(WorkflowRun run);
        void showJobs(ArrayList<WorkflowJob> jobs);
        void showArtifacts(ArrayList<WorkflowArtifact> artifacts);
        /** A non-retryable note for a section, e.g. a token without Actions access. */
        void showSectionHint(String hint);
        void startArtifactDownload(String url, String fileName);
    }

    interface Presenter extends IBaseContract.Presenter<IWorkflowRunContract.View> {
        void load(boolean force);
        void downloadArtifact(WorkflowArtifact artifact);
    }
}
