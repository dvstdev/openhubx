package com.darktile.openhubx.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Date;

/** One job of a workflow run, with its steps (GET .../actions/runs/{id}/jobs). */
public class WorkflowJob {

    private long id;
    private String name;
    private String status;
    private String conclusion;
    @SerializedName("html_url") private String htmlUrl;
    @SerializedName("started_at") private Date startedAt;
    @SerializedName("completed_at") private Date completedAt;
    private ArrayList<Step> steps;

    public long getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getConclusion() { return conclusion; }
    public String getHtmlUrl() { return htmlUrl; }
    public Date getStartedAt() { return startedAt; }
    public Date getCompletedAt() { return completedAt; }
    public ArrayList<Step> getSteps() { return steps; }

    public static class Step {
        private int number;
        private String name;
        private String status;
        private String conclusion;
        @SerializedName("started_at") private Date startedAt;
        @SerializedName("completed_at") private Date completedAt;

        public int getNumber() { return number; }
        public String getName() { return name; }
        public String getStatus() { return status; }
        public String getConclusion() { return conclusion; }
        public Date getStartedAt() { return startedAt; }
        public Date getCompletedAt() { return completedAt; }
    }
}
