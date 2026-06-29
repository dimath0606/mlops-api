package com.mlops.exception;

public class LinkedWorkspaceNotFoundException extends RuntimeException {
    private final String workspaceId;

    public LinkedWorkspaceNotFoundException(String workspaceId) {
        super("Workspace with id '" + workspaceId + "' does not exist.");
        this.workspaceId = workspaceId;
    }

    public String getWorkspaceId() { return workspaceId; }
}
