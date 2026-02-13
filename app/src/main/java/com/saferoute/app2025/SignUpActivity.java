package com.saferoute.app2025;

import android.app.Dialog;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.Window;
import android.widget.CheckBox;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SignUpActivity extends AppCompatActivity {

    // XML IDs from YOUR layout:
    private EditText etEmail, etPassword, etConfirmPassword, etEmergencyContact;
    private ImageView ivEmailIcon, ivPasswordIcon, ivConfirmPasswordIcon, ivEmergencyIcon;
    private ImageView ivShowPassword, ivShowConfirmPassword;
    private Button btnCreateAccount;
    private TextView tvLogin, tvEmailValidation, tvPasswordValidation, tvConfirmPasswordValidation;
    private ProgressBar progressBar;
    private CardView cardView; // Changed from signUpCard to cardView

    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private TextView tvTerms;
    private boolean isPrivacyAccepted = false;

    // Firebase
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views with CORRECT IDs from your XML
        initializeViews();

        // Setup clickable privacy policy text
        setupPrivacyPolicyText();

        // Setup animations
        setupAnimations();

        // Setup click listeners
        setupListeners();

        // Setup focus listeners
        setupFocusListeners();

        // Setup back button handler
        setupBackPressedHandler();
    }

    private void initializeViews() {
        // EditText fields - using IDs from YOUR XML
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        etEmergencyContact = findViewById(R.id.et_emergency_contact);

        // Icons - using IDs from YOUR XML
        ivEmailIcon = findViewById(R.id.iv_email_icon);
        ivPasswordIcon = findViewById(R.id.iv_password_icon);
        ivConfirmPasswordIcon = findViewById(R.id.iv_confirm_password_icon);
        ivEmergencyIcon = findViewById(R.id.iv_emergency_icon);

        // Toggle buttons - using IDs from YOUR XML
        ivShowPassword = findViewById(R.id.iv_show_password);
        ivShowConfirmPassword = findViewById(R.id.iv_show_confirm_password);

        // Buttons and TextViews - using IDs from YOUR XML
        btnCreateAccount = findViewById(R.id.btn_create_account);
        tvLogin = findViewById(R.id.tv_login);
        tvTerms = findViewById(R.id.tv_terms);

        // Validation text views
        tvEmailValidation = findViewById(R.id.tv_email_validation);
        tvPasswordValidation = findViewById(R.id.tv_password_validation);
        tvConfirmPasswordValidation = findViewById(R.id.tv_confirm_password_validation);

        // Progress bar
        progressBar = findViewById(R.id.progress_bar);

        // Card view - using ID from YOUR XML
        cardView = findViewById(R.id.card_view);
    }

    private void setupPrivacyPolicyText() {
        // Make privacy policy text clickable
        SpannableString spannableString = new SpannableString(
                "By creating an account, you agree to our Terms of Service and Privacy Policy"
        );

        // Make "Terms of Service" clickable
        ClickableSpan termsClickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showPrivacyPolicyDialog("Terms of Service");
            }
        };

        // Make "Privacy Policy" clickable
        ClickableSpan privacyClickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showPrivacyPolicyDialog("Privacy Policy");
            }
        };

        // Apply spans to "Terms of Service"
        int termsStart = spannableString.toString().indexOf("Terms of Service");
        int termsEnd = termsStart + "Terms of Service".length();
        if (termsStart >= 0) {
            spannableString.setSpan(termsClickableSpan, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannableString.setSpan(new ForegroundColorSpan(Color.parseColor("#1E3A8A")),
                    termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        // Apply spans to "Privacy Policy"
        int privacyStart = spannableString.toString().indexOf("Privacy Policy");
        int privacyEnd = privacyStart + "Privacy Policy".length();
        if (privacyStart >= 0) {
            spannableString.setSpan(privacyClickableSpan, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannableString.setSpan(new ForegroundColorSpan(Color.parseColor("#1E3A8A")),
                    privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        tvTerms.setText(spannableString);
        tvTerms.setMovementMethod(LinkMovementMethod.getInstance());
        tvTerms.setHighlightColor(Color.TRANSPARENT);
    }

    private void setupAnimations() {
        // Initial card animation
        cardView.setAlpha(0f);
        cardView.setTranslationY(20f);
        cardView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setStartDelay(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Wave animation (if you have this view in your XML)
        ImageView wave = findViewById(R.id.waveAnimation);
        if (wave != null) {
            wave.setTranslationY(100f);
            ObjectAnimator waveAnimator = ObjectAnimator.ofFloat(wave, "translationY", 100f, 0f);
            waveAnimator.setDuration(1500);
            waveAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
            waveAnimator.start();
        }
    }

    private void setupFocusListeners() {
        etEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ivEmailIcon.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                ivEmailIcon.setColorFilter(Color.parseColor("#64748b"));
            }
        });

        etPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ivPasswordIcon.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                ivPasswordIcon.setColorFilter(Color.parseColor("#64748b"));
            }
        });

        etConfirmPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ivConfirmPasswordIcon.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                ivConfirmPasswordIcon.setColorFilter(Color.parseColor("#64748b"));
            }
        });

        etEmergencyContact.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ivEmergencyIcon.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                ivEmergencyIcon.setColorFilter(Color.parseColor("#64748b"));
            }
        });
    }

    private void setupBackPressedHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                cardView.animate()
                        .alpha(0f)
                        .translationY(20f)
                        .setDuration(300)
                        .withEndAction(() -> finish())
                        .start();
            }
        });
    }

    private void setupListeners() {
        // Toggle password visibility
        ivShowPassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            if (isPasswordVisible) {
                etPassword.setTransformationMethod(null);
                ivShowPassword.setImageResource(R.drawable.ic_eye_off);
                ivShowPassword.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                etPassword.setTransformationMethod(new PasswordTransformationMethod());
                ivShowPassword.setImageResource(R.drawable.ic_eye);
                ivShowPassword.setColorFilter(Color.parseColor("#64748b"));
            }
            etPassword.setSelection(etPassword.getText().length());

            v.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(100)
                    .withEndAction(() -> v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start())
                    .start();
        });

        // Toggle confirm password visibility
        ivShowConfirmPassword.setOnClickListener(v -> {
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
            if (isConfirmPasswordVisible) {
                etConfirmPassword.setTransformationMethod(null);
                ivShowConfirmPassword.setImageResource(R.drawable.ic_eye_off);
                ivShowConfirmPassword.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                etConfirmPassword.setTransformationMethod(new PasswordTransformationMethod());
                ivShowConfirmPassword.setImageResource(R.drawable.ic_eye);
                ivShowConfirmPassword.setColorFilter(Color.parseColor("#64748b"));
            }
            etConfirmPassword.setSelection(etConfirmPassword.getText().length());

            v.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(100)
                    .withEndAction(() -> v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start())
                    .start();
        });

        // Sign up button click
        btnCreateAccount.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();
            String emergencyContact = etEmergencyContact.getText().toString().trim();

            // First check if privacy policy is accepted
            if (!isPrivacyAccepted) {
                Toast.makeText(SignUpActivity.this,
                        "Please accept the Privacy Policy to continue", Toast.LENGTH_SHORT).show();
                showPrivacyPolicyDialog("Privacy Policy");
                return;
            }

            if (!validateSignUpForm(email, password, confirmPassword)) {
                return;
            }

            // Button animation
            v.animate()
                    .scaleX(0.98f)
                    .scaleY(0.98f)
                    .setDuration(100)
                    .withEndAction(() -> v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start())
                    .start();

            performSignUp(email, password, emergencyContact);
        });

        // Login link click
        tvLogin.setOnClickListener(v -> {
            v.animate()
                    .scaleX(1.05f)
                    .scaleY(1.05f)
                    .setDuration(100)
                    .withEndAction(() -> v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start())
                    .start();

            // Navigate back to LoginActivity
            Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private boolean validateSignUpForm(String email, String password, String confirmPassword) {
        // Reset validation messages
        tvEmailValidation.setVisibility(View.GONE);
        tvPasswordValidation.setVisibility(View.GONE);
        tvConfirmPasswordValidation.setVisibility(View.GONE);

        boolean isValid = true;

        // Email validation
        if (TextUtils.isEmpty(email)) {
            tvEmailValidation.setText("Email is required");
            tvEmailValidation.setVisibility(View.VISIBLE);
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tvEmailValidation.setText("Please enter a valid email");
            tvEmailValidation.setVisibility(View.VISIBLE);
            isValid = false;
        }

        // Password validation
        if (TextUtils.isEmpty(password)) {
            tvPasswordValidation.setText("Password is required");
            tvPasswordValidation.setVisibility(View.VISIBLE);
            isValid = false;
        } else if (password.length() < 6) {
            tvPasswordValidation.setText("Password must be at least 6 characters");
            tvPasswordValidation.setVisibility(View.VISIBLE);
            isValid = false;
        }

        // Confirm password validation
        if (TextUtils.isEmpty(confirmPassword)) {
            tvConfirmPasswordValidation.setText("Please confirm your password");
            tvConfirmPasswordValidation.setVisibility(View.VISIBLE);
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            tvConfirmPasswordValidation.setText("Passwords do not match");
            tvConfirmPasswordValidation.setVisibility(View.VISIBLE);
            isValid = false;
        }

        return isValid;
    }

    private void performSignUp(String email, String password, String emergencyContact) {
        // Show loading
        btnCreateAccount.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        btnCreateAccount.setText("");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            // Sign up success
                            FirebaseUser user = mAuth.getCurrentUser();

                            // Send email verification
                            if (user != null) {
                                user.sendEmailVerification()
                                        .addOnCompleteListener(new OnCompleteListener<Void>() {
                                            @Override
                                            public void onComplete(@NonNull Task<Void> verificationTask) {
                                                if (verificationTask.isSuccessful()) {
                                                    Toast.makeText(SignUpActivity.this,
                                                            "✅ Verification email sent!\n\nIMPORTANT:\n1. Check your inbox NOW\n2. Click verification link\n3. Return to app & login",
                                                            Toast.LENGTH_LONG).show();
                                                    // Navigate to LoginActivity
                                                    Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
                                                    startActivity(intent);
                                                    finish();
                                                }
                                            }
                                        });
                            }
                        } else {
                            // If sign up fails, display a message to the user
                            btnCreateAccount.setEnabled(true);
                            progressBar.setVisibility(View.GONE);
                            btnCreateAccount.setText("Create Account");

                            String errorMessage = "Registration failed.";
                            if (task.getException() != null) {
                                errorMessage = task.getException().getMessage();
                                // Handle specific Firebase errors
                                if (errorMessage.contains("email address is already")) {
                                    errorMessage = "This email is already registered. Please use another email or sign in.";
                                } else if (errorMessage.contains("badly formatted")) {
                                    errorMessage = "Invalid email format. Please check and try again.";
                                }
                            }
                            Toast.makeText(SignUpActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    // Privacy Policy Dialog Method
    private void showPrivacyPolicyDialog(String title) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);

        LayoutInflater inflater = LayoutInflater.from(this);
        View dialogView = inflater.inflate(R.layout.dialog_privacy_policy, null);
        dialog.setContentView(dialogView);

        // Get references
        TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_title);
        TextView tvPolicyContent = dialogView.findViewById(R.id.tv_policy_content);
        CheckBox cbAgree = dialogView.findViewById(R.id.cb_agree);
        Button btnAccept = dialogView.findViewById(R.id.btn_accept);
        Button btnDecline = dialogView.findViewById(R.id.btn_decline);

        // Set title
        tvTitle.setText(title);

        // Set policy content based on title
        if (title.equals("Privacy Policy")) {
            tvPolicyContent.setText(getPrivacyPolicyText());
        } else {
            tvPolicyContent.setText(getTermsOfServiceText());
        }

        // Set checkbox state
        cbAgree.setChecked(isPrivacyAccepted);

        // Accept button
        btnAccept.setOnClickListener(v -> {
            if (cbAgree.isChecked()) {
                isPrivacyAccepted = true;
                dialog.dismiss();
                Toast.makeText(this, "✓ " + title + " accepted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please check the box to agree", Toast.LENGTH_SHORT).show();
            }
        });

        // Decline button
        btnDecline.setOnClickListener(v -> {
            isPrivacyAccepted = false;
            cbAgree.setChecked(false);
            dialog.dismiss();
            Toast.makeText(this, "You must accept to continue", Toast.LENGTH_SHORT).show();
        });

        // Show dialog
        dialog.show();

        // Adjust dialog window size
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(
                    (int)(getResources().getDisplayMetrics().widthPixels * 0.9),
                    (int)(getResources().getDisplayMetrics().heightPixels * 0.8)
            );
        }
    }

    // Privacy Policy Text
    private String getPrivacyPolicyText() {
        return "Privacy Policy for SafeRoute\n\n" +
                "Last updated: January 15, 2024\n\n" +
                "1. Information We Collect\n\n" +
                "1.1 Personal Information:\n" +
                "- Email address\n" +
                "- Emergency contact number (optional)\n" +
                "- Location data during active navigation\n" +
                "- Incident reports you submit\n\n" +
                "1.2 Usage Data:\n" +
                "- App usage statistics\n" +
                "- Device information\n" +
                "- IP address\n\n" +
                "2. How We Use Your Information\n\n" +
                "We use the information we collect to:\n" +
                "- Provide and maintain our service\n" +
                "- Notify you about changes to our service\n" +
                "- Allow you to participate in interactive features\n" +
                "- Provide customer support\n" +
                "- Gather analysis to improve our service\n" +
                "- Monitor usage of our service\n" +
                "- Detect, prevent and address technical issues\n" +
                "- Send you emergency alerts\n\n" +
                "3. Location Data\n\n" +
                "We collect location data ONLY when:\n" +
                "- You are actively using navigation features\n" +
                "- You submit an incident report\n" +
                "- You enable SOS emergency mode\n\n" +
                "Location data is NOT collected when the app is closed or not in use.\n\n" +
                "4. Data Security\n\n" +
                "We implement security measures to protect your data:\n" +
                "- End-to-end encryption for sensitive data\n" +
                "- Secure server infrastructure\n" +
                "- Regular security audits\n" +
                "- Access controls\n\n" +
                "5. Third-Party Services\n\n" +
                "We use Firebase for:\n" +
                "- Authentication\n" +
                "- Database storage\n" +
                "- Analytics\n\n" +
                "6. Your Rights\n\n" +
                "You have the right to:\n" +
                "- Access your personal data\n" +
                "- Correct inaccurate data\n\n" +

                "7. Changes to This Policy\n\n" +
                "We may update this policy and will notify users of any changes.\n\n" +
                "8. Contact Us\n\n" +
                "For privacy concerns, contact: eeeayazzz@gmail.com\n\n" +
                "By using SafeRoute, you consent to this Privacy Policy.";
    }

    // Terms of Service Text
    private String getTermsOfServiceText() {
        return "Terms of Service for SafeRoute\n\n" +
                "1. Acceptance of Terms\n" +
                "By accessing and using SafeRoute, you accept and agree to be bound by these Terms.\n\n" +
                "2. Description of Service\n" +
                "SafeRoute provides safety navigation and emergency alert services.\n\n" +
                "3. User Responsibilities\n" +
                "You agree to:\n" +
                "- Provide accurate information\n" +
                "- Use the service responsibly\n" +
                "- Not misuse the emergency features\n" +
                "- Keep your account secure\n\n" +
                "4. Emergency Services\n" +
                "SafeRoute is NOT a replacement for:\n" +
                "- Professional emergency services\n" +
                "- Police, fire, or medical services\n" +
                "Always call official emergency numbers in critical situations.\n\n" +
                "5. Limitation of Liability\n" +
                "We are not liable for:\n" +
                "- Any incidents that occur during navigation\n" +
                "- Inaccurate location data\n" +
                "- Service interruptions\n" +
                "- User misuse of the app\n\n" +
                "6. Account Termination\n" +
                "We may terminate accounts that:\n" +
                "- Violate these terms\n" +
                "- Misuse emergency features\n" +
                "- Engage in fraudulent activity\n\n" +
                "7. Governing Law\n" +
                "These terms are governed by applicable laws.\n\n" +
                "8. Contact\n" +
                "For support: eeeayazzz@gmail.com";
    }
}