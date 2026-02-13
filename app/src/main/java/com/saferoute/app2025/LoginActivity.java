package com.saferoute.app2025;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private EditText emailInput, passwordInput;
    private ImageView emailIcon, passwordIcon, togglePassword;
    private Button loginButton;
    private TextView forgotPassword, signUpLink;
    private CardView loginCard;
    private boolean isPasswordVisible = false;

    // Firebase
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();

        // Setup animations
        setupAnimations();

        // Setup click listeners
        setupListeners();

        // Setup focus listeners for input fields
        setupFocusListeners();

        // Setup back button handler
        setupBackPressedHandler();
    }

    private void initializeViews() {
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        emailIcon = findViewById(R.id.emailIcon);
        passwordIcon = findViewById(R.id.passwordIcon);
        togglePassword = findViewById(R.id.togglePassword);
        loginButton = findViewById(R.id.loginButton);
        forgotPassword = findViewById(R.id.forgotPassword);
        signUpLink = findViewById(R.id.signUpLink);
        loginCard = findViewById(R.id.loginCard);
    }

    private void setupAnimations() {
        // Initial card animation
        loginCard.setAlpha(0f);
        loginCard.setTranslationY(20f);

        loginCard.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setStartDelay(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Logo animation
        CardView logoCard = findViewById(R.id.logoCard);
        logoCard.setScaleX(0f);
        logoCard.setScaleY(0f);

        logoCard.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(800)
                .setStartDelay(500)
                .setInterpolator(new OvershootInterpolator(1.0f))
                .start();

        // Tagline animation
        TextView tagline = findViewById(R.id.tagline);
        tagline.setAlpha(0f);
        tagline.setTranslationY(10f);
        tagline.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .setStartDelay(800)
                .start();

        // Input fields animation
        animateInputFields();

        // Wave animation
        ImageView wave = findViewById(R.id.waveAnimation);
        wave.setTranslationY(100f);
        ObjectAnimator waveAnimator = ObjectAnimator.ofFloat(wave, "translationY", 100f, 0f);
        waveAnimator.setDuration(1500);
        waveAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        waveAnimator.start();
    }

    private void animateInputFields() {
        // Email input animation
        emailInput.setAlpha(0f);
        emailInput.setTranslationX(-20f);
        emailInput.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(400)
                .setStartDelay(900)
                .start();

        // Password input animation
        passwordInput.setAlpha(0f);
        passwordInput.setTranslationX(-20f);
        passwordInput.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(400)
                .setStartDelay(1000)
                .start();

        // Forgot password animation
        forgotPassword.setAlpha(0f);
        forgotPassword.animate()
                .alpha(1f)
                .setDuration(400)
                .setStartDelay(1100)
                .start();

        // Login button animation
        loginButton.setAlpha(0f);
        loginButton.setTranslationY(10f);
        loginButton.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setStartDelay(1200)
                .start();

        // Sign up link animation
        signUpLink.setAlpha(0f);
        signUpLink.animate()
                .alpha(1f)
                .setDuration(400)
                .setStartDelay(1300)
                .start();

        // Remove divider animation since we're removing Google button
        // Remove google button animation
    }

    private void setupFocusListeners() {
        emailInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                emailIcon.setColorFilter(Color.parseColor("#1E3A8A"));
                emailInput.setBackgroundResource(R.drawable.edittext_focused);
            } else {
                emailIcon.setColorFilter(Color.parseColor("#64748b"));
                emailInput.setBackgroundResource(R.drawable.edittext_background);
            }
        });

        passwordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                passwordIcon.setColorFilter(Color.parseColor("#1E3A8A"));
                passwordInput.setBackgroundResource(R.drawable.edittext_focused);
            } else {
                passwordIcon.setColorFilter(Color.parseColor("#64748b"));
                passwordInput.setBackgroundResource(R.drawable.edittext_background);
            }
        });
    }

    private void setupBackPressedHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                loginCard.animate()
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
        togglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            if (isPasswordVisible) {
                passwordInput.setTransformationMethod(null);
                togglePassword.setImageResource(R.drawable.ic_eye_off);
                togglePassword.setColorFilter(Color.parseColor("#1E3A8A"));
            } else {
                passwordInput.setTransformationMethod(new PasswordTransformationMethod());
                togglePassword.setImageResource(R.drawable.ic_eye);
                togglePassword.setColorFilter(Color.parseColor("#64748b"));
            }
            passwordInput.setSelection(passwordInput.getText().length());

            // Scale animation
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

        // Login button click
        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();

            if (!validateLoginForm(email, password)) {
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

            performLogin(email, password);
        });

        // Forgot password click
        forgotPassword.setOnClickListener(v -> {
            v.animate()
                    .scaleX(1.02f)
                    .scaleY(1.02f)
                    .setDuration(100)
                    .withEndAction(() -> v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start())
                    .start();

            showForgotPasswordDialog();
        });

        // Sign up link click
        signUpLink.setOnClickListener(v -> {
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

            // Navigate to SignUpActivity
            Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
            startActivity(intent);
        });
    }

    private boolean validateLoginForm(String email, String password) {
        if (TextUtils.isEmpty(email)) {
            emailInput.setError("Email is required");
            emailInput.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Please enter a valid email");
            emailInput.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(password)) {
            passwordInput.setError("Password is required");
            passwordInput.requestFocus();
            return false;
        }

        if (password.length() < 6) {
            passwordInput.setError("Password must be at least 6 characters");
            passwordInput.requestFocus();
            return false;
        }

        return true;
    }

    private void performLogin(String email, String password) {
        loginButton.setText("Logging in...");
        loginButton.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {
                            user.reload().addOnCompleteListener(reloadTask -> {
                                FirebaseUser refreshedUser = mAuth.getCurrentUser();

                                if (refreshedUser != null && refreshedUser.isEmailVerified()) {
                                    // Save login AND onboarding state
                                    SharedPreferences prefs = getSharedPreferences("saferoute_prefs", MODE_PRIVATE);
                                    SharedPreferences.Editor editor = prefs.edit();
                                    editor.putBoolean("is_logged_in", true);
                                    editor.putBoolean("onboarding_completed", true);
                                    editor.putString("login_method", "email");
                                    editor.apply();

                                    Toast.makeText(LoginActivity.this, "✅ Login successful!", Toast.LENGTH_SHORT).show();

                                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    Toast.makeText(LoginActivity.this,
                                            "❌ Email not verified!\n\n1. Check your inbox\n2. Click verification link\n3. Return here & login again",
                                            Toast.LENGTH_LONG).show();

                                    mAuth.signOut();

                                    loginButton.setText("LOG IN");
                                    loginButton.setEnabled(true);
                                }
                            });
                        }
                    } else {
                        String errorMessage = "Login failed. Check email/password.";
                        if (task.getException() != null) {
                            errorMessage = task.getException().getMessage();
                        }
                        Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                        loginButton.setText("LOG IN");
                        loginButton.setEnabled(true);
                    }
                });
    }

    private void showForgotPasswordDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Reset Password");

        final EditText input = new EditText(this);
        input.setHint("Enter your email");
        input.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        builder.setView(input);

        builder.setPositiveButton("Send", (dialog, which) -> {
            String email = input.getText().toString().trim();
            if (!TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                sendPasswordResetEmail(email);
            } else {
                Toast.makeText(LoginActivity.this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void sendPasswordResetEmail(String email) {
        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(LoginActivity.this,
                                "Password reset email sent to " + email,
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(LoginActivity.this,
                                "Failed to send reset email: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}