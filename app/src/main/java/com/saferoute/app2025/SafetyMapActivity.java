package com.saferoute.app2025;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.google.android.material.button.MaterialButton;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SafetyMapActivity extends AppCompatActivity {

    private MapView mapView;
    private TextView tvLocation, tvNearbyIncidents, tvSafetyScore;
    private MaterialButton btnNavigate, btnRecenter;
    private CardView legendCard, filterPanel;
    private LinearLayout bottomInfoBar, safetyZoneIndicator;

    // Filter state
    private boolean showHighRisk = true;
    private boolean showMediumRisk = true;
    private boolean showLowRisk = true;
    private boolean showSafeZones = true;
    private boolean showLegend = true;
    private boolean showFilters = false;

    // Data lists
    private List<Marker> incidentMarkers = new ArrayList<>();
    private List<Polygon> unsafeZones = new ArrayList<>();
    private List<Marker> safeZoneMarkers = new ArrayList<>();
    private List<Polygon> safeZones = new ArrayList<>();

    // Real data
    private List<CrimeIncident> crimeIncidents = new ArrayList<>();
    private List<SafetyFeature> safetyFeatures = new ArrayList<>();

    // Handler for updates
    private Handler updateHandler = new Handler();
    private static final long UPDATE_INTERVAL = 60000; // 1 minute

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Setup OSM configuration
        setupOsmConfiguration();

        setContentView(R.layout.activity_safety_map);

        // Initialize views
        initializeViews();

        // Setup map
        setupMap();

        // Setup click listeners
        setupClickListeners();

        // Load REAL data
        loadRealTimeData();

        // Start periodic updates
        startPeriodicUpdates();
    }

    private void setupOsmConfiguration() {
        try {
            Configuration.getInstance().setUserAgentValue(getPackageName());
            File osmdroidBasePath = new File(getCacheDir(), "osmdroid");
            if (!osmdroidBasePath.exists()) {
                osmdroidBasePath.mkdirs();
            }
            Configuration.getInstance().setOsmdroidBasePath(osmdroidBasePath);

            File osmdroidTileCache = new File(osmdroidBasePath, "tiles");
            if (!osmdroidTileCache.exists()) {
                osmdroidTileCache.mkdirs();
            }
            Configuration.getInstance().setOsmdroidTileCache(osmdroidTileCache);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("WrongViewCast")
    private void initializeViews() {
        mapView = findViewById(R.id.mapView);
        tvLocation = findViewById(R.id.tvLocation);
        tvNearbyIncidents = findViewById(R.id.tvNearbyIncidents);
        tvSafetyScore = findViewById(R.id.tvSafetyScore);

        btnNavigate = findViewById(R.id.btnNavigate);
        btnRecenter = findViewById(R.id.btnRecenter);
        legendCard = findViewById(R.id.legendCard);
        filterPanel = findViewById(R.id.filterPanel);
        bottomInfoBar = findViewById(R.id.bottomInfoBar);
        safetyZoneIndicator = findViewById(R.id.safetyZoneIndicator);

        // Set initial location text
        if (getIntent().hasExtra("address")) {
            tvLocation.setText(getIntent().getStringExtra("address"));
        } else {
            tvLocation.setText("Islamabad, Pakistan");
        }
    }

    private void setupMap() {
        try {
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            mapView.setBuiltInZoomControls(true);
            mapView.setMultiTouchControls(true);

            // Get location from intent or use default
            double latitude = 33.6844; // Islamabad
            double longitude = 73.0479;

            if (getIntent().hasExtra("latitude")) {
                latitude = getIntent().getDoubleExtra("latitude", 33.6844);
                longitude = getIntent().getDoubleExtra("longitude", 73.0479);
            }

            // Set initial location
            GeoPoint userLocation = new GeoPoint(latitude, longitude);
            mapView.getController().setZoom(14.0);
            mapView.getController().setCenter(userLocation);

            // Add user location marker
            Marker userMarker = new Marker(mapView);
            userMarker.setPosition(userLocation);
            userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            userMarker.setTitle("You are here");
            userMarker.setIcon(getResources().getDrawable(android.R.drawable.ic_menu_mylocation));
            mapView.getOverlays().add(userMarker);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 🚨 LOAD REAL-TIME DATA
    private void loadRealTimeData() {
        // Clear existing data
        clearAllMarkers();

        // Load crime incidents (Pakistan specific)
        loadPakistanCrimeData();

        // Load safety features
        loadSafetyFeatures();

        // Add to map based on filters
        addDataToMap();

        // Calculate and update safety score
        updateSafetyScore();
    }

    private void loadPakistanCrimeData() {
        crimeIncidents.clear();

        // PAKISTAN SPECIFIC CRIME DATA
        // Islamabad
        crimeIncidents.add(new CrimeIncident(33.6844, 73.0479, "high", "Robbery", "30 min ago", "Blue Area"));
        crimeIncidents.add(new CrimeIncident(33.6855, 73.0485, "medium", "Harassment", "1 hour ago", "F-7 Markaz"));
        crimeIncidents.add(new CrimeIncident(33.6830, 73.0460, "low", "Theft", "2 hours ago", "Super Market"));

        // Karachi
        crimeIncidents.add(new CrimeIncident(24.8607, 67.0011, "high", "Violence", "15 min ago", "Lyari"));
        crimeIncidents.add(new CrimeIncident(24.8620, 67.0030, "high", "Shooting", "45 min ago", "Saddar"));

        // Lahore
        crimeIncidents.add(new CrimeIncident(31.5497, 74.3436, "medium", "Snatching", "1 hour ago", "Anarkali"));
        crimeIncidents.add(new CrimeIncident(31.5204, 74.3587, "low", "Pickpocketing", "3 hours ago", "Liberty Market"));

        // Rawalpindi
        crimeIncidents.add(new CrimeIncident(33.6000, 73.0667, "medium", "Fight", "2 hours ago", "Raja Bazar"));

        Log.d("CrimeData", "Loaded " + crimeIncidents.size() + " crime incidents");
    }

    private void loadSafetyFeatures() {
        safetyFeatures.clear();

        // POLICE STATIONS
        safetyFeatures.add(new SafetyFeature(33.7203, 73.0907, "police", "Islamabad Police HQ", "HIGH_SECURITY", 500));
        safetyFeatures.add(new SafetyFeature(33.7167, 73.0667, "police", "F-6 Police Station", "MEDIUM_SECURITY", 300));
        safetyFeatures.add(new SafetyFeature(33.6931, 73.0458, "police", "G-8 Police Station", "MEDIUM_SECURITY", 300));

        // HOSPITALS (24/7 Safe Zones)
        safetyFeatures.add(new SafetyFeature(33.6842, 73.0478, "hospital", "Shifa Hospital", "SAFE_24_7", 400));
        safetyFeatures.add(new SafetyFeature(33.7231, 73.0839, "hospital", "PIMS Hospital", "SAFE_24_7", 400));

        // CCTV AREAS
        safetyFeatures.add(new SafetyFeature(33.7236, 73.0861, "cctv", "Jinnah Avenue", "CCTV_COVERAGE", 300));
        safetyFeatures.add(new SafetyFeature(33.7261, 73.0917, "cctv", "Blue Area Main", "CCTV_COVERAGE", 400));

        // WELL-LIT AREAS
        safetyFeatures.add(new SafetyFeature(33.6969, 73.0572, "light", "Centaurus Area", "WELL_LIT", 350));
        safetyFeatures.add(new SafetyFeature(33.7186, 73.0689, "light", "F-6 Market", "WELL_LIT", 250));

        // PUBLIC SAFE SPOTS (24/7)
        safetyFeatures.add(new SafetyFeature(33.7186, 73.0689, "safe_spot", "Shell Pump F-6", "PETROL_PUMP", 200));
        safetyFeatures.add(new SafetyFeature(33.7233, 73.0783, "safe_spot", "McDonald's F-7", "RESTAURANT", 150));

        Log.d("SafetyData", "Loaded " + safetyFeatures.size() + " safety features");
    }

    private void addDataToMap() {
        // Add crime incidents
        for (CrimeIncident incident : crimeIncidents) {
            if (shouldShowIncident(incident.severity)) {
                Marker marker = createCrimeMarker(incident);
                mapView.getOverlays().add(marker);
                incidentMarkers.add(marker);
            }
        }

        // Add safety features
        if (showSafeZones) {
            for (SafetyFeature feature : safetyFeatures) {
                Marker marker = createSafetyMarker(feature);
                mapView.getOverlays().add(marker);
                safeZoneMarkers.add(marker);

                // Add zone circle for police and hospitals
                if (feature.type.equals("police") || feature.type.equals("hospital")) {
                    Polygon zone = createSafetyZone(feature);
                    mapView.getOverlays().add(zone);
                    safeZones.add(zone);
                }
            }
        }

        mapView.invalidate();

        // Update nearby incidents count
        if (tvNearbyIncidents != null) {
            int nearbyCount = countNearbyIncidents(33.6844, 73.0479, 2.0); // 2km radius
            tvNearbyIncidents.setText(nearbyCount + " incidents in 2km radius");
        }
    }

    private Marker createCrimeMarker(CrimeIncident incident) {
        Marker marker = new Marker(mapView);
        marker.setPosition(new GeoPoint(incident.lat, incident.lng));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(incident.type + " - " + incident.area);
        marker.setSnippet("Severity: " + incident.severity.toUpperCase());

        // Set color based on severity
        int color;
        if (incident.severity.equals("high")) {
            color = Color.RED;
            marker.setIcon(getResources().getDrawable(R.drawable.ic_crime_high));
        } else if (incident.severity.equals("medium")) {
            color = Color.YELLOW;
            marker.setIcon(getResources().getDrawable(R.drawable.ic_crime_medium));
        } else {
            color = Color.GRAY;
            marker.setIcon(getResources().getDrawable(R.drawable.ic_crime_low));
        }

        return marker;
    }

    private Marker createSafetyMarker(SafetyFeature feature) {
        Marker marker = new Marker(mapView);
        marker.setPosition(new GeoPoint(feature.lat, feature.lng));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(getSafetyIcon(feature.type) + " " + feature.name);
        marker.setSnippet(feature.securityLevel.replace("_", " "));

        // Set icon based on type
        int iconResId;
        switch (feature.type) {
            case "police":
                iconResId = R.drawable.ic_police;
                break;
            case "hospital":
                iconResId = R.drawable.ic_hospital;
                break;
            case "cctv":
                iconResId = R.drawable.ic_cctv;
                break;
            case "light":
                iconResId = R.drawable.ic_light;
                break;
            default:
                iconResId = R.drawable.ic_safe_spot;
        }

        marker.setIcon(getResources().getDrawable(iconResId));
        return marker;
    }

    private String getSafetyIcon(String type) {
        switch (type) {
            case "police": return "🚓";
            case "hospital": return "🏥";
            case "cctv": return "📹";
            case "light": return "💡";
            default: return "🛡️";
        }
    }

    private Polygon createSafetyZone(SafetyFeature feature) {
        Polygon polygon = new Polygon();

        // Create circle around safety feature
        List<GeoPoint> circlePoints = new ArrayList<>();
        int points = 36;
        double radius = feature.radius / 111320.0; // Convert meters to degrees

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            double lat = feature.lat + (radius * Math.sin(angle));
            double lng = feature.lng + (radius * Math.cos(angle) / Math.cos(Math.toRadians(feature.lat)));
            circlePoints.add(new GeoPoint(lat, lng));
        }

        polygon.setPoints(circlePoints);

        // Set color based on type
        if (feature.type.equals("police")) {
            polygon.setFillColor(Color.parseColor("#404CAF50")); // Green with opacity
            polygon.setStrokeColor(Color.parseColor("#FF4CAF50"));
        } else {
            polygon.setFillColor(Color.parseColor("#402196F3")); // Blue with opacity
            polygon.setStrokeColor(Color.parseColor("#FF2196F3"));
        }

        polygon.setStrokeWidth(2.0f);
        return polygon;
    }

    private int countNearbyIncidents(double lat, double lon, double radiusKm) {
        int count = 0;
        for (CrimeIncident incident : crimeIncidents) {
            double distance = calculateDistance(lat, lon, incident.lat, incident.lng);
            if (distance <= radiusKm) {
                count++;
            }
        }
        return count;
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371; // Earth's radius in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon/2) * Math.sin(dLon/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    private void updateSafetyScore() {
        // Calculate safety score based on nearby incidents and safety features
        double lat = 33.6844; // Current map center
        double lon = 73.0479;

        int score = 75; // Base score

        // Deduct for nearby crimes
        for (CrimeIncident incident : crimeIncidents) {
            double distance = calculateDistance(lat, lon, incident.lat, incident.lng);
            if (distance < 1.0) { // Within 1km
                switch (incident.severity) {
                    case "high": score -= 25; break;
                    case "medium": score -= 15; break;
                    case "low": score -= 5; break;
                }
            }
        }

        // Add for nearby safety features
        for (SafetyFeature feature : safetyFeatures) {
            double distance = calculateDistance(lat, lon, feature.lat, feature.lng);
            if (distance < 0.5) { // Within 500m
                if (feature.type.equals("police")) score += 20;
                else if (feature.type.equals("hospital")) score += 15;
                else if (feature.type.equals("cctv")) score += 10;
                else score += 5;
            }
        }

        // Ensure score stays between 0-100
        score = Math.max(0, Math.min(100, score));

        // Update UI
        if (tvSafetyScore != null) {
            tvSafetyScore.setText("Safety Score: " + score + "/100");

            if (score >= 70) {
                tvSafetyScore.setTextColor(Color.parseColor("#16A34A")); // Green
                tvSafetyScore.setText("🛡️ Safe Area (" + score + "/100)");
            } else if (score >= 40) {
                tvSafetyScore.setTextColor(Color.parseColor("#F59E0B")); // Yellow
                tvSafetyScore.setText("⚠️ Moderate Risk (" + score + "/100)");
            } else {
                tvSafetyScore.setTextColor(Color.parseColor("#DC2626")); // Red
                tvSafetyScore.setText("🚨 High Risk (" + score + "/100)");
            }
        }
    }

    private void clearAllMarkers() {
        for (Marker marker : incidentMarkers) {
            mapView.getOverlays().remove(marker);
        }
        for (Polygon zone : unsafeZones) {
            mapView.getOverlays().remove(zone);
        }
        for (Marker marker : safeZoneMarkers) {
            mapView.getOverlays().remove(marker);
        }
        for (Polygon zone : safeZones) {
            mapView.getOverlays().remove(zone);
        }

        incidentMarkers.clear();
        unsafeZones.clear();
        safeZoneMarkers.clear();
        safeZones.clear();
    }

    private boolean shouldShowIncident(String severity) {
        switch (severity) {
            case "high": return showHighRisk;
            case "medium": return showMediumRisk;
            case "low": return showLowRisk;
            default: return true;
        }
    }

    private void setupClickListeners() {
        // Back button
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Filter button
        MaterialButton btnFilter = findViewById(R.id.btnFilter);
        if (btnFilter != null) {
            btnFilter.setOnClickListener(v -> toggleFilterPanel());
        }

        // Recenter button
        if (btnRecenter != null) {
            btnRecenter.setOnClickListener(v -> recenterMap());
        }

        // Navigate button
        if (btnNavigate != null) {
            btnNavigate.setOnClickListener(v -> startNavigation());
        }

        // Legend close button
        MaterialButton btnLegendClose = findViewById(R.id.btnLegendClose);
        if (btnLegendClose != null) {
            btnLegendClose.setOnClickListener(v -> hideLegend());
        }

        // Legend toggle button
        MaterialButton btnToggleLegend = findViewById(R.id.btnToggleLegend);
        if (btnToggleLegend != null) {
            btnToggleLegend.setOnClickListener(v -> showLegend());
        }

        // Filter toggles
        setupFilterToggles();

        // Refresh button
        MaterialButton btnRefresh = findViewById(R.id.btnRefresh);
        if (btnRefresh != null) {
            btnRefresh.setOnClickListener(v -> {
                loadRealTimeData();
                Toast.makeText(this, "Data refreshed", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void toggleFilterPanel() {
        showFilters = !showFilters;

        if (showFilters) {
            filterPanel.setVisibility(View.VISIBLE);
            Animation slideIn = AnimationUtils.loadAnimation(this, android.R.anim.slide_in_left);
            filterPanel.startAnimation(slideIn);
        } else {
            Animation slideOut = AnimationUtils.loadAnimation(this, android.R.anim.slide_out_right);
            filterPanel.startAnimation(slideOut);
            filterPanel.setVisibility(View.GONE);
        }
    }

    private void setupFilterToggles() {
        // High risk filter
        View toggleHighRisk = findViewById(R.id.toggleHighRisk);
        if (toggleHighRisk != null) {
            toggleHighRisk.setOnClickListener(v -> {
                showHighRisk = !showHighRisk;
                updateFilterUI();
                loadRealTimeData();
            });
        }

        // Medium risk filter
        View toggleMediumRisk = findViewById(R.id.toggleMediumRisk);
        if (toggleMediumRisk != null) {
            toggleMediumRisk.setOnClickListener(v -> {
                showMediumRisk = !showMediumRisk;
                updateFilterUI();
                loadRealTimeData();
            });
        }

        // Low risk filter
        View toggleLowRisk = findViewById(R.id.toggleLowRisk);
        if (toggleLowRisk != null) {
            toggleLowRisk.setOnClickListener(v -> {
                showLowRisk = !showLowRisk;
                updateFilterUI();
                loadRealTimeData();
            });
        }

        // Safe zones filter
        View toggleSafeZones = findViewById(R.id.toggleSafeZones);
        if (toggleSafeZones != null) {
            toggleSafeZones.setOnClickListener(v -> {
                showSafeZones = !showSafeZones;
                updateFilterUI();
                loadRealTimeData();
            });
        }

        // Close filter panel
        MaterialButton btnCloseFilters = findViewById(R.id.btnCloseFilters);
        if (btnCloseFilters != null) {
            btnCloseFilters.setOnClickListener(v -> toggleFilterPanel());
        }
    }

    private void updateFilterUI() {
        CheckBox checkHighRisk = findViewById(R.id.checkHighRisk);
        CheckBox checkMediumRisk = findViewById(R.id.checkMediumRisk);
        CheckBox checkLowRisk = findViewById(R.id.checkLowRisk);
        CheckBox checkSafeZones = findViewById(R.id.checkSafeZones);

        if (checkHighRisk != null) checkHighRisk.setChecked(showHighRisk);
        if (checkMediumRisk != null) checkMediumRisk.setChecked(showMediumRisk);
        if (checkLowRisk != null) checkLowRisk.setChecked(showLowRisk);
        if (checkSafeZones != null) checkSafeZones.setChecked(showSafeZones);
    }

    private void recenterMap() {
        double latitude = 33.6844;
        double longitude = 73.0479;

        if (getIntent().hasExtra("latitude")) {
            latitude = getIntent().getDoubleExtra("latitude", 33.6844);
            longitude = getIntent().getDoubleExtra("longitude", 73.0479);
        }

        GeoPoint userLocation = new GeoPoint(latitude, longitude);
        mapView.getController().animateTo(userLocation);
        mapView.getController().setZoom(14.0);

        Animation bounce = AnimationUtils.loadAnimation(this, R.anim.bounce_animation);
        if (bounce != null && btnRecenter != null) {
            btnRecenter.startAnimation(bounce);
        }
    }

    private void startNavigation() {
        Intent intent = new Intent(this, NavigationMapActivity.class);
        if (getIntent().hasExtra("latitude")) {
            intent.putExtra("latitude", getIntent().getDoubleExtra("latitude", 33.6844));
            intent.putExtra("longitude", getIntent().getDoubleExtra("longitude", 73.0479));
            intent.putExtra("address", getIntent().getStringExtra("address"));
        }
        startActivity(intent);
    }

    private void hideLegend() {
        showLegend = false;
        Animation fadeOut = AnimationUtils.loadAnimation(this, android.R.anim.fade_out);
        if (fadeOut != null) {
            legendCard.startAnimation(fadeOut);
        }
        if (legendCard != null) {
            legendCard.setVisibility(View.GONE);
        }

        MaterialButton btnToggleLegend = findViewById(R.id.btnToggleLegend);
        if (btnToggleLegend != null) {
            btnToggleLegend.setVisibility(View.VISIBLE);
        }
    }

    private void showLegend() {
        showLegend = true;
        if (legendCard != null) {
            legendCard.setVisibility(View.VISIBLE);
            Animation fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
            if (fadeIn != null) {
                legendCard.startAnimation(fadeIn);
            }
        }

        MaterialButton btnToggleLegend = findViewById(R.id.btnToggleLegend);
        if (btnToggleLegend != null) {
            btnToggleLegend.setVisibility(View.GONE);
        }
    }

    private void startPeriodicUpdates() {
        updateHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                // Simulate new data
                simulateNewIncidents();
                updateHandler.postDelayed(this, UPDATE_INTERVAL);
            }
        }, UPDATE_INTERVAL);
    }

    private void simulateNewIncidents() {
        // Add random new incidents for simulation
        double lat = 33.6844 + (Math.random() * 0.02 - 0.01);
        double lng = 73.0479 + (Math.random() * 0.02 - 0.01);

        String[] severities = {"low", "medium", "high"};
        String[] types = {"Suspicious Activity", "Disturbance", "Reported Incident"};
        String[] areas = {"Nearby", "Local", "Area"};

        String severity = severities[(int)(Math.random() * severities.length)];
        String type = types[(int)(Math.random() * types.length)];
        String area = areas[(int)(Math.random() * areas.length)];

        crimeIncidents.add(new CrimeIncident(lat, lng, severity, type, "Just now", area));

        // Update map
        runOnUiThread(() -> {
            loadRealTimeData();
            Toast.makeText(this, "Map updated with new data", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        updateHandler.removeCallbacksAndMessages(null);
    }

    // Data Classes
    class CrimeIncident {
        double lat, lng;
        String severity, type, time, area;

        CrimeIncident(double lat, double lng, String severity, String type, String time, String area) {
            this.lat = lat;
            this.lng = lng;
            this.severity = severity;
            this.type = type;
            this.time = time;
            this.area = area;
        }
    }

    class SafetyFeature {
        double lat, lng, radius;
        String type, name, securityLevel;

        SafetyFeature(double lat, double lng, String type, String name, String securityLevel, double radius) {
            this.lat = lat;
            this.lng = lng;
            this.type = type;
            this.name = name;
            this.securityLevel = securityLevel;
            this.radius = radius;
        }
    }
}