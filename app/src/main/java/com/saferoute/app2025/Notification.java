package com.saferoute.app2025;

public class Notification {
    private String id;
    private String title;
    private String message;
    private String severity;
    private String timestamp;
    private String location;
    private boolean isNew;

    public Notification(String id, String title, String message,
                        String severity, String timestamp,
                        String location, boolean isNew) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.severity = severity;
        this.timestamp = timestamp;
        this.location = location;
        this.isNew = isNew;
    }

    // Getters
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getSeverity() { return severity; }
    public String getTimestamp() { return timestamp; }
    public String getLocation() { return location; }
    public boolean isNew() { return isNew; }
}