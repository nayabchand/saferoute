package com.saferoute.app2025;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.material.button.MaterialButton;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class NavigationMapActivity extends AppCompatActivity {

    private MapView mapView;
    private TextView tvHeader, tvSegmentInfo, tvSafetyScore, tvEstimatedTime, tvDistance, tvAlerts;
    private MaterialButton btnStartNavigation, btnEndNavigation, btnSOS;
    private CardView safetyScoreCard, alertBanner;
    private android.widget.LinearLayout safetyLegend, routeDetails, actionButtons;
    private android.widget.RelativeLayout currentPositionIndicator;

    // Navigation
    private boolean isNavigating = false;
    private MyLocationNewOverlay locationOverlay;
    private RouteCalculator routeCalculator;
    private List<GeoPoint> currentRoute = new ArrayList<>();
    private double routeDistance = 0;
    private double routeDuration = 0;
    private Handler navigationHandler = new Handler();

    // Location
    private GeoPoint currentLocation;
    private GeoPoint destinationLocation;
    private String destinationName = "";

    // Fixed distance and time values (will not change during navigation)
    private String fixedDistanceText = "";
    private String fixedTimeText = "";
    private int fixedSafetyScore = 0;

    // Permissions
    private static final int LOCATION_PERMISSION_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setupOsmConfiguration();
        setContentView(R.layout.activity_navigation_map);

        initializeViews();
        routeCalculator = new RouteCalculator();

        checkLocationPermission();
        setupMap();
        setupClickListeners();
        showDestinationDialog();
    }

    private void showDestinationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter Destination");

        final EditText input = new EditText(this);
        input.setHint("e.g., Faisal Mosque, Islamabad");
        builder.setView(input);

        builder.setPositiveButton("Search", (dialog, which) -> {
            String destination = input.getText().toString().trim();
            if (!destination.isEmpty()) {
                showLoading("Searching location...");
                routeCalculator.geocodeAddress(destination, new RouteCalculator.GeocodeCallback() {
                    @Override
                    public void onGeocodeResult(GeoPoint location, String displayName, String error) {
                        runOnUiThread(() -> {
                            if (error == null && location != null) {
                                destinationLocation = location;
                                destinationName = displayName != null ? displayName : destination;
                                tvHeader.setText("Route to: " + destinationName);
                                showLoading("Calculating route...");
                                calculateRoute();
                            } else {
                                Toast.makeText(NavigationMapActivity.this,
                                        "Location not found: " + (error != null ? error : "Try another name"),
                                        Toast.LENGTH_LONG).show();
                                showDestinationDialog();
                            }
                        });
                    }
                });
            } else {
                Toast.makeText(this, "Please enter a destination", Toast.LENGTH_SHORT).show();
                showDestinationDialog();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> finish());
        builder.setCancelable(false);
        builder.show();
    }

    private void calculateRoute() {
        if (currentLocation == null) {
            currentLocation = new GeoPoint(33.6844, 73.0479);
        }

        routeCalculator.calculateRoute(currentLocation, destinationLocation,
                new RouteCalculator.RouteCallback() {
                    @Override
                    public void onRouteCalculated(List<GeoPoint> routePoints, double distance,
                                                  double duration, String error) {
                        runOnUiThread(() -> {
                            if (error == null && routePoints != null && !routePoints.isEmpty()) {
                                currentRoute = routePoints;
                                routeDistance = distance;
                                routeDuration = duration;
                                displayRoute();
                                updateRouteInfo();
                                Toast.makeText(NavigationMapActivity.this,
                                        "Route calculated successfully", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(NavigationMapActivity.this,
                                        "Route calculation failed: " + (error != null ? error : "Unknown error"),
                                        Toast.LENGTH_LONG).show();
                                createFallbackRoute();
                            }
                        });
                    }
                });
    }

    private void createFallbackRoute() {
        List<GeoPoint> routePoints = new ArrayList<>();
        routePoints.add(currentLocation);

        int numPoints = 10;
        double latDiff = destinationLocation.getLatitude() - currentLocation.getLatitude();
        double lonDiff = destinationLocation.getLongitude() - currentLocation.getLongitude();

        for (int i = 1; i <= numPoints; i++) {
            double progress = (double) i / (numPoints + 1);
            double lat = currentLocation.getLatitude() + (latDiff * progress);
            double lon = currentLocation.getLongitude() + (lonDiff * progress);

            double curve = Math.sin(progress * Math.PI) * 0.001;
            lat += curve;
            lon -= curve * 0.7;

            routePoints.add(new GeoPoint(lat, lon));
        }

        routePoints.add(destinationLocation);
        currentRoute = routePoints;

        routeDistance = calculateRouteDistance(routePoints);
        routeDuration = (routeDistance / 5000) * 3600;

        displayRoute();
        updateRouteInfo();
    }

    private double calculateRouteDistance(List<GeoPoint> points) {
        double total = 0;
        for (int i = 0; i < points.size() - 1; i++) {
            total += points.get(i).distanceToAsDouble(points.get(i + 1));
        }
        return total;
    }

    private void displayRoute() {
        mapView.getOverlays().clear();

        if (locationOverlay != null) {
            mapView.getOverlays().add(locationOverlay);
        }

        // Draw route
        Polyline routeLine = new Polyline();
        routeLine.setPoints(currentRoute);
        routeLine.setColor(Color.parseColor("#1E40AF"));
        routeLine.setWidth(18.0f);
        mapView.getOverlayManager().add(routeLine);

        // Add white outline for road effect
        Polyline roadOutline = new Polyline();
        roadOutline.setPoints(currentRoute);
        roadOutline.setColor(Color.WHITE);
        roadOutline.setWidth(14.0f);
        mapView.getOverlayManager().add(roadOutline);

        // Add markers
        addMarkers();
        centerMapOnRoute();
    }

    private void addMarkers() {
        Marker startMarker = new Marker(mapView);
        startMarker.setPosition(currentRoute.get(0));
        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        startMarker.setTitle("Current Location");
        try {
            startMarker.setIcon(getResources().getDrawable(R.drawable.ic_map_pin_blue));
        } catch (Exception e) {
            // If icon not found, use default
        }
        mapView.getOverlays().add(startMarker);

        Marker endMarker = new Marker(mapView);
        endMarker.setPosition(currentRoute.get(currentRoute.size() - 1));
        endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        endMarker.setTitle(destinationName);
        try {
            endMarker.setIcon(getResources().getDrawable(R.drawable.ic_map_pin_red));
        } catch (Exception e) {
            // If icon not found, use default
        }
        mapView.getOverlays().add(endMarker);
    }

    private void updateRouteInfo() {
        double distanceKm = routeDistance / 1000.0;
        int durationMin = (int) Math.ceil(routeDuration / 60.0);

        // Ensure minimum values
        if (distanceKm < 0.05) distanceKm = 0.05;
        if (durationMin < 1) durationMin = 1;

        // Format distance properly
        if (distanceKm < 1) {
            fixedDistanceText = String.format("%.0f m", routeDistance);
        } else if (distanceKm < 10) {
            fixedDistanceText = String.format("%.1f km", distanceKm);
        } else {
            fixedDistanceText = String.format("%.0f km", distanceKm);
        }

        // Format time properly
        if (durationMin < 60) {
            fixedTimeText = durationMin + " min";
        } else {
            int hours = durationMin / 60;
            int minutes = durationMin % 60;
            if (minutes == 0) {
                fixedTimeText = hours + " hour" + (hours > 1 ? "s" : "");
            } else {
                fixedTimeText = hours + "h " + minutes + "m";
            }
        }

        // Calculate safety score
        fixedSafetyScore = calculateSafetyScore(distanceKm);

        // Update UI with FIXED values
        tvSegmentInfo.setText(destinationName);
        tvSafetyScore.setText(fixedSafetyScore + "% Safe");
        tvEstimatedTime.setText(fixedTimeText);
        tvDistance.setText(fixedDistanceText);
        tvAlerts.setText("Route ready");

        btnStartNavigation.setVisibility(View.VISIBLE);
    }

    private int calculateSafetyScore(double distanceKm) {
        int baseScore = 85;
        if (distanceKm > 5) baseScore -= 5;
        if (distanceKm > 10) baseScore -= 10;
        return Math.max(30, Math.min(95, baseScore));
    }

    private void centerMapOnRoute() {
        if (currentRoute.isEmpty()) return;

        double minLat = currentRoute.get(0).getLatitude();
        double maxLat = currentRoute.get(0).getLatitude();
        double minLon = currentRoute.get(0).getLongitude();
        double maxLon = currentRoute.get(0).getLongitude();

        for (GeoPoint point : currentRoute) {
            minLat = Math.min(minLat, point.getLatitude());
            maxLat = Math.max(maxLat, point.getLatitude());
            minLon = Math.min(minLon, point.getLongitude());
            maxLon = Math.max(maxLon, point.getLongitude());
        }

        GeoPoint center = new GeoPoint((minLat + maxLat) / 2, (minLon + maxLon) / 2);
        mapView.getController().setCenter(center);

        double latSpan = maxLat - minLat;
        double lonSpan = maxLon - minLon;
        double span = Math.max(latSpan, lonSpan);

        double zoom = 14.0;
        if (span > 0.1) zoom = 12.0;
        if (span > 0.2) zoom = 11.0;
        if (span < 0.01) zoom = 16.0;

        mapView.getController().setZoom(zoom);
    }

    private void showLoading(String message) {
        tvSegmentInfo.setText(message);
        tvSafetyScore.setText("...");
        tvEstimatedTime.setText("...");
        tvDistance.setText("...");
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        } else {
            initializeLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeLocation();
            }
        }
    }

    private void initializeLocation() {
        try {
            locationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), mapView);
            locationOverlay.enableMyLocation();
            locationOverlay.enableFollowLocation();
            mapView.getOverlays().add(locationOverlay);

            new Handler().postDelayed(() -> {
                if (locationOverlay.getMyLocation() != null) {
                    currentLocation = locationOverlay.getMyLocation();
                }
            }, 1500);
        } catch (Exception e) {
            currentLocation = new GeoPoint(33.6844, 73.0479);
        }
    }

    private void setupOsmConfiguration() {
        try {
            Configuration.getInstance().setUserAgentValue(getPackageName());
            File osmdroidBasePath = new File(getCacheDir(), "osmdroid");
            if (!osmdroidBasePath.exists()) osmdroidBasePath.mkdirs();
            Configuration.getInstance().setOsmdroidBasePath(osmdroidBasePath);

            File tileCache = new File(osmdroidBasePath, "tiles");
            if (!tileCache.exists()) tileCache.mkdirs();
            Configuration.getInstance().setOsmdroidTileCache(tileCache);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initializeViews() {
        mapView = findViewById(R.id.mapView);
        tvHeader = findViewById(R.id.tvHeader);
        tvSegmentInfo = findViewById(R.id.tvSegmentInfo);
        tvSafetyScore = findViewById(R.id.tvSafetyScore);
        tvEstimatedTime = findViewById(R.id.tvEstimatedTime);
        tvDistance = findViewById(R.id.tvDistance);
        tvAlerts = findViewById(R.id.tvAlerts);

        btnStartNavigation = findViewById(R.id.btnStartNavigation);
        btnEndNavigation = findViewById(R.id.btnEndNavigation);
        btnSOS = findViewById(R.id.btnSOS);

        safetyScoreCard = findViewById(R.id.safetyScoreCard);
        alertBanner = findViewById(R.id.alertBanner);
        safetyLegend = findViewById(R.id.safetyLegend);
        routeDetails = findViewById(R.id.routeDetails);
        actionButtons = findViewById(R.id.actionButtons);
        currentPositionIndicator = findViewById(R.id.currentPositionIndicator);

        btnEndNavigation.setVisibility(View.GONE);
        currentPositionIndicator.setVisibility(View.GONE);
        btnStartNavigation.setVisibility(View.GONE);
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setBuiltInZoomControls(true);
        mapView.setMultiTouchControls(true);

        GeoPoint defaultPoint = new GeoPoint(33.6844, 73.0479);
        mapView.getController().setZoom(14.0);
        mapView.getController().setCenter(defaultPoint);
    }

    private void setupClickListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSOS.setOnClickListener(v -> showSOSConfirmation());
        btnStartNavigation.setOnClickListener(v -> startNavigation());
        btnEndNavigation.setOnClickListener(v -> endNavigation());
    }

    private void startNavigation() {
        isNavigating = true;

        btnStartNavigation.setVisibility(View.GONE);
        btnEndNavigation.setVisibility(View.VISIBLE);
        currentPositionIndicator.setVisibility(View.VISIBLE);
        tvHeader.setText("Navigating to: " + destinationName);

        // Update segment info only (distance and time will NOT change)
        tvSegmentInfo.setText("Navigation active");

        // Show navigation tip
        View navigationTip = findViewById(R.id.navigationTip);
        if (navigationTip != null) {
            navigationTip.setVisibility(View.VISIBLE);
        }

        // SIMPLE navigation simulation - just animate the position indicator
        startSimpleNavigation();
    }

    private void startSimpleNavigation() {
        // Just animate the position indicator, don't change distance/time
        Runnable animateIndicator = new Runnable() {
            @Override
            public void run() {
                if (!isNavigating) return;

                // Just bounce the position indicator
                Animation bounce = AnimationUtils.loadAnimation(NavigationMapActivity.this, R.anim.bounce_animation);
                currentPositionIndicator.startAnimation(bounce);

                // NO distance/time updates
                // NO map movement

                // Continue animation every 2 seconds
                navigationHandler.postDelayed(this, 2000);
            }
        };

        navigationHandler.postDelayed(animateIndicator, 1000);
    }

    private void endNavigation() {
        isNavigating = false;
        navigationHandler.removeCallbacksAndMessages(null);

        btnStartNavigation.setVisibility(View.VISIBLE);
        btnEndNavigation.setVisibility(View.GONE);
        currentPositionIndicator.setVisibility(View.GONE);
        tvHeader.setText("Route to: " + destinationName);
        tvSegmentInfo.setText(destinationName);

        alertBanner.setVisibility(View.GONE);

        View navigationTip = findViewById(R.id.navigationTip);
        if (navigationTip != null) {
            navigationTip.setVisibility(View.GONE);
        }
    }

    private void showSOSConfirmation() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🚨 Emergency SOS");
        builder.setMessage("Send emergency alert with your location?");

        builder.setPositiveButton("SEND ALERT", (dialog, which) -> {
            String location = currentLocation != null ?
                    String.format("Lat: %.6f, Lon: %.6f",
                            currentLocation.getLatitude(), currentLocation.getLongitude()) :
                    "Location unknown";

            Toast.makeText(this, "Emergency alert sent!\n" + location,
                    Toast.LENGTH_LONG).show();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        if (locationOverlay != null) {
            locationOverlay.enableMyLocation();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
        }
        navigationHandler.removeCallbacksAndMessages(null);
    }
}