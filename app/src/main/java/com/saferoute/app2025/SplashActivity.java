package com.saferoute.app2025;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash); // Create a simple splash layout

        new Handler().postDelayed(() -> {
            checkUserState();
        }, 1000); // 1 second delay
    }

    private void checkUserState() {
        SharedPreferences prefs = getSharedPreferences("saferoute_prefs", MODE_PRIVATE);
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);
        boolean onboardingCompleted = prefs.getBoolean("onboarding_completed", false);

        Intent intent;

        if (!onboardingCompleted) {
            // Show onboarding first
            intent = new Intent(this, OnboardingActivity.class);
        } else if (currentUser == null || !isLoggedIn) {
            // User needs to login
            intent = new Intent(this, LoginActivity.class);
        } else {
            // User is already logged in, go to main
            intent = new Intent(this, MainActivity.class);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}