package com.darktile.openhubx.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

/** List wrappers the Actions API returns ({total_count, workflow_runs | jobs | artifacts}). */
public final class ActionsPages {

    private ActionsPages() {}

    public static class Runs {
        @SerializedName("total_count") private int totalCount;
        @SerializedName("workflow_runs") private ArrayList<WorkflowRun> runs;

        public int getTotalCount() { return totalCount; }
        public ArrayList<WorkflowRun> getRuns() { return runs == null ? new ArrayList<>() : runs; }
    }

    public static class Jobs {
        @SerializedName("total_count") private int totalCount;
        private ArrayList<WorkflowJob> jobs;

        public int getTotalCount() { return totalCount; }
        public ArrayList<WorkflowJob> getJobs() { return jobs == null ? new ArrayList<>() : jobs; }
    }

    public static class Artifacts {
        @SerializedName("total_count") private int totalCount;
        private ArrayList<WorkflowArtifact> artifacts;

        public int getTotalCount() { return totalCount; }
        public ArrayList<WorkflowArtifact> getArtifacts() {
            return artifacts == null ? new ArrayList<>() : artifacts;
        }
    }
}
