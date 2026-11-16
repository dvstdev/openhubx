package com.darktile.openhubx.mvp.model;

import com.google.gson.annotations.SerializedName;

import java.util.Date;

/** A file bundle a workflow run uploaded (GET .../actions/runs/{id}/artifacts). */
public class WorkflowArtifact {

    private long id;
    private String name;
    @SerializedName("size_in_bytes") private long sizeInBytes;
    private boolean expired;
    @SerializedName("created_at") private Date createdAt;
    @SerializedName("expires_at") private Date expiresAt;

    public long getId() { return id; }
    public String getName() { return name; }
    public long getSizeInBytes() { return sizeInBytes; }
    public boolean isExpired() { return expired; }
    public Date getCreatedAt() { return createdAt; }
    public Date getExpiresAt() { return expiresAt; }
}
