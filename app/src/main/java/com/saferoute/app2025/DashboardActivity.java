package com.saferoute.app2025;
import android.content.SharedPreferences;
import android.util.Log;
import android.Manifest;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.cardview.widget.CardView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DashboardActivity extends AppCompatActivity {

    // UI Components
    private CardView headerCard, mapPreviewCard, safeWalkCard, safetyMapCard, reportIncidentCard, safetyTipsCard;
    private ImageView menuButton, notificationButton, profileButton;
    private View notificationDot;
    private TextView welcomeText, currentLocationText, safetyTipText, viewAllButton, mapLoadingText;
    private ExtendedFloatingActionButton sosButton;

    // Map Preview
    private MapView mapPreview;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    // Location
    private LocationHelper locationHelper;
    private double currentLat = 0;
    private double currentLng = 0;
    private String currentAddress = "";

    // Animations
    private Handler safetyTipHandler;
    private Runnable safetyTipRunnable;

    // Safety tips list
    private List<String> safetyTips;
    private int currentTipIndex = 0;
    private CardView sosEmergencyCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // IMPORTANT: Initialize OSM Configuration BEFORE setContentView
        setupOSMConfiguration();

        setContentView(R.layout.activity_dashboard);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI components
        initializeViews();

        // Setup user info
        setupUserInfo();

        // Initialize OpenStreetMap
        setupOpenStreetMap();

        // Check and request location permissions
        checkLocationPermissions();

        // Setup click listeners
        setupClickListeners();

        // Setup animations
        setupAnimations();

        // Load safety tips
        loadSafetyTips();
    }

    // ADD THIS METHOD: Initialize OSM Configuration
    private void setupOSMConfiguration() {
        try {
            // IMPORTANT: Set user agent
            Configuration.getInstance().setUserAgentValue(getPackageName());

            // IMPORTANT: Set cache directory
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

    private void initializeViews() {
        // Header
        headerCard = findViewById(R.id.headerCard);
        menuButton = findViewById(R.id.menuButton);
        notificationButton = findViewById(R.id.notificationButton);
        profileButton = findViewById(R.id.profileButton);
        notificationDot = findViewById(R.id.notificationDot);
        welcomeText = findViewById(R.id.welcomeText);
        sosEmergencyCard = findViewById(R.id.sosEmergencyCard);
        // Location
        currentLocationText = findViewById(R.id.currentLocationText);

        // Map preview
        mapPreviewCard = findViewById(R.id.mapPreviewCard);
        mapPreview = findViewById(R.id.mapPreview);
        mapLoadingText = findViewById(R.id.mapLoadingText);

        // Action cards
        safeWalkCard = findViewById(R.id.safeWalkCard);
        safetyMapCard = findViewById(R.id.safetyMapCard);
        reportIncidentCard = findViewById(R.id.reportIncidentCard);

        // Safety tips
        safetyTipsCard = findViewById(R.id.safetyTipsCard);
        safetyTipText = findViewById(R.id.safetyTipText);

        // Recent activity
        viewAllButton = findViewById(R.id.viewAllButton);

        // SOS button
        sosButton = findViewById(R.id.sosButton);
    }

    private void setupOpenStreetMap() {
        try {
            // Important: Set user agent (already done, but double-check)
            Configuration.getInstance().setUserAgentValue(getPackageName());

            // Configure map preview
            mapPreview.setTileSource(TileSourceFactory.MAPNIK);
            mapPreview.setBuiltInZoomControls(false);
            mapPreview.setMultiTouchControls(true);
            mapPreview.getController().setZoom(15.0);

            // Set minimum tile cache
            mapPreview.setMinZoomLevel(3.0);
            mapPreview.setMaxZoomLevel(19.0);

            // ADD: Initialize the map
            mapPreview.onResume();

        } catch (Exception e) {
            mapLoadingText.setText("Map setup error");
            e.printStackTrace();
            // Log the error for debugging
            android.util.Log.e("DashboardActivity", "Map setup error: " + e.getMessage());
        }
    }

    private void setupUserInfo() {
        if (currentUser != null) {
            String userName = currentUser.getDisplayName();
            if (userName != null && !userName.isEmpty()) {
                welcomeText.setText("Welcome back, " + userName);
            } else {
                welcomeText.setText("Welcome back");
            }
        }
    }

    private void checkLocationPermissions() {
        // Check if permissions are granted
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {

            // Request permissions
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    100);

            // Show default location until permission granted
            currentLocationText.setText("Grant location permission");
            mapLoadingText.setText("Enable location for map");
        } else {
            // Permissions already granted, get current location
            getCurrentLocation();
        }
    }

    private void getCurrentLocation() {
        locationHelper = new LocationHelper(this);

        // Show loading message
        currentLocationText.setText("Getting your location...");
        mapLoadingText.setText("Loading map...");

        locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationReceived(Location location, String address) {
                // Store location
                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                currentAddress = address;

                // Update UI with real location
                runOnUiThread(() -> {
                    currentLocationText.setText(address);
                    updateMapPreview(location);
                    saveLocationToPreferences();
                });
            }

            @Override
            public void onLocationError(String error) {
                runOnUiThread(() -> {
                    // Try to get last known location
                    try {
                        android.location.LocationManager locationManager = (android.location.LocationManager) getSystemService(LOCATION_SERVICE);
                        if (ActivityCompat.checkSelfPermission(DashboardActivity.this,
                                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

                            Location lastLocation = locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                            if (lastLocation == null) {
                                lastLocation = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                            }

                            if (lastLocation != null) {
                                currentLat = lastLocation.getLatitude();
                                currentLng = lastLocation.getLongitude();
                                currentAddress = "Your location";

                                currentLocationText.setText("Your location (last known)");
                                updateMapPreview(lastLocation);
                                saveLocationToPreferences();
                            } else {
                                // No location available
                                currentLocationText.setText("Enable location services");
                                mapLoadingText.setText("Map unavailable");
                            }
                        }
                    } catch (Exception e) {
                        currentLocationText.setText("Location service error");
                        mapLoadingText.setText("Map error");
                    }
                });
            }
        });
    }

    private void updateMapPreview(Location location) {
        if (mapPreview != null && location != null) {
            try {
                // Hide loading text
                mapLoadingText.setVisibility(View.GONE);

                // Set map center to user's location
                GeoPoint userLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
                mapPreview.getController().setCenter(userLocation);

                // Add marker at user's location
                Marker userMarker = new Marker(mapPreview);
                userMarker.setPosition(userLocation);
                userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                userMarker.setTitle("You are here");

                // Clear existing overlays
                mapPreview.getOverlays().clear();
                mapPreview.getOverlays().add(userMarker);
                mapPreview.invalidate();

                Toast.makeText(this, "Map loaded with your location", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                mapLoadingText.setText("Map error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void saveLocationToPreferences() {
        getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                .edit()
                .putString("last_address", currentAddress)
                .putFloat("last_latitude", (float) currentLat)
                .putFloat("last_longitude", (float) currentLng)
                .apply();
    }

    private void setupClickListeners() {
        // Menu button
        menuButton.setOnClickListener(v -> {
            showMenuDialog();
        });

        // Notification button
        notificationButton.setOnClickListener(v -> {
            animateButtonClick(v);
            Intent intent = new Intent(DashboardActivity.this, NotificationsActivity.class);
            startActivity(intent);
        });

        // Profile button
        profileButton.setOnClickListener(v -> {
            animateButtonClick(v);
            Intent intent = new Intent(DashboardActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        // Map preview card - OPEN SAFETY MAP
        mapPreviewCard.setOnClickListener(v -> {
            animateCardClick(v);
            openSafetyMapActivity();
        });

        // Safe Walk card - OPEN NAVIGATION MAP
        safeWalkCard.setOnClickListener(v -> {
            animateCardClick(v);
            openNavigationMapActivity();
        });

        // Safety Map card - OPEN SAFETY MAP
        safetyMapCard.setOnClickListener(v -> {
            animateCardClick(v);
            openSafetyMapActivity();
        });

        // Report Incident card
        reportIncidentCard.setOnClickListener(v -> {
            animateCardClick(v);
            Intent intent = new Intent(DashboardActivity.this, ReportIncidentActivity.class);
            startActivity(intent);
        });

        // Navigate button (on map preview) - OPEN NAVIGATION MAP
        findViewById(R.id.navigateButton).setOnClickListener(v -> {
            animateButtonClick(v);
            openNavigationMapActivity();
        });

        // View All button for recent activity
        viewAllButton.setOnClickListener(v -> {
            animateTextClick(v);
            Intent intent = new Intent(DashboardActivity.this, ActivityHistoryActivity.class);
            startActivity(intent);
        });

        sosButton.setOnClickListener(v -> {
            // Opens the full SOS Emergency Activity
            Intent intent = new Intent(DashboardActivity.this, SOSEmergencyActivity.class);
            startActivity(intent);
        });

        // Safety tips card (tap to show next tip)
        safetyTipsCard.setOnClickListener(v -> {
            showNextSafetyTip();
        });
        sosEmergencyCard.setOnClickListener(v -> {
            animateCardClick(v);
            Intent intent = new Intent(DashboardActivity.this, SOSEmergencyActivity.class);
            startActivity(intent);
        });
    }
    private void showMenuDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Menu");

        String[] menuItems = {"Edit Profile", "Logout"};

        builder.setItems(menuItems, (dialog, which) -> {
            switch (which) {
                case 0: // Edit Profile
                    Intent profileIntent = new Intent(DashboardActivity.this, ProfileActivity.class);
                    startActivity(profileIntent);
                    break;

                case 1: // Logout
                    logoutUser();
                    break;
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // Add logout method:
    private void logoutUser() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Logout");
        builder.setMessage("Are you sure you want to logout?");

        builder.setPositiveButton("Logout", (dialog, which) -> {
            // Clear all preferences
            try {
                SharedPreferences prefs = getSharedPreferences("saferoute_prefs", MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.clear(); // Clear ALL preferences
                editor.apply();

                Log.d("Logout", "All preferences cleared");
            } catch (Exception e) {
                Log.e("Logout", "Error clearing preferences: " + e.getMessage());
            }

            // Firebase logout
            if (mAuth != null) {
                mAuth.signOut();
                Log.d("Logout", "Firebase user signed out");
            }

            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

            // Navigate to MainActivity (which will show onboarding)
            Intent intent = new Intent(DashboardActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
    private void openNavigationMapActivity() {
        Intent intent = new Intent(DashboardActivity.this, NavigationMapActivity.class);

        // Use current location if available
        if (currentLat != 0 && currentLng != 0) {
            intent.putExtra("latitude", currentLat);
            intent.putExtra("longitude", currentLng);
            intent.putExtra("address", currentAddress);
        } else {
            // Get from preferences
            float lat = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getFloat("last_latitude", 0);
            float lng = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getFloat("last_longitude", 0);
            String address = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getString("last_address", "");

            if (lat != 0 && lng != 0) {
                intent.putExtra("latitude", (double) lat);
                intent.putExtra("longitude", (double) lng);
                intent.putExtra("address", address);
            }
        }

        startActivity(intent);
    }

    private void openSafetyMapActivity() {
        Intent intent = new Intent(DashboardActivity.this, SafetyMapActivity.class);

        // Use current location if available
        if (currentLat != 0 && currentLng != 0) {
            intent.putExtra("latitude", currentLat);
            intent.putExtra("longitude", currentLng);
            intent.putExtra("address", currentAddress);
        } else {
            // Get from preferences
            float lat = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getFloat("last_latitude", 0);
            float lng = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getFloat("last_longitude", 0);
            String address = getSharedPreferences("LocationPrefs", MODE_PRIVATE)
                    .getString("last_address", "");

            if (lat != 0 && lng != 0) {
                intent.putExtra("latitude", (double) lat);
                intent.putExtra("longitude", (double) lng);
                intent.putExtra("address", address);
            }
        }

        startActivity(intent);
    }

    private void setupAnimations() {
        // Initial card animations
        headerCard.setAlpha(0f);
        headerCard.setTranslationY(-50f);
        headerCard.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(new OvershootInterpolator(0.5f))
                .start();

        // Location container animation
        findViewById(R.id.locationContainer).setAlpha(0f);
        findViewById(R.id.locationContainer).animate()
                .alpha(1f)
                .setStartDelay(300)
                .setDuration(400)
                .start();

        // Map preview animation
        mapPreviewCard.setScaleX(0.95f);
        mapPreviewCard.setScaleY(0.95f);
        mapPreviewCard.setAlpha(0f);
        mapPreviewCard.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setStartDelay(400)
                .setDuration(600)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Action cards staggered animation
        animateCardStaggered(safeWalkCard, 500);
        animateCardStaggered(safetyMapCard, 550);
        animateCardStaggered(reportIncidentCard, 600);
        animateCardStaggered(sosEmergencyCard, 650);

        // Safety tips animation
        safetyTipsCard.setAlpha(0f);
        safetyTipsCard.animate()
                .alpha(1f)
                .setStartDelay(700)
                .setDuration(400)
                .start();

        // Recent activity animation
        findViewById(R.id.recentActivityContainer).setAlpha(0f);
        findViewById(R.id.recentActivityContainer).animate()
                .alpha(1f)
                .setStartDelay(800)
                .setDuration(400)
                .start();

        // SOS button animation
        sosButton.setScaleX(0f);
        sosButton.setScaleY(0f);
        sosButton.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(900)
                .setDuration(600)
                .setInterpolator(new OvershootInterpolator(1.0f))
                .start();

        // Check notifications
        checkNotifications();
    }

    private void showSOSConfirmationDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("🚨 EMERGENCY SOS");
        builder.setMessage("This will send your live location and emergency alert to your trusted contacts. Are you sure you want to activate SOS?");

        builder.setPositiveButton("ACTIVATE SOS", (dialog, which) -> {
            activateSOS();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        builder.setNeutralButton("Edit Contacts", (dialog, which) -> {
            Intent intent = new Intent(DashboardActivity.this, EmergencyContact.class);
            startActivity(intent);
        });

        android.app.AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void activateSOS() {
        // Show loading
        sosButton.setEnabled(false);
        sosButton.setText("ACTIVATING...");

        // Simulate SOS activation
        new Handler().postDelayed(() -> {
            Toast.makeText(DashboardActivity.this,
                    "SOS Activated! Emergency contacts notified.",
                    Toast.LENGTH_LONG).show();

            // Reset button
            sosButton.setEnabled(true);
            sosButton.setText("EMERGENCY SOS");

        }, 1500);
    }

    private void checkNotifications() {
        // Show notification dot
        notificationDot.setVisibility(View.VISIBLE);

        ValueAnimator animator = ValueAnimator.ofFloat(1f, 1.2f, 1f);
        animator.setDuration(1000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(animation -> {
            float scale = (float) animation.getAnimatedValue();
            notificationDot.setScaleX(scale);
            notificationDot.setScaleY(scale);
        });
        animator.start();
    }

    // Helper animation methods
    private void animateCardStaggered(View card, int delay) {
        card.setAlpha(0f);
        card.setTranslationY(20f);
        card.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(400)
                .start();
    }

    private void animateButtonClick(View view) {
        view.animate()
                .scaleX(0.95f)
                .scaleY(0.95f)
                .setDuration(100)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start())
                .start();
    }

    private void animateCardClick(View view) {
        view.animate()
                .scaleX(0.98f)
                .scaleY(0.98f)
                .setDuration(100)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start())
                .start();
    }

    private void animateTextClick(View view) {
        view.animate()
                .scaleX(1.05f)
                .scaleY(1.05f)
                .setDuration(100)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start())
                .start();
    }

    private void loadSafetyTips() {
        safetyTips = new ArrayList<>();
        safetyTips.add("Always share your live location with trusted contacts when walking alone at night.");
        safetyTips.add("Stick to well-lit routes and avoid shortcuts through dark alleys or parks.");
        safetyTips.add("Keep your phone charged and easily accessible while walking.");
        safetyTips.add("Trust your instincts - if something feels wrong, leave the area immediately.");
        safetyTips.add("Walk confidently and be aware of your surroundings at all times.");
        safetyTips.add("Avoid using headphones at high volume so you can hear approaching vehicles or people.");

        safetyTipHandler = new Handler();
        safetyTipRunnable = new Runnable() {
            @Override
            public void run() {
                showNextSafetyTip();
                safetyTipHandler.postDelayed(this, 10000);
            }
        };
        safetyTipHandler.postDelayed(safetyTipRunnable, 10000);
    }

    private void showNextSafetyTip() {
        if (safetyTips == null || safetyTips.isEmpty()) return;

        currentTipIndex = (currentTipIndex + 1) % safetyTips.size();
        String newTip = safetyTips.get(currentTipIndex);

        safetyTipText.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction(() -> {
                    safetyTipText.setText(newTip);
                    safetyTipText.animate()
                            .alpha(1f)
                            .setDuration(300)
                            .start();
                })
                .start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapPreview != null) {
            mapPreview.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapPreview != null) {
            mapPreview.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up location updates
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
        if (safetyTipHandler != null) {
            safetyTipHandler.removeCallbacks(safetyTipRunnable);
        }
    }
}