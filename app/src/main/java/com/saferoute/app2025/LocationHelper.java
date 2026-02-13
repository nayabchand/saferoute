package com.saferoute.app2025;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import androidx.core.app.ActivityCompat;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class LocationHelper {
    private Context context;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private LocationCallback locationCallback;
    private Geocoder geocoder;

    public interface LocationCallback {
        void onLocationReceived(Location location, String address);
        void onLocationError(String error);
    }

    public LocationHelper(Context context) {
        this.context = context;
        this.locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        this.geocoder = new Geocoder(context, Locale.getDefault());
    }

    public void getCurrentLocation(LocationCallback callback) {
        this.locationCallback = callback;

        // Check permissions
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {

            callback.onLocationError("Location permission not granted");
            return;
        }

        // Create location listener
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (location != null) {
                    String address = getAddressFromLocation(location);
                    locationCallback.onLocationReceived(location, address);

                    // Remove updates to save battery
                    locationManager.removeUpdates(this);
                }
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {}

            @Override
            public void onProviderEnabled(String provider) {}

            @Override
            public void onProviderDisabled(String provider) {
                locationCallback.onLocationError("Location provider disabled");
            }
        };

        try {
            // Try GPS first
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER,
                        locationListener, Looper.getMainLooper());
            }
            // Fallback to network
            else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER,
                        locationListener, Looper.getMainLooper());
            }
            // Last resort: passive provider
            else if (ActivityCompat.checkSelfPermission(context,
                    Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

                Location lastLocation = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
                if (lastLocation != null) {
                    String address = getAddressFromLocation(lastLocation);
                    callback.onLocationReceived(lastLocation, address);
                } else {
                    callback.onLocationError("No location available");
                }
            }
        } catch (SecurityException e) {
            callback.onLocationError("Location permission error: " + e.getMessage());
        }
    }

    private String getAddressFromLocation(Location location) {
        try {
            List<Address> addresses = geocoder.getFromLocation(
                    location.getLatitude(),
                    location.getLongitude(),
                    1 // Get only one address
            );

            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);

                // Build address string
                StringBuilder addressBuilder = new StringBuilder();

                // Add locality (city)
                if (address.getLocality() != null) {
                    addressBuilder.append(address.getLocality());
                }
                // Add sublocality (neighborhood)
                else if (address.getSubLocality() != null) {
                    addressBuilder.append(address.getSubLocality());
                }
                // Add admin area (state)
                else if (address.getAdminArea() != null) {
                    addressBuilder.append(address.getAdminArea());
                }

                // If we got an address, return it
                if (addressBuilder.length() > 0) {
                    return addressBuilder.toString();
                }
            }
        } catch (IOException e) {
            Log.e("LocationHelper", "Geocoder error: " + e.getMessage());
        }

        // Fallback: Show coordinates
        return String.format(Locale.getDefault(),
                "%.4f, %.4f",
                location.getLatitude(),
                location.getLongitude());
    }

    public void stopLocationUpdates() {
        if (locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }
    }
}