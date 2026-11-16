package com.darktile.openhubx.http;

import androidx.annotation.NonNull;

import com.darktile.openhubx.mvp.model.ActionsPages;
import com.darktile.openhubx.mvp.model.WorkflowRun;

import io.reactivex.rxjava3.core.Observable;
import okhttp3.ResponseBody;
import retrofit2.Response;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

/** GitHub Actions REST API: workflow runs, jobs, artifacts and job logs. */
public interface ActionsService {

    @NonNull @GET("repos/{owner}/{repo}/actions/runs")
    Observable<Response<ActionsPages.Runs>> getRuns(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("page") int page,
            @Query("per_page") int perPage
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{runId}")
    Observable<Response<WorkflowRun>> getRun(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("runId") long runId
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{runId}/jobs?per_page=100")
    Observable<Response<ActionsPages.Jobs>> getJobs(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("runId") long runId
    );

    @NonNull @GET("repos/{owner}/{repo}/actions/runs/{runId}/artifacts?per_page=100")
    Observable<Response<ActionsPages.Artifacts>> getArtifacts(
            @Header("forceNetWork") boolean forceNetWork,
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("runId") long runId
    );

    /**
     * Plain-text log of one job. GitHub answers 302 to a signed storage URL; OkHttp follows
     * it and drops the Authorization header on the cross-host hop.
     */
    @NonNull @Streaming @GET("repos/{owner}/{repo}/actions/jobs/{jobId}/logs")
    Observable<Response<ResponseBody>> getJobLog(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("jobId") long jobId
    );
}
