package com.saferoute.app2025;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.ScaleAnimation;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class SOSEmergencyActivity extends AppCompatActivity {

    // UI Components
    private CardView sosMainButton;
    private TextView sosButtonStatus, statusText, locationStatusText;
    private LinearLayout sosActiveIndicator;
    private CardView statusBanner, addContactDialog, alertConfirmationDialog;
    private View dialogOverlay, locationStatusIndicator;
    private LinearLayout emergencyContactsContainer;
    private NestedScrollView scrollView;

    // State variables
    private boolean isSOSActive = false;
    private List<EmergencyContact> emergencyContacts = new ArrayList<>();

    // Vibration and Sound
    private Vibrator vibrator;

    // Location
    private FusedLocationProviderClient fusedLocationClient;
    private double currentLatitude = 0.0;
    private double currentLongitude = 0.0;
    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;
    private FirebaseFirestore db;

    // Color arrays for random avatar colors
    private final String[] avatarColors = {
            "#1E3A8A",  // Primary Blue
            "#14B8A6",  // Teal
            "#DC2626",  // Red
            "#7C3AED",  // Purple
            "#EA580C",  // Orange
            "#059669",  // Green
            "#DB2777"   // Pink
    };

    // Handler for animations
    private Handler handler = new Handler();
    private Runnable pulseRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_emergency);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        db = FirebaseFirestore.getInstance();

        // Initialize Vibration
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        // Initialize Location
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initializeViews();
        loadEmergencyContactsFromFirestore();
        updateUIState();
    }

    private void initializeViews() {
        // Find all views
        sosMainButton = findViewById(R.id.sosMainButton);
        sosButtonStatus = findViewById(R.id.sosButtonStatus);
        statusText = findViewById(R.id.statusText);
        locationStatusText = findViewById(R.id.locationStatusText);
        sosActiveIndicator = findViewById(R.id.sosActiveIndicator);
        statusBanner = findViewById(R.id.statusBanner);
        locationStatusIndicator = findViewById(R.id.locationStatusIndicator);
        emergencyContactsContainer = findViewById(R.id.emergencyContactsContainer);
        scrollView = findViewById(R.id.scrollView);

        // Dialog views
        addContactDialog = findViewById(R.id.addContactDialog);
        alertConfirmationDialog = findViewById(R.id.alertConfirmationDialog);
        dialogOverlay = findViewById(R.id.dialogOverlay);

        // SOS Button Click Listener
        sosMainButton.setOnClickListener(v -> activateEmergencySOS());

        // Add contact button
        CardView addContactButton = findViewById(R.id.addContactButton);
        addContactButton.setOnClickListener(v -> showAddContactDialog());

        // Back button
        ImageView backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        // Dialog close buttons
        ImageView closeDialogButton = findViewById(R.id.closeDialogButton);
        closeDialogButton.setOnClickListener(v -> hideAddContactDialog());

        ImageView closeAlertDialogButton = findViewById(R.id.closeAlertDialogButton);
        closeAlertDialogButton.setOnClickListener(v -> hideAlertConfirmationDialog());

        CardView okAlertButton = findViewById(R.id.okAlertButton);
        okAlertButton.setOnClickListener(v -> hideAlertConfirmationDialog());

        // Save contact button
        CardView saveContactButton = findViewById(R.id.saveContactButton);
        saveContactButton.setOnClickListener(v -> saveEmergencyContactToFirestore());
    }

    // 🚨 MAIN SOS FUNCTION - UPDATED
    private void activateEmergencySOS() {
        if (!isSOSActive) {
            // 1️⃣ ACTIVATE SOS
            isSOSActive = true;

            // 2️⃣ VIBRATION + SOUND
            playSOSAlert();

            // 3️⃣ GET CURRENT LOCATION
            getCurrentLocation((latitude, longitude) -> {
                // 4️⃣ CREATE MESSAGE WITH LOCATION
                String message = createEmergencyMessage(latitude, longitude);

                // 5️⃣ OPEN WHATSAPP WITH MESSAGE (Single WhatsApp - User selects contacts)
                openWhatsAppWithMessage(message);

                // 6️⃣ SHOW CONFIRMATION
                showAlertConfirmationDialog();
            });

            // 7️⃣ UPDATE UI
            updateUIState();
            startPulseAnimation();

            // Auto hide dialog after 5 seconds
            handler.postDelayed(() -> {
                hideAlertConfirmationDialog();
            }, 5000);

        } else {
            // Deactivate SOS
            deactivateSOS();
        }
    }

    // 🔊 VIBRATION FUNCTION (SOS Pattern)
    private void playSOSAlert() {
        try {
            // VIBRATION PATTERN: 3 short, 3 long, 3 short (SOS in Morse Code)
            long[] pattern = {0, 100, 200, 100, 200, 100, 200, 300, 200, 300, 200, 300, 200, 100, 200, 100, 200, 100};

            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                } else {
                    vibrator.vibrate(pattern, -1);
                }
            }

        } catch (Exception e) {
            Log.e("SOS", "Vibration error: " + e.getMessage());
        }
    }

    // 📍 GET CURRENT LOCATION (Callback based)
    private void getCurrentLocation(LocationCallback callback) {
        // Check location permission
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            // Get last known location
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            currentLatitude = location.getLatitude();
                            currentLongitude = location.getLongitude();
                            callback.onLocationReceived(currentLatitude, currentLongitude);
                        } else {
                            // Location not available
                            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show();
                            callback.onLocationReceived(0, 0);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to get location", Toast.LENGTH_SHORT).show();
                        callback.onLocationReceived(0, 0);
                    });

        } else {
            // Request permission
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);

            callback.onLocationReceived(0, 0);
        }
    }

    // 📝 CREATE EMERGENCY MESSAGE WITH LOCATION
    private String createEmergencyMessage(double latitude, double longitude) {
        // Get user info
        String userName = currentUser != null ? currentUser.getDisplayName() : "SafeRoute User";
        if (userName == null || userName.isEmpty()) userName = "SafeRoute User";

        String time = new SimpleDateFormat("hh:mm a, dd MMM yyyy", Locale.getDefault()).format(new Date());

        // Create Google Maps link if location available
        String locationLink = "Location not available";
        if (latitude != 0 && longitude != 0) {
            locationLink = "https://maps.google.com/?q=" + latitude + "," + longitude;
        }

        return "🚨 *EMERGENCY ALERT* 🚨\n\n" +
                "👤 *Person:* " + userName + "\n" +
                "⏰ *Time:* " + time + "\n" +
                "📍 *Location:* " + locationLink + "\n\n" +
                "❗ *URGENT:* I have activated SOS emergency in SafeRoute App.\n" +
                "Please contact me immediately!\n\n" +
                "This is an automated alert. Please respond quickly.";
    }

    // ✅ METHOD 1: WhatsApp kholega with contact list (User select karega)
    private void openWhatsAppWithMessage(String message) {
        try {
            // WhatsApp directly open karega with message
            Intent whatsappIntent = new Intent(Intent.ACTION_SEND);
            whatsappIntent.setType("text/plain");
            whatsappIntent.setPackage("com.whatsapp");
            whatsappIntent.putExtra(Intent.EXTRA_TEXT, message);

            // Check if WhatsApp is installed
            if (whatsappIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(whatsappIntent);
            } else {
                // WhatsApp not installed, use normal share
                Intent shareIntent = Intent.createChooser(
                        new Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, message),
                        "Send emergency message"
                );
                startActivity(shareIntent);
            }

        } catch (Exception e) {
            Log.e("WhatsApp", "Error opening WhatsApp: " + e.getMessage());
            Toast.makeText(this, "Error opening WhatsApp", Toast.LENGTH_SHORT).show();
        }
    }

    private void deactivateSOS() {
        isSOSActive = false;
        stopPulseAnimation();
        updateUIState();

        // Stop vibration if still vibrating
        if (vibrator != null) {
            vibrator.cancel();
        }

        Toast.makeText(this, "SOS Deactivated", Toast.LENGTH_SHORT).show();
    }

    private void updateUIState() {
        if (isSOSActive) {
            // Active state
            sosMainButton.setCardBackgroundColor(getResources().getColor(R.color.safe_alert));
            sosButtonStatus.setText("SOS ACTIVE");
            sosButtonStatus.setTextColor(getResources().getColor(R.color.safe_alert_light));

            statusBanner.setCardBackgroundColor(getResources().getColor(R.color.safe_alert_light));
            statusText.setText("🚨 WhatsApp opened with emergency message!");
            statusText.setTextColor(getResources().getColor(R.color.safe_alert));

            sosActiveIndicator.setVisibility(View.VISIBLE);
            Animation fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
            sosActiveIndicator.startAnimation(fadeIn);

        } else {
            // Inactive state
            sosMainButton.setCardBackgroundColor(getResources().getColor(R.color.safe_alert));
            sosButtonStatus.setText("TAP FOR SOS");
            sosButtonStatus.setTextColor(getResources().getColor(R.color.safe_alert_light));

            statusBanner.setCardBackgroundColor(getResources().getColor(R.color.safe_surface_variant));
            statusText.setText("Ready to send emergency alerts");
            statusText.setTextColor(getResources().getColor(R.color.safe_primary_dark));

            sosActiveIndicator.setVisibility(View.GONE);
        }
    }

    private void startPulseAnimation() {
        stopPulseAnimation();
        pulseRunnable = new Runnable() {
            @Override
            public void run() {
                ScaleAnimation scaleAnimation = new ScaleAnimation(
                        0.95f, 1.05f, 0.95f, 1.05f,
                        Animation.RELATIVE_TO_SELF, 0.5f,
                        Animation.RELATIVE_TO_SELF, 0.5f
                );
                scaleAnimation.setDuration(800);
                scaleAnimation.setRepeatCount(Animation.INFINITE);
                scaleAnimation.setRepeatMode(Animation.REVERSE);
                sosMainButton.startAnimation(scaleAnimation);
            }
        };
        handler.post(pulseRunnable);
    }

    private void stopPulseAnimation() {
        if (pulseRunnable != null) {
            handler.removeCallbacks(pulseRunnable);
            sosMainButton.clearAnimation();
        }
    }

    // Load contacts from Firestore
    private void loadEmergencyContactsFromFirestore() {
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();

        db.collection("users")
                .document(userId)
                .collection("emergencyContacts")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    emergencyContacts.clear();
                    emergencyContactsContainer.removeAllViews();

                    // Add Firestore contacts
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String name = document.getString("name");
                        String relationship = document.getString("relationship");
                        String phone = document.getString("phone");
                        String avatarColor = document.getString("avatarColor");
                        String contactId = document.getId();

                        if (name != null && phone != null) {
                            EmergencyContact contact = new EmergencyContact(name, relationship, phone, avatarColor);
                            contact.setContactId(contactId);
                            contact.setSystemContact(false);
                            emergencyContacts.add(contact);
                        }
                    }

                    // Render all contacts
                    renderEmergencyContacts();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load contacts", Toast.LENGTH_SHORT).show();
                });
    }

    // Emergency Contacts Management
    private void renderEmergencyContacts() {
        emergencyContactsContainer.removeAllViews();

        for (int i = 0; i < emergencyContacts.size(); i++) {
            EmergencyContact contact = emergencyContacts.get(i);
            View contactView = createContactView(contact, i);
            emergencyContactsContainer.addView(contactView);
        }
    }

    private View createContactView(EmergencyContact contact, int index) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View contactView = inflater.inflate(R.layout.item_emergency_contact, emergencyContactsContainer, false);

        LinearLayout avatarContainer = contactView.findViewById(R.id.avatarContainer);
        TextView avatarText = contactView.findViewById(R.id.avatarText);
        TextView contactName = contactView.findViewById(R.id.contactName);
        TextView contactRelationship = contactView.findViewById(R.id.contactRelationship);
        TextView contactPhone = contactView.findViewById(R.id.contactPhone);
        ImageView callButton = contactView.findViewById(R.id.callButton);
        ImageView deleteButton = contactView.findViewById(R.id.deleteContactButton);
        TextView systemLabel = contactView.findViewById(R.id.systemLabel);

        // Set contact data
        avatarText.setText(contact.getAvatarLetter());
        contactName.setText(contact.getName());
        contactRelationship.setText(contact.getRelationship());
        contactPhone.setText(contact.getPhone());

        // Set avatar color
        android.graphics.drawable.GradientDrawable avatarBg = new android.graphics.drawable.GradientDrawable();
        avatarBg.setColor(android.graphics.Color.parseColor(contact.getAvatarColor()));
        avatarBg.setCornerRadius(100);
        avatarContainer.setBackground(avatarBg);

        // ✅ CALL BUTTON - Dialer open karega
        callButton.setOnClickListener(v -> {
            makePhoneCall(contact.getPhone());
        });

        // Show/hide delete button
        if (contact.isSystemContact()) {
            deleteButton.setVisibility(View.GONE);
            systemLabel.setVisibility(View.VISIBLE);
        } else {
            deleteButton.setVisibility(View.VISIBLE);
            systemLabel.setVisibility(View.GONE);
            deleteButton.setOnClickListener(v -> deleteContactFromFirestore(contact));
        }

        return contactView;
    }

    // Phone call method
    private void makePhoneCall(String phoneNumber) {
        try {
            // Clean phone number
            String cleanNumber = phoneNumber.replaceAll("[\\s\\-\\(\\)]", "");

            if (cleanNumber.isEmpty() || cleanNumber.length() < 3) {
                Toast.makeText(this, "Invalid phone number", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create intent for dialer
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:" + cleanNumber));

            if (callIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(callIntent);
            } else {
                Toast.makeText(this, "No dialer app found", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error making call", Toast.LENGTH_SHORT).show();
            Log.e("SOSActivity", "Call error: " + e.getMessage());
        }
    }

    // ✅ Save contact to Firestore
    private void saveEmergencyContactToFirestore() {
        EditText nameInput = findViewById(R.id.contactNameInput);
        EditText relationshipInput = findViewById(R.id.contactRelationshipInput);
        EditText phoneInput = findViewById(R.id.contactPhoneInput);

        String name = nameInput.getText().toString().trim();
        String relationship = relationshipInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();

        // Validate inputs
        if (TextUtils.isEmpty(name)) {
            nameInput.setError("Name is required");
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            phoneInput.setError("Phone number is required");
            return;
        }

        // Check if user is logged in
        if (currentUser == null) {
            Toast.makeText(this, "Please login to save contacts", Toast.LENGTH_SHORT).show();
            return;
        }

        // Generate random avatar color
        Random random = new Random();
        String avatarColor = avatarColors[random.nextInt(avatarColors.length)];

        // Create contact data for Firestore
        Map<String, Object> contactData = new HashMap<>();
        contactData.put("name", name);
        contactData.put("relationship", relationship);
        contactData.put("phone", phone);
        contactData.put("avatarColor", avatarColor);
        contactData.put("createdAt", FieldValue.serverTimestamp());
        contactData.put("isSystemContact", false);

        String userId = currentUser.getUid();

        // Save to Firestore
        db.collection("users")
                .document(userId)
                .collection("emergencyContacts")
                .add(contactData)
                .addOnSuccessListener(documentReference -> {
                    String contactId = documentReference.getId();

                    EmergencyContact newContact = new EmergencyContact(name, relationship, phone, avatarColor);
                    newContact.setContactId(contactId);
                    newContact.setSystemContact(false);
                    emergencyContacts.add(newContact);

                    renderEmergencyContacts();
                    hideAddContactDialog();
                    Toast.makeText(this, "Contact saved successfully!", Toast.LENGTH_SHORT).show();

                    scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ✅ Delete contact from Firestore
    private void deleteContactFromFirestore(EmergencyContact contact) {
        if (currentUser == null || contact.getContactId() == null) return;

        String userId = currentUser.getUid();

        db.collection("users")
                .document(userId)
                .collection("emergencyContacts")
                .document(contact.getContactId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    emergencyContacts.remove(contact);
                    renderEmergencyContacts();
                    Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Dialog Methods
    private void showAddContactDialog() {
        dialogOverlay.setVisibility(View.VISIBLE);
        dialogOverlay.setAlpha(0f);
        dialogOverlay.animate().alpha(1f).setDuration(300).start();

        addContactDialog.setVisibility(View.VISIBLE);
        addContactDialog.setScaleX(0.8f);
        addContactDialog.setScaleY(0.8f);
        addContactDialog.setAlpha(0f);

        addContactDialog.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(300).start();

        // Clear inputs
        EditText nameInput = findViewById(R.id.contactNameInput);
        EditText relationshipInput = findViewById(R.id.contactRelationshipInput);
        EditText phoneInput = findViewById(R.id.contactPhoneInput);
        nameInput.setText("");
        relationshipInput.setText("");
        phoneInput.setText("");
    }

    private void hideAddContactDialog() {
        dialogOverlay.animate().alpha(0f).setDuration(300)
                .withEndAction(() -> dialogOverlay.setVisibility(View.GONE)).start();

        addContactDialog.animate()
                .scaleX(0.8f).scaleY(0.8f).alpha(0f).setDuration(300)
                .withEndAction(() -> addContactDialog.setVisibility(View.GONE)).start();
    }

    private void showAlertConfirmationDialog() {
        dialogOverlay.setVisibility(View.VISIBLE);
        dialogOverlay.setAlpha(0f);
        dialogOverlay.animate().alpha(1f).setDuration(300).start();

        alertConfirmationDialog.setVisibility(View.VISIBLE);
        alertConfirmationDialog.setScaleX(0.8f);
        alertConfirmationDialog.setScaleY(0.8f);
        alertConfirmationDialog.setAlpha(0f);

        alertConfirmationDialog.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(300).start();
    }

    private void hideAlertConfirmationDialog() {
        dialogOverlay.animate().alpha(0f).setDuration(300)
                .withEndAction(() -> dialogOverlay.setVisibility(View.GONE)).start();

        alertConfirmationDialog.animate()
                .scaleX(0.8f).scaleY(0.8f).alpha(0f).setDuration(300)
                .withEndAction(() -> alertConfirmationDialog.setVisibility(View.GONE)).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPulseAnimation();
        handler.removeCallbacksAndMessages(null);

        // Stop vibration
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    // Location Callback Interface
    private interface LocationCallback {
        void onLocationReceived(double lat, double lon);
    }
}