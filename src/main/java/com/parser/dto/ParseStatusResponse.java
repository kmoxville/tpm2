package com.parser.dto;

public class ParseStatusResponse {
    private int queueSize;
    private int activeTasks;
    private String status;

    public ParseStatusResponse() {}

    public ParseStatusResponse(int queueSize, int activeTasks, String status) {
        this.queueSize = queueSize;
        this.activeTasks = activeTasks;
        this.status = status;
    }

    public int getQueueSize() { return queueSize; }
    public void setQueueSize(int queueSize) { this.queueSize = queueSize; }
    public int getActiveTasks() { return activeTasks; }
    public void setActiveTasks(int activeTasks) { this.activeTasks = activeTasks; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
