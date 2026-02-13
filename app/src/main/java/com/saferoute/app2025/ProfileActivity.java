package com.saferoute.app2025;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import android.content.SharedPreferences;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    // UI Components
    private ImageView profileImage, backButton;
    private TextView userName, userEmail;
    private EditText fullNameInput, phoneInput, ageInput;
    private RadioGroup genderRadioGroup;
    private RadioButton maleRadio, femaleRadio, otherRadio;
    private Button saveButton, editButton;
    private CardView profileCard;
    private TextView accountDate, userId;
    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;
    private FirebaseFirestore db;

    // Profile Data
    private String fullName = "", phone = "", age = "", gender = "";
    private boolean isEditing = false;

    // Image Picker
    private static final int REQUEST_GALLERY = 101;
    private static final int REQUEST_CAMERA = 102;
    private static final int REQUEST_IMAGE_PERMISSION = 103;
    private Uri imageUri;
    private static final String PREFS_NAME = "ProfilePrefs";
    private static final String KEY_PROFILE_IMAGE = "has_profile_image";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupClickListeners();
        loadUserProfile();
        loadProfileImage();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.backButton);

        // Profile Image
        profileImage = findViewById(R.id.profileImage);
        accountDate = findViewById(R.id.accountDate);
        userId = findViewById(R.id.userId);
        // Text Views
        userName = findViewById(R.id.userName);
        userEmail = findViewById(R.id.userEmail);

        // Editable Fields (initially hidden)
        fullNameInput = findViewById(R.id.fullNameInput);
        phoneInput = findViewById(R.id.phoneInput);
        ageInput = findViewById(R.id.ageInput);

        // Gender Selection
        genderRadioGroup = findViewById(R.id.genderRadioGroup);
        maleRadio = findViewById(R.id.maleRadio);
        femaleRadio = findViewById(R.id.femaleRadio);


        // Buttons
        saveButton = findViewById(R.id.saveButton);
        editButton = findViewById(R.id.editButton);

        // Card
        profileCard = findViewById(R.id.profileCard);
    }

    private void setupClickListeners() {
        // Back Button
        backButton.setOnClickListener(v -> finish());

        // Profile Image Click (to change photo)
        profileImage.setOnClickListener(v -> showImageSourceDialog());

        // Edit Button
        editButton.setOnClickListener(v -> {
            isEditing = true;
            updateUI();
        });

        // Save Button
        saveButton.setOnClickListener(v -> {
            if (validateInputs()) {
                saveProfile();
            }
        });
    }

    private void loadUserProfile() {
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Set basic info from Firebase Auth
        userEmail.setText(currentUser.getEmail());

        // Set User ID (first 8 characters of UID)
        if (currentUser.getUid() != null) {
            String shortId = "USER" + currentUser.getUid().substring(0, 6).toUpperCase();
            userId.setText(shortId);
        }

        // Set account creation date
        if (currentUser.getMetadata() != null && currentUser.getMetadata().getCreationTimestamp() > 0) {
            long creationTime = currentUser.getMetadata().getCreationTimestamp();
            String date = getFormattedDate(creationTime);
            accountDate.setText(date);
        }

        if (currentUser.getDisplayName() != null) {
            fullName = currentUser.getDisplayName();
            userName.setText(fullName);
        }

        // Load additional profile data from Firestore
        if (db != null) {
            DocumentReference userRef = db.collection("users").document(currentUser.getUid());
            userRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Load saved profile data
                    fullName = documentSnapshot.getString("fullName");
                    phone = documentSnapshot.getString("phone");
                    age = documentSnapshot.getString("age");
                    gender = documentSnapshot.getString("gender");
                    String photoUrl = documentSnapshot.getString("photoUrl");

                    // Update UI with loaded data
                    updateProfileUI();
                } else {
                    // First time user - show edit mode
                    isEditing = true;
                    updateUI();
                    Toast.makeText(this, "Please complete your profile", Toast.LENGTH_LONG).show();
                }
            }).addOnFailureListener(e -> {
                Toast.makeText(this, "Error loading profile", Toast.LENGTH_SHORT).show();
            });
        }
    }

    // Helper method to format timestamp
    private String getFormattedDate(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM yyyy", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private void updateProfileUI() {
        // Update text views
        if (fullName != null && !fullName.isEmpty()) {
            userName.setText(fullName);
            fullNameInput.setText(fullName);
        }

        if (phone != null && !phone.isEmpty()) {
            phoneInput.setText(phone);
        }

        if (age != null && !age.isEmpty()) {
            ageInput.setText(age);
        }

        if (gender != null && !gender.isEmpty()) {
            switch (gender.toLowerCase()) {
                case "male":
                    maleRadio.setChecked(true);
                    break;
                case "female":
                    femaleRadio.setChecked(true);
                    break;
                case "other":
                    otherRadio.setChecked(true);
                    break;
            }
        }

        updateUI();
    }

    private void updateUI() {
        // Find gender section
        View genderSection = findViewById(R.id.genderSection);

        if (isEditing) {
            // Show editable fields
            fullNameInput.setVisibility(View.VISIBLE);
            phoneInput.setVisibility(View.VISIBLE);
            ageInput.setVisibility(View.VISIBLE);
            if (genderSection != null) genderSection.setVisibility(View.VISIBLE);

            // Hide display text
            userName.setVisibility(View.GONE);

            // Show save button, hide edit button
            saveButton.setVisibility(View.VISIBLE);
            editButton.setVisibility(View.GONE);

            // Enable profile image click
            profileImage.setClickable(true);

        } else {
            // Show display text
            fullNameInput.setVisibility(View.GONE);
            phoneInput.setVisibility(View.GONE);
            ageInput.setVisibility(View.GONE);
            if (genderSection != null) genderSection.setVisibility(View.GONE);

            userName.setVisibility(View.VISIBLE);

            // Show edit button, hide save button
            saveButton.setVisibility(View.GONE);
            editButton.setVisibility(View.VISIBLE);

            // Disable profile image click
            profileImage.setClickable(false);
        }
    }

    private boolean validateInputs() {
        fullName = fullNameInput.getText().toString().trim();
        phone = phoneInput.getText().toString().trim();
        age = ageInput.getText().toString().trim();

        // Get selected gender
        int selectedId = genderRadioGroup.getCheckedRadioButtonId();
        if (selectedId == R.id.maleRadio) {
            gender = "Male";
        } else if (selectedId == R.id.femaleRadio) {
            gender = "Female";

        } else {
            gender = "";
        }

        // Validation
        if (TextUtils.isEmpty(fullName)) {
            fullNameInput.setError("Full name is required");
            return false;
        }

        if (TextUtils.isEmpty(phone)) {
            phoneInput.setError("Phone number is required");
            return false;
        }

        if (phone.length() < 10) {
            phoneInput.setError("Enter valid phone number");
            return false;
        }

        if (TextUtils.isEmpty(age)) {
            ageInput.setError("Age is required");
            return false;
        }

        if (TextUtils.isEmpty(gender)) {
            Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void saveProfile() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Saving profile...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // Prepare profile data
        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("fullName", fullName);
        userProfile.put("email", currentUser.getEmail());
        userProfile.put("phone", phone);
        userProfile.put("age", age);
        userProfile.put("gender", gender);
        userProfile.put("photoUrl", imageUri != null ? imageUri.toString() : "");

        // Save to Firestore
        db.collection("users").document(currentUser.getUid())
                .set(userProfile)
                .addOnSuccessListener(aVoid -> {
                    progressDialog.dismiss();

                    // CORRECTED: Update display name in Firebase Auth
                    if (currentUser != null) {
                        com.google.firebase.auth.UserProfileChangeRequest profileUpdates =
                                new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                        .setDisplayName(fullName)
                                        .build();

                        currentUser.updateProfile(profileUpdates)
                                .addOnCompleteListener(task -> {
                                    // Update UI regardless of Firebase Auth update success
                                    userName.setText(fullName);
                                    isEditing = false;
                                    updateUI();

                                    Toast.makeText(ProfileActivity.this, "Profile saved successfully", Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        // If user is null, just update UI
                        userName.setText(fullName);
                        isEditing = false;
                        updateUI();
                        Toast.makeText(ProfileActivity.this, "Profile saved successfully", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(ProfileActivity.this, "Error saving profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Image Picker Methods
    private void showImageSourceDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Profile Picture")
                .setMessage("Choose source")
                .setPositiveButton("Camera", (dialog, which) -> {
                    if (checkCameraPermission()) {
                        openCamera();
                    } else {
                        requestCameraPermission();
                    }
                })
                .setNegativeButton("Gallery", (dialog, which) -> openGallery())
                .setNeutralButton("Cancel", null)
                .show();
    }

    private boolean checkCameraPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_IMAGE_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_IMAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(intent, REQUEST_CAMERA);
        } else {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_GALLERY);
    }

    private void saveProfileImage(Bitmap bitmap) {
        try {
            // Save to internal storage
            File file = new File(getFilesDir(), "profile_image.jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();

            // Save flag to SharedPreferences
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean(KEY_PROFILE_IMAGE, true);
            editor.apply();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Add this method to load saved image
    private void loadProfileImage() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean hasImage = prefs.getBoolean(KEY_PROFILE_IMAGE, false);

        if (hasImage) {
            try {
                File file = new File(getFilesDir(), "profile_image.jpg");
                if (file.exists()) {
                    Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                    profileImage.setImageBitmap(bitmap);
                }
            } catch (Exception e) {
                // Use default image if error
                profileImage.setImageResource(R.drawable.ic_user);
            }
        }
    }

    // Update onActivityResult to save image
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_CAMERA && data != null) {
                Bundle extras = data.getExtras();
                if (extras != null) {
                    Bitmap imageBitmap = (Bitmap) extras.get("data");
                    profileImage.setImageBitmap(imageBitmap);
                    saveProfileImage(imageBitmap);
                    Toast.makeText(this, "Profile picture saved", Toast.LENGTH_SHORT).show();
                }
            } else if (requestCode == REQUEST_GALLERY && data != null) {
                imageUri = data.getData();
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                    profileImage.setImageBitmap(bitmap);
                    saveProfileImage(bitmap);
                    Toast.makeText(this, "Profile picture saved", Toast.LENGTH_SHORT).show();
                } catch (IOException e) {
                    Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
}

