package com.saferoute.app2025;

import android.util.Log;
import org.osmdroid.util.GeoPoint;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class RouteCalculator {

    private static final String TAG = "RouteCalculator";
    private static final String OSRM_BASE_URL = "https://router.project-osrm.org/route/v1/driving/";

    public interface RouteCallback {
        void onRouteCalculated(List<GeoPoint> routePoints, double distance, double duration, String error);
    }

    public void calculateRoute(GeoPoint start, GeoPoint end, RouteCallback callback) {
        new Thread(() -> {
            try {
                String url = String.format("%s%s,%s;%s,%s?overview=full&geometries=geojson",
                        OSRM_BASE_URL,
                        start.getLongitude(), start.getLatitude(),
                        end.getLongitude(), end.getLatitude());

                Log.d(TAG, "Requesting route from: " + url);

                URL urlObj = new URL(url);
                HttpURLConnection connection = (HttpURLConnection) urlObj.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "SafeRouteApp/1.0");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    String jsonData = response.toString();
                    Log.d(TAG, "Response received");

                    // Parse the route
                    List<GeoPoint> routePoints = parseRouteFromJSON(jsonData);
                    double distance = extractDistance(jsonData);
                    double duration = extractDuration(jsonData);

                    if (routePoints != null && !routePoints.isEmpty()) {
                        Log.d(TAG, String.format("Route calculated: %.1f km, %.0f min",
                                distance/1000, duration/60));

                        callback.onRouteCalculated(routePoints, distance, duration, null);
                    } else {
                        Log.e(TAG, "No route points found");
                        callback.onRouteCalculated(null, 0, 0, "Could not parse route data");
                    }
                } else {
                    Log.e(TAG, "Server error: " + responseCode);
                    callback.onRouteCalculated(null, 0, 0, "Server error: " + responseCode);
                }
            } catch (Exception e) {
                Log.e(TAG, "Route calculation failed: " + e.getMessage());
                callback.onRouteCalculated(null, 0, 0, "Error: " + e.getMessage());
            }
        }).start();
    }

    private List<GeoPoint> parseRouteFromJSON(String json) {
        List<GeoPoint> points = new ArrayList<>();

        try {
            // Find coordinates array
            int coordsIndex = json.indexOf("\"coordinates\":[[");
            if (coordsIndex == -1) {
                // Try different pattern
                coordsIndex = json.indexOf("\"geometry\":{\"coordinates\":[[");
                if (coordsIndex != -1) {
                    coordsIndex = json.indexOf("\"coordinates\":[[", coordsIndex);
                }
            }

            if (coordsIndex == -1) {
                Log.e(TAG, "Coordinates not found in JSON");
                return points;
            }

            coordsIndex += 16; // Move past "\"coordinates\":[["
            int endIndex = json.indexOf("]]", coordsIndex);

            if (endIndex == -1) {
                Log.e(TAG, "End of coordinates not found");
                return points;
            }

            String coordinatesStr = json.substring(coordsIndex, endIndex);

            // Split by ],[ to get individual coordinate pairs
            String[] coordinatePairs = coordinatesStr.split("\\],\\[");

            for (String pair : coordinatePairs) {
                String[] lonLat = pair.split(",");
                if (lonLat.length >= 2) {
                    try {
                        double lon = Double.parseDouble(lonLat[0].trim());
                        double lat = Double.parseDouble(lonLat[1].trim());
                        points.add(new GeoPoint(lat, lon));
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Error parsing coordinates: " + pair);
                    }
                }
            }

            Log.d(TAG, "Parsed " + points.size() + " route points");
        } catch (Exception e) {
            Log.e(TAG, "Error parsing route JSON: " + e.getMessage());
        }

        return points;
    }

    private double extractDistance(String json) {
        try {
            int distanceIndex = json.indexOf("\"distance\":");
            if (distanceIndex == -1) {
                return calculateFallbackDistance(json);
            }

            distanceIndex += 11; // Move past "\"distance\":"
            int endIndex = json.indexOf(",", distanceIndex);
            if (endIndex == -1) {
                endIndex = json.indexOf("}", distanceIndex);
            }

            String distanceStr = json.substring(distanceIndex, endIndex).trim();
            return Double.parseDouble(distanceStr);
        } catch (Exception e) {
            Log.e(TAG, "Error extracting distance: " + e.getMessage());
            return calculateFallbackDistance(json);
        }
    }

    private double extractDuration(String json) {
        try {
            int durationIndex = json.indexOf("\"duration\":");
            if (durationIndex == -1) {
                return 300; // Default 5 minutes
            }

            durationIndex += 11; // Move past "\"duration\":"
            int endIndex = json.indexOf(",", durationIndex);
            if (endIndex == -1) {
                endIndex = json.indexOf("}", durationIndex);
            }

            String durationStr = json.substring(durationIndex, endIndex).trim();
            return Double.parseDouble(durationStr);
        } catch (Exception e) {
            Log.e(TAG, "Error extracting duration: " + e.getMessage());
            return 300; // Default 5 minutes
        }
    }

    private double calculateFallbackDistance(String json) {
        try {
            // Try to parse route points and calculate distance manually
            List<GeoPoint> points = parseRouteFromJSON(json);
            if (points.size() > 1) {
                double totalDistance = 0;
                for (int i = 0; i < points.size() - 1; i++) {
                    totalDistance += points.get(i).distanceToAsDouble(points.get(i + 1));
                }
                Log.d(TAG, "Fallback distance calculated: " + totalDistance + " meters");
                return totalDistance;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in fallback distance calculation: " + e.getMessage());
        }

        // Return a reasonable default distance (1-5 km)
        return 2000 + (Math.random() * 3000);
    }

    // Geocoding using Nominatim
    public void geocodeAddress(String address, GeocodeCallback callback) {
        new Thread(() -> {
            try {
                String url = String.format("https://nominatim.openstreetmap.org/search?q=%s&format=json&limit=1",
                        address.replace(" ", "%20"));

                URL urlObj = new URL(url);
                HttpURLConnection connection = (HttpURLConnection) urlObj.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "SafeRouteApp/1.0");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    String json = response.toString();

                    if (json.contains("\"lat\":")) {
                        int latIndex = json.indexOf("\"lat\":") + 6;
                        int lonIndex = json.indexOf("\"lon\":") + 6;
                        int latEnd = json.indexOf(",", latIndex);
                        int lonEnd = json.indexOf(",", lonIndex);

                        if (latEnd == -1) latEnd = json.indexOf("}", latIndex);
                        if (lonEnd == -1) lonEnd = json.indexOf("}", lonIndex);

                        String latStr = json.substring(latIndex, latEnd).replace("\"", "").trim();
                        String lonStr = json.substring(lonIndex, lonEnd).replace("\"", "").trim();

                        double lat = Double.parseDouble(latStr);
                        double lon = Double.parseDouble(lonStr);

                        // Get display name
                        String displayName = "Destination";
                        int nameIndex = json.indexOf("\"display_name\":\"");
                        if (nameIndex != -1) {
                            nameIndex += 16;
                            int nameEnd = json.indexOf("\"", nameIndex);
                            displayName = json.substring(nameIndex, nameEnd);
                            // Shorten if too long
                            if (displayName.length() > 50) {
                                displayName = displayName.substring(0, 50) + "...";
                            }
                        }

                        callback.onGeocodeResult(new GeoPoint(lat, lon), displayName, null);
                    } else {
                        callback.onGeocodeResult(null, null, "Location not found");
                    }
                } else {
                    callback.onGeocodeResult(null, null, "Geocoding error: " + responseCode);
                }
            } catch (Exception e) {
                callback.onGeocodeResult(null, null, e.getMessage());
            }
        }).start();
    }

    public interface GeocodeCallback {
        void onGeocodeResult(GeoPoint location, String displayName, String error);
    }
}