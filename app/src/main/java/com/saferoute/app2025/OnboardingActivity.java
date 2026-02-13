package com.saferoute.app2025;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private Button btnNext;
    private TextView btnSkip;
    private LinearLayout dotsContainer;
    private OnboardingAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        viewPager = findViewById(R.id.viewPager);
        btnNext = findViewById(R.id.btnNext);
        btnSkip = findViewById(R.id.btnSkip);
        dotsContainer = findViewById(R.id.dotsContainer);

        setupOnboarding();
    }

    private void setupOnboarding() {
        // Create onboarding screens data with Lottie animations
        List<OnboardingAdapter.OnboardingItem> items = new ArrayList<>();
        items.add(new OnboardingAdapter.OnboardingItem(
                "Your Personal Safety Companion",
                "SafeRoute helps you navigate with confidence while you walk.",
                R.raw.personal_safty   // First animation
        ));
        items.add(new OnboardingAdapter.OnboardingItem(
                "Smart Route Planning",
                "Discover the safest routes to your destination with well-lit paths and high pedestrian traffic.",
                R.raw.navigation_route1 // Second animation
        ));
        items.add(new OnboardingAdapter.OnboardingItem(
                "Instant Emergency Alerts",
                "Quick access to emergency services and automatic notifications to your trusted contacts.",
                R.raw.emergency_alert1 // Third animation
        ));

        adapter = new OnboardingAdapter(items);
        viewPager.setAdapter(adapter);

        // Setup professional dots
        setupDots(adapter.getItemCount());

        // Next button click
        btnNext.setOnClickListener(v -> {
            if (viewPager.getCurrentItem() < adapter.getItemCount() - 1) {
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1);
            } else {
                completeOnboarding();
            }
        });

        // Skip button click
        btnSkip.setOnClickListener(v -> completeOnboarding());

        // Update UI on page change
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateUI(position);
                updateDots(position);
            }
        });

        updateUI(0);
        updateDots(0);
    }

    private void setupDots(int count) {
        dotsContainer.removeAllViews();

        for (int i = 0; i < count; i++) {
            View dot = new View(this);

            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.OVAL);
            drawable.setColor(ContextCompat.getColor(this, R.color.dot_inactive));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dpToPx(8),
                    dpToPx(8)
            );
            params.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            dot.setLayoutParams(params);
            dot.setBackground(drawable);

            dotsContainer.addView(dot);
        }
    }

    private void updateDots(int position) {
        for (int i = 0; i < dotsContainer.getChildCount(); i++) {
            View dot = dotsContainer.getChildAt(i);
            GradientDrawable drawable = (GradientDrawable) dot.getBackground();

            if (i == position) {
                drawable.setColor(ContextCompat.getColor(this, R.color.primary_blue));
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) dot.getLayoutParams();
                params.width = dpToPx(10);
                params.height = dpToPx(10);
                dot.setLayoutParams(params);
            } else {
                drawable.setColor(ContextCompat.getColor(this, R.color.dot_inactive));
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) dot.getLayoutParams();
                params.width = dpToPx(8);
                params.height = dpToPx(8);
                dot.setLayoutParams(params);
            }
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private void updateUI(int position) {
        if (position == adapter.getItemCount() - 1) {
            btnNext.setText("Get Started");
        } else {
            btnNext.setText("Next");
        }
    }

    private void completeOnboarding() {
        SharedPreferences prefs = getSharedPreferences("saferoute_prefs", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_completed", true).apply();

        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    public static boolean shouldShowOnboarding(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("saferoute_prefs", Context.MODE_PRIVATE);
        return !prefs.getBoolean("onboarding_completed", false);
    }
}
