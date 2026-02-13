package com.saferoute.app2025;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.GeoPoint;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportIncidentActivity extends AppCompatActivity {

    // UI Components
    private CardView categoryCard, detailsCard, reviewCard;
    private LinearLayout stepIndicator1, stepIndicator2, stepIndicator3;
    private TextView stepText1, stepText2, stepText3;
    private Button continueButton, backButton, submitButton;

    // Step 1: Category Selection (now CheckBoxes)
    private CheckBox harassmentBtn, poorLightingBtn, suspiciousBtn, theftBtn,
            trafficBtn, assaultBtn, vandalismBtn, otherBtn;
    private CheckBox unsafeLocationCheckbox;

    // Step 2: Details
    private EditText descriptionInput;
    private ImageView incidentImageView;
    private Button captureImageButton;

    // Step 3: Review
    private TextView reviewCategory, reviewDescription, reviewLocation;

    // State
    private int currentStep = 1;
    private String selectedCategory = "";
    private String description = "";
    private String imagePath = "";
    private boolean isUnsafeLocation = false;

    // Camera
    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_GALLERY = 102;
    private static final int REQUEST_STORAGE_PERMISSION = 103;
    private static final int REQUEST_ALL_PERMISSIONS = 104;
    private static final int REQUEST_LOCATION_PERMISSION = 105;
    private String currentPhotoPath;

    // Location
    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation;
    private double latitude = 0.0;
    private double longitude = 0.0;
    private boolean locationObtained = false;

    // Firebase
    private FirebaseHelper firebaseHelper;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_incident);

        // Initialize Firebase Helper
        firebaseHelper = new FirebaseHelper(this);

        // Initialize Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Initialize Progress Dialog
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Please wait...");
        progressDialog.setCancelable(false);

        initializeViews();
        setupClickListeners();
        updateUI();

        // Request location permission
        requestLocationPermission();
    }

    private void initializeViews() {
        // Step Indicators
        stepIndicator1 = findViewById(R.id.stepIndicator1);
        stepIndicator2 = findViewById(R.id.stepIndicator2);
        stepIndicator3 = findViewById(R.id.stepIndicator3);
        stepText1 = findViewById(R.id.stepText1);
        stepText2 = findViewById(R.id.stepText2);
        stepText3 = findViewById(R.id.stepText3);

        // Cards
        categoryCard = findViewById(R.id.categoryCard);
        detailsCard = findViewById(R.id.detailsCard);
        reviewCard = findViewById(R.id.reviewCard);

        // Navigation Buttons
        continueButton = findViewById(R.id.continueButton);
        backButton = findViewById(R.id.backButton);
        submitButton = findViewById(R.id.submitButton);

        // Step 1: Category (CheckBoxes)
        harassmentBtn = findViewById(R.id.harassmentBtn);
        poorLightingBtn = findViewById(R.id.poorLightingBtn);
        suspiciousBtn = findViewById(R.id.suspiciousBtn);
        theftBtn = findViewById(R.id.theftBtn);
        trafficBtn = findViewById(R.id.trafficBtn);
        assaultBtn = findViewById(R.id.assaultBtn);
        vandalismBtn = findViewById(R.id.vandalismBtn);
        otherBtn = findViewById(R.id.otherBtn);
        unsafeLocationCheckbox = findViewById(R.id.unsafeLocationCheckbox);

        // Step 2: Details
        descriptionInput = findViewById(R.id.descriptionInput);
        incidentImageView = findViewById(R.id.incidentImageView);
        captureImageButton = findViewById(R.id.captureImageButton);

        // Step 3: Review
        reviewCategory = findViewById(R.id.reviewCategory);
        reviewDescription = findViewById(R.id.reviewDescription);
        reviewLocation = findViewById(R.id.reviewLocation);
    }

    private void setupClickListeners() {
        // Continue Button
        continueButton.setOnClickListener(v -> {
            if (validateCurrentStep()) {
                currentStep++;
                updateUI();
            }
        });

        // Back Button
        backButton.setOnClickListener(v -> {
            if (currentStep > 1) {
                currentStep--;
                updateUI();
            }
        });

        // Submit Button
        submitButton.setOnClickListener(v -> {
            if (validateCurrentStep()) {
                submitReport();
            }
        });

        // Capture Image Button - Allow both camera and gallery
        captureImageButton.setOnClickListener(v -> {
            showImageSourceDialog();
        });

        // Set click listeners for all CheckBoxes
        View.OnClickListener checkboxClickListener = v -> {
            CheckBox clickedCheckbox = (CheckBox) v;

            if (clickedCheckbox.isChecked()) {
                // Uncheck all other checkboxes
                uncheckAllOtherCheckboxes(clickedCheckbox.getId());
                selectedCategory = clickedCheckbox.getText().toString();
            } else {
                selectedCategory = "";
            }
        };

        harassmentBtn.setOnClickListener(checkboxClickListener);
        poorLightingBtn.setOnClickListener(checkboxClickListener);
        suspiciousBtn.setOnClickListener(checkboxClickListener);
        theftBtn.setOnClickListener(checkboxClickListener);
        trafficBtn.setOnClickListener(checkboxClickListener);
        assaultBtn.setOnClickListener(checkboxClickListener);
        vandalismBtn.setOnClickListener(checkboxClickListener);
        otherBtn.setOnClickListener(checkboxClickListener);

        // Back button in header
        findViewById(R.id.backButtonHeader).setOnClickListener(v -> finish());
    }

    private void uncheckAllOtherCheckboxes(int checkedId) {
        if (checkedId != R.id.harassmentBtn) harassmentBtn.setChecked(false);
        if (checkedId != R.id.poorLightingBtn) poorLightingBtn.setChecked(false);
        if (checkedId != R.id.suspiciousBtn) suspiciousBtn.setChecked(false);
        if (checkedId != R.id.theftBtn) theftBtn.setChecked(false);
        if (checkedId != R.id.trafficBtn) trafficBtn.setChecked(false);
        if (checkedId != R.id.assaultBtn) assaultBtn.setChecked(false);
        if (checkedId != R.id.vandalismBtn) vandalismBtn.setChecked(false);
        if (checkedId != R.id.otherBtn) otherBtn.setChecked(false);
    }

    private void updateUI() {
        // Update step indicators
        updateStepIndicators();

        // Show/hide cards based on current step
        categoryCard.setVisibility(currentStep == 1 ? View.VISIBLE : View.GONE);
        detailsCard.setVisibility(currentStep == 2 ? View.VISIBLE : View.GONE);
        reviewCard.setVisibility(currentStep == 3 ? View.VISIBLE : View.GONE);

        // Update navigation buttons
        backButton.setVisibility(currentStep > 1 ? View.VISIBLE : View.GONE);
        continueButton.setVisibility(currentStep < 3 ? View.VISIBLE : View.GONE);
        submitButton.setVisibility(currentStep == 3 ? View.VISIBLE : View.GONE);

        // Update continue button text
        continueButton.setText(currentStep == 2 ? "Review" : "Continue");

        // If moving to review step, populate review fields
        if (currentStep == 3) {
            populateReviewFields();
        }
    }

    private void updateStepIndicators() {
        // Reset all indicators
        stepIndicator1.setBackgroundColor(Color.parseColor("#F3F4F6"));
        stepIndicator2.setBackgroundColor(Color.parseColor("#F3F4F6"));
        stepIndicator3.setBackgroundColor(Color.parseColor("#F3F4F6"));
        stepText1.setTextColor(Color.parseColor("#9CA3AF"));
        stepText2.setTextColor(Color.parseColor("#9CA3AF"));
        stepText3.setTextColor(Color.parseColor("#9CA3AF"));

        // Get number text views
        TextView step1Text = stepIndicator1.getChildAt(0) instanceof TextView ? (TextView) stepIndicator1.getChildAt(0) : null;
        TextView step2Text = stepIndicator2.getChildAt(0) instanceof TextView ? (TextView) stepIndicator2.getChildAt(0) : null;
        TextView step3Text = stepIndicator3.getChildAt(0) instanceof TextView ? (TextView) stepIndicator3.getChildAt(0) : null;

        // Reset all step numbers
        if (step1Text != null) step1Text.setTextColor(Color.parseColor("#9CA3AF"));
        if (step2Text != null) step2Text.setTextColor(Color.parseColor("#9CA3AF"));
        if (step3Text != null) step3Text.setTextColor(Color.parseColor("#9CA3AF"));

        // Activate current and previous steps
        if (currentStep >= 1) {
            stepIndicator1.setBackgroundColor(Color.parseColor("#1E3A8A"));
            stepText1.setTextColor(Color.parseColor("#1E3A8A"));
            if (step1Text != null) step1Text.setTextColor(Color.WHITE);
        }
        if (currentStep >= 2) {
            stepIndicator2.setBackgroundColor(Color.parseColor("#1E3A8A"));
            stepText2.setTextColor(Color.parseColor("#1E3A8A"));
            if (step2Text != null) step2Text.setTextColor(Color.WHITE);
        }
        if (currentStep >= 3) {
            stepIndicator3.setBackgroundColor(Color.parseColor("#1E3A8A"));
            stepText3.setTextColor(Color.parseColor("#1E3A8A"));
            if (step3Text != null) step3Text.setTextColor(Color.WHITE);
        }
    }

    private boolean validateCurrentStep() {
        switch (currentStep) {
            case 1:
                // Check if any checkbox is checked
                boolean isAnyChecked = harassmentBtn.isChecked() ||
                        poorLightingBtn.isChecked() ||
                        suspiciousBtn.isChecked() ||
                        theftBtn.isChecked() ||
                        trafficBtn.isChecked() ||
                        assaultBtn.isChecked() ||
                        vandalismBtn.isChecked() ||
                        otherBtn.isChecked();

                if (!isAnyChecked) {
                    Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
                    return false;
                }

                // Get selected category
                if (harassmentBtn.isChecked()) selectedCategory = harassmentBtn.getText().toString();
                else if (poorLightingBtn.isChecked()) selectedCategory = poorLightingBtn.getText().toString();
                else if (suspiciousBtn.isChecked()) selectedCategory = suspiciousBtn.getText().toString();
                else if (theftBtn.isChecked()) selectedCategory = theftBtn.getText().toString();
                else if (trafficBtn.isChecked()) selectedCategory = trafficBtn.getText().toString();
                else if (assaultBtn.isChecked()) selectedCategory = assaultBtn.getText().toString();
                else if (vandalismBtn.isChecked()) selectedCategory = vandalismBtn.getText().toString();
                else if (otherBtn.isChecked()) selectedCategory = otherBtn.getText().toString();

                isUnsafeLocation = unsafeLocationCheckbox.isChecked();
                return true;

            case 2:
                description = descriptionInput.getText().toString().trim();
                if (TextUtils.isEmpty(description)) {
                    Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show();
                    return false;
                }
                if (description.length() < 10) {
                    Toast.makeText(this, "Description should be at least 10 characters", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;

            case 3:
                // Check acknowledgement checkbox
                CheckBox acknowledgementCheckbox = findViewById(R.id.acknowledgementCheckbox);
                if (acknowledgementCheckbox != null && !acknowledgementCheckbox.isChecked()) {
                    Toast.makeText(this, "Please confirm the information is accurate", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;

            default:
                return false;
        }
    }

    private void populateReviewFields() {
        reviewCategory.setText("Category: " + selectedCategory);
        reviewDescription.setText("Description: " + description);
        reviewLocation.setText("Location Marked as Unsafe: " + (isUnsafeLocation ? "Yes" : "No"));

        // Display captured image if exists
        if (imagePath != null && !imagePath.isEmpty()) {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                incidentImageView.setImageBitmap(bitmap);
                incidentImageView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void submitReport() {
        progressDialog.setMessage("Getting your location...");
        progressDialog.show();

        // Get current location first
        getCurrentLocation(new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult != null && locationResult.getLastLocation() != null) {
                    currentLocation = locationResult.getLastLocation();
                    latitude = currentLocation.getLatitude();
                    longitude = currentLocation.getLongitude();
                    locationObtained = true;

                    progressDialog.setMessage("Saving report to database...");
                    saveReportToFirebase();
                } else {
                    progressDialog.dismiss();
                    Toast.makeText(ReportIncidentActivity.this,
                            "Could not get location. Using default coordinates.", Toast.LENGTH_SHORT).show();
                    // Use default location (0,0) if location not available
                    saveReportToFirebase();
                }
            }
        });
    }

    private void saveReportToFirebase() {
        // Create GeoPoint from location
        GeoPoint location = new GeoPoint(latitude, longitude);

        // Save to Firebase
        firebaseHelper.saveIncident(
                selectedCategory,
                description,
                imagePath,
                isUnsafeLocation,
                location,
                aVoid -> {
                    // Success
                    progressDialog.dismiss();

                    String successMessage = "✅ Report Submitted Successfully!\n\n" +
                            "📋 Category: " + selectedCategory + "\n" +
                            "📝 Description: " + description + "\n" +
                            "📍 Location: " + String.format("%.6f, %.6f", latitude, longitude) + "\n" +
                            "⚠️ Location Marked: " + (isUnsafeLocation ? "Unsafe" : "Normal") + "\n" +
                            (imagePath != null && !imagePath.isEmpty() ? "📸 Photo: Attached" : "📸 Photo: Not Attached");

                    // Show success dialog
                    new androidx.appcompat.app.AlertDialog.Builder(ReportIncidentActivity.this)
                            .setTitle("Success!")
                            .setMessage(successMessage)
                            .setPositiveButton("OK", (dialog, which) -> {
                                // Return to dashboard
                                finish();
                            })
                            .setIcon(android.R.drawable.ic_dialog_info)
                            .show();
                },
                e -> {
                    // Failure
                    progressDialog.dismiss();

                    new androidx.appcompat.app.AlertDialog.Builder(ReportIncidentActivity.this)
                            .setTitle("Error")
                            .setMessage("Failed to submit report: " + e.getMessage() +
                                    "\n\nPlease check your internet connection and try again.")
                            .setPositiveButton("Try Again", (dialog, which) -> {
                                submitReport();
                            })
                            .setNegativeButton("Cancel", (dialog, which) -> finish())
                            .setIcon(android.R.drawable.ic_dialog_alert)
                            .show();
                }
        );
    }

    // ========== LOCATION METHODS ==========

    private boolean checkLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        if (!checkLocationPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    REQUEST_LOCATION_PERMISSION);
        } else {
            // Permission already granted, get location
            getCurrentLocation(null);
        }
    }

    @SuppressLint("MissingPermission")
    private void getCurrentLocation(LocationCallback callback) {
        if (checkLocationPermission()) {
            LocationRequest locationRequest = LocationRequest.create()
                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                    .setInterval(10000)
                    .setFastestInterval(5000)
                    .setNumUpdates(1);

            if (callback != null) {
                fusedLocationClient.requestLocationUpdates(locationRequest, callback, Looper.getMainLooper());
            } else {
                fusedLocationClient.getLastLocation()
                        .addOnSuccessListener(this, location -> {
                            if (location != null) {
                                currentLocation = location;
                                latitude = location.getLatitude();
                                longitude = location.getLongitude();
                                locationObtained = true;
                                Log.d("Location", "Lat: " + latitude + ", Lon: " + longitude);
                            } else {
                                Log.d("Location", "Location is null");
                            }
                        });
            }
        } else {
            if (callback != null) {
                callback.onLocationResult(null);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Location permission granted
                getCurrentLocation(null);
            } else {
                Toast.makeText(this, "Location permission is required for accurate reporting",
                        Toast.LENGTH_SHORT).show();
            }
        }

        // Handle camera and storage permissions (existing code)
        Log.d("Permission", "Request Code: " + requestCode);

        if (grantResults.length > 0) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted
                if (requestCode == REQUEST_CAMERA_PERMISSION) {
                    // Camera permission granted, now check storage
                    if (checkStoragePermission()) {
                        dispatchTakePictureIntent();
                    } else {
                        requestStoragePermissionForCamera();
                    }
                } else if (requestCode == REQUEST_STORAGE_PERMISSION) {
                    openGallery();
                } else if (requestCode == REQUEST_ALL_PERMISSIONS) {
                    // Storage permission granted after camera
                    if (checkCameraPermission()) {
                        dispatchTakePictureIntent();
                    }
                }
            } else {
                // Permission denied
                if (requestCode == REQUEST_CAMERA_PERMISSION) {
                    Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show();
                } else if (requestCode == REQUEST_STORAGE_PERMISSION || requestCode == REQUEST_ALL_PERMISSIONS) {
                    Toast.makeText(this, "Storage permission is required", Toast.LENGTH_SHORT).show();
                }

                // Optional: Show rationale or direct to settings
                if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) ||
                        shouldShowRequestPermissionRationale(Manifest.permission.READ_EXTERNAL_STORAGE) ||
                        shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_IMAGES)) {

                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Permission Required")
                            .setMessage("This app needs camera and storage permissions to function properly.")
                            .setPositiveButton("Grant", (dialog, which) -> {
                                // Try again
                                if (requestCode == REQUEST_CAMERA_PERMISSION) {
                                    requestCameraPermission();
                                } else {
                                    requestStoragePermission();
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            }
        }
    }

    // ========== IMAGE METHODS (unchanged) ==========

    // Image Selection Methods
    private void showImageSourceDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Add Photo");
        builder.setMessage("Choose photo source");

        builder.setPositiveButton("Camera", (dialog, which) -> {
            if (getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                if (checkCameraPermission()) {
                    // Camera permission granted, check storage permission
                    if (checkStoragePermission()) {
                        dispatchTakePictureIntent();
                    } else {
                        requestStoragePermissionForCamera();
                    }
                } else {
                    requestCameraPermission();
                }
            } else {
                Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Gallery", (dialog, which) -> {
            if (checkStoragePermission()) {
                openGallery();
            } else {
                requestStoragePermission();
            }
        });

        builder.setNeutralButton("Cancel", null);
        builder.show();
    }

    // SIMPLIFIED PERMISSION METHODS
    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ - Only need READ_MEDIA_IMAGES
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            // Android 6.0 to 12 - Need READ_EXTERNAL_STORAGE
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA},
                REQUEST_CAMERA_PERMISSION);
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                    REQUEST_STORAGE_PERMISSION);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQUEST_STORAGE_PERMISSION);
        }
    }

    private void requestStoragePermissionForCamera() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                    REQUEST_ALL_PERMISSIONS);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQUEST_ALL_PERMISSIONS);
        }
    }

    // Camera Methods
    private void dispatchTakePictureIntent() {
        try {
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

            // Check if there's an app that can handle camera intent
            if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
                File photoFile = createImageFile();

                if (photoFile != null) {
                    // Use FileProvider for secure file sharing
                    Uri photoURI = FileProvider.getUriForFile(this,
                            "com.saferoute.app2025.fileprovider",
                            photoFile);

                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

                    startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
                }
            } else {
                Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("CameraError", "Error opening camera", e);
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";

        // Use app-specific directory (works for all Android versions)
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);

        // Create directory if it doesn't exist
        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }

        File image = File.createTempFile(
                imageFileName,
                ".jpg",
                storageDir
        );

        currentPhotoPath = image.getAbsolutePath();
        imagePath = currentPhotoPath;
        return image;
    }

    private void openGallery() {
        try {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            startActivityForResult(intent, REQUEST_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this, "Error opening gallery", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                // Display the captured image
                if (currentPhotoPath != null) {
                    File imgFile = new File(currentPhotoPath);
                    if (imgFile.exists()) {
                        try {
                            Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                            incidentImageView.setImageBitmap(bitmap);
                            incidentImageView.setVisibility(View.VISIBLE);
                            captureImageButton.setText("Change Photo");
                        } catch (Exception e) {
                            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            } else if (requestCode == REQUEST_GALLERY && data != null) {
                // Handle gallery image
                Uri selectedImage = data.getData();
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImage);
                    incidentImageView.setImageBitmap(bitmap);
                    incidentImageView.setVisibility(View.VISIBLE);
                    captureImageButton.setText("Change Photo");

                    // Save the gallery image path
                    imagePath = getRealPathFromURI(selectedImage);
                    currentPhotoPath = imagePath;
                } catch (IOException e) {
                    Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    // Helper method to get real path from URI
    private String getRealPathFromURI(Uri contentUri) {
        try {
            String[] proj = {MediaStore.Images.Media.DATA};
            android.database.Cursor cursor = getContentResolver().query(contentUri, proj, null, null, null);
            if (cursor != null) {
                int column_index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                cursor.moveToFirst();
                String path = cursor.getString(column_index);
                cursor.close();
                return path;
            }
        } catch (Exception e) {
            Log.e("GalleryError", "Error getting path from URI", e);
        }
        return contentUri.getPath();
    }
}