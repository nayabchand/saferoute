package com.saferoute.app2025;

public class SafetyZone {
    private String id;
    private String name;
    private String type; // "police_station", "hospital", "cctv_area", "well_lit", "public_area"
    private double latitude;
    private double longitude;
    private double radius; // in meters
    private int safetyScore; // 1-100
    private String lastUpdated;
    private boolean isActive24x7;

    // Constructors
    public SafetyZone() {}

    public SafetyZone(String name, String type, double latitude, double longitude,
                      double radius, int safetyScore) {
        this.name = name;
        this.type = type;
        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
        this.safetyScore = safetyScore;
        this.lastUpdated = String.valueOf(System.currentTimeMillis());
        this.isActive24x7 = type.equals("hospital") || type.equals("police_station");
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getRadius() { return radius; }
    public void setRadius(double radius) { this.radius = radius; }

    public int getSafetyScore() { return safetyScore; }
    public void setSafetyScore(int safetyScore) { this.safetyScore = safetyScore; }

    public String getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated = lastUpdated; }

    public boolean isActive24x7() { return isActive24x7; }
    public void setActive24x7(boolean active24x7) { isActive24x7 = active24x7; }
}