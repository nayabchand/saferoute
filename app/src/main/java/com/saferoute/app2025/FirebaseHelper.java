package com.saferoute.app2025;

import android.content.Context;
import android.location.Location;
import android.util.Log;
import android.widget.Toast;
import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class FirebaseHelper {
    private static final String TAG = "FirebaseHelper";
    private static final String COLLECTION_INCIDENTS = "incidents";

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private Context context;

    public FirebaseHelper(Context context) {
        this.context = context;
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public void saveIncident(String category, String description, String imagePath,
                             boolean isUnsafeLocation, GeoPoint location,
                             OnSuccessListener<Void> successListener,
                             OnFailureListener failureListener) {

        // Get current user ID
        String userId = auth.getCurrentUser() != null ?
                auth.getCurrentUser().getUid() : "anonymous";
        String userEmail = auth.getCurrentUser() != null ?
                auth.getCurrentUser().getEmail() : "anonymous@email.com";

        // Create incident data
        Map<String, Object> incident = new HashMap<>();
        incident.put("userId", userId);
        incident.put("userEmail", userEmail);
        incident.put("category", category);
        incident.put("description", description);
        incident.put("imagePath", imagePath != null ? imagePath : "");
        incident.put("isUnsafeLocation", isUnsafeLocation);
        incident.put("location", location);
        incident.put("timestamp", new Date());
        incident.put("status", "pending");
        incident.put("verified", false);

        // Generate document ID
        String documentId = "incident_" + System.currentTimeMillis() + "_" + userId.substring(0, 8);

        // Save to Firestore
        db.collection(COLLECTION_INCIDENTS)
                .document(documentId)
                .set(incident)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Incident saved successfully with ID: " + documentId);
                    successListener.onSuccess(aVoid);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving incident: " + e.getMessage());
                    failureListener.onFailure(e);
                });
    }

    public boolean isUserLoggedIn() {
        return auth.getCurrentUser() != null;
    }
}