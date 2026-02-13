package com.saferoute.app2025;

public class CrimeData {
    private String id;
    private double latitude;
    private double longitude;
    private String crimeType;
    private String severity;
    private String timestamp;
    private String description;
    private String area;
    private int reportedCount;

    // Constructors
    public CrimeData() {}

    public CrimeData(double latitude, double longitude, String crimeType,
                     String severity, String area) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.crimeType = crimeType;
        this.severity = severity;
        this.area = area;
        this.timestamp = String.valueOf(System.currentTimeMillis());
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getCrimeType() { return crimeType; }
    public void setCrimeType(String crimeType) { this.crimeType = crimeType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public int getReportedCount() { return reportedCount; }
    public void setReportedCount(int reportedCount) { this.reportedCount = reportedCount; }
}