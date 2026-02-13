package com.saferoute.app2025;

import android.content.Context;
import android.location.Location;

import androidx.core.content.ContextCompat;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import java.util.ArrayList;
import java.util.List;

public class MapManager {

    private MapView mapView;
    private Context context;
    private MyLocationNewOverlay myLocationOverlay;
    private List<Marker> incidentMarkers = new ArrayList<>();

    public MapManager(Context context, MapView mapView) {
        this.context = context;
        this.mapView = mapView;
        setupMap();
    }

    private void setupMap() {
        // Important: Set user agent
        Configuration.getInstance().setUserAgentValue(context.getPackageName());

        // Set tile source (OpenStreetMap)
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setBuiltInZoomControls(true);
        mapView.setMultiTouchControls(true);

        // Set default location (Islamabad, Pakistan)
        GeoPoint defaultLocation = new GeoPoint(33.6844, 73.0479);
        mapView.getController().setCenter(defaultLocation);
        mapView.getController().setZoom(15.0);

        // Setup location overlay
        setupLocationOverlay();
    }

    private void setupLocationOverlay() {
        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(context), mapView);
        myLocationOverlay.enableMyLocation();
        mapView.getOverlays().add(myLocationOverlay);
    }

    public void centerOnLocation(double latitude, double longitude) {
        GeoPoint point = new GeoPoint(latitude, longitude);
        mapView.getController().animateTo(point);
    }

    public void addIncidentMarker(double latitude, double longitude, String title, String description) {
        GeoPoint point = new GeoPoint(latitude, longitude);
        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle(title);
        marker.setSnippet(description);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        // Set red icon for incidents
        marker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_incident_marker));

        mapView.getOverlays().add(marker);
        incidentMarkers.add(marker);
        mapView.invalidate();
    }

    public void addSafeZoneMarker(double latitude, double longitude, String zoneName) {
        GeoPoint point = new GeoPoint(latitude, longitude);
        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle("Safe Zone: " + zoneName);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        // Set green icon for safe zones
        marker.setIcon(ContextCompat.getDrawable(context, R.drawable.ic_safe_zone_marker));

        mapView.getOverlays().add(marker);
        mapView.invalidate();
    }

    public void drawRoute(List<GeoPoint> points, int color) {
        Polyline line = new Polyline();
        line.setPoints(points);
        line.setColor(color);
        line.setWidth(5.0f);
        mapView.getOverlays().add(line);
        mapView.invalidate();
    }

    public void clearIncidents() {
        for (Marker marker : incidentMarkers) {
            mapView.getOverlays().remove(marker);
        }
        incidentMarkers.clear();
        mapView.invalidate();
    }

    public Location getCurrentLocation() {
        return myLocationOverlay.getLastFix();
    }

    public void onResume() {
        mapView.onResume();
    }

    public void onPause() {
        mapView.onPause();
    }

    public void onDestroy() {
        if (myLocationOverlay != null) {
            myLocationOverlay.disableMyLocation();
        }
    }
}