package com.saferoute.app2025;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private RecyclerView notificationsRecyclerView;
    private NotificationAdapter adapter;
    private List<Notification> notificationList = new ArrayList<>();
    private LinearLayout summaryLayout;
    private TextView criticalCount, warningCount, totalCount, newCountBadge;
    private FrameLayout bellIconContainer;
    private String activeFilter = "all";

    // Filter buttons
    private MaterialButton btnAll, btnCritical, btnWarning, btnInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        setupViews();
        setupNotifications();
        updateSummary();
        setupFilterButtons();
    }

    private void setupViews() {
        // Header
        TextView appName = findViewById(R.id.tv_app_name);
        appName.setText("SafeRoute");
        TextView subtitle = findViewById(R.id.tv_subtitle);
        subtitle.setText("Alerts & Notifications");

        // Bell icon with badge
        bellIconContainer = findViewById(R.id.bell_icon_container);
        newCountBadge = findViewById(R.id.tv_new_count);

        // Summary stats cards
        CardView cardCritical = findViewById(R.id.card_critical);
        CardView cardWarning = findViewById(R.id.card_warning);
        CardView cardTotal = findViewById(R.id.card_total);

        criticalCount = findViewById(R.id.tv_critical_count);
        warningCount = findViewById(R.id.tv_warning_count);
        totalCount = findViewById(R.id.tv_total_count);

        // SOS Button
        Button sosButton = findViewById(R.id.btn_sos);
        sosButton.setOnClickListener(v -> activateSOS());

        // Setup RecyclerView
        notificationsRecyclerView = findViewById(R.id.notifications_recycler);
        notificationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(this, notificationList, this::dismissNotification);
        notificationsRecyclerView.setAdapter(adapter);

        // Filter buttons
        btnAll = findViewById(R.id.btn_filter_all);
        btnCritical = findViewById(R.id.btn_filter_critical);
        btnWarning = findViewById(R.id.btn_filter_warning);
        btnInfo = findViewById(R.id.btn_filter_info);
    }

    private void setupNotifications() {
        notificationList.clear();

        // Add notifications (same as your React data)
        notificationList.add(new Notification(
                "1",
                "High Crime Area Detected",
                "You're approaching an area with recent safety incidents. Consider using an alternative route.",
                "critical",
                "2 min ago",
                "Mission District",
                true
        ));

        notificationList.add(new Notification(
                "2",
                "Route Safety Alert",
                "Poor lighting reported on your current path. Alternative well-lit routes available.",
                "warning",
                "15 min ago",
                "Oak Street",
                false
        ));

        notificationList.add(new Notification(
                "3",
                "Safe Route Confirmed",
                "Your selected route is well-monitored with good lighting and high foot traffic.",
                "success",
                "1 hour ago",
                "Downtown",
                false
        ));

        notificationList.add(new Notification(
                "4",
                "Emergency Contact Updated",
                "Sarah Johnson has accepted your emergency contact invitation.",
                "info",
                "2 hours ago",
                null,
                false
        ));

        notificationList.add(new Notification(
                "5",
                "Suspicious Activity Reported",
                "Multiple users reported unusual activity near your frequent route. Stay alert.",
                "warning",
                "3 hours ago",
                "Park Avenue",
                false
        ));

        notificationList.add(new Notification(
                "6",
                "Late Night Travel Alert",
                "You're traveling late at night. Share your location with trusted contacts for added safety.",
                "warning",
                "5 hours ago",
                null,
                false
        ));

        notificationList.add(new Notification(
                "7",
                "Check-in Reminder",
                "Your scheduled safety check-in is due. Let your contacts know you're safe.",
                "info",
                "Yesterday",
                null,
                false
        ));

        notificationList.add(new Notification(
                "8",
                "Journey Completed Safely",
                "You've arrived at your destination. Your emergency contacts have been notified.",
                "success",
                "Yesterday",
                "Home",
                false
        ));

        adapter.notifyDataSetChanged();
    }

    private void updateSummary() {
        int critical = 0, warning = 0, total = 0, newCount = 0;

        for (Notification n : notificationList) {
            total++;
            if ("critical".equals(n.getSeverity())) critical++;
            if ("warning".equals(n.getSeverity())) warning++;
            if (n.isNew()) newCount++;
        }

        criticalCount.setText(String.valueOf(critical));
        warningCount.setText(String.valueOf(warning));
        totalCount.setText(String.valueOf(total));

        // Update badge
        if (newCount > 0) {
            newCountBadge.setVisibility(View.VISIBLE);
            newCountBadge.setText(String.valueOf(newCount));
        } else {
            newCountBadge.setVisibility(View.GONE);
        }
    }

    private void setupFilterButtons() {
        View.OnClickListener filterClickListener = v -> {
            // Reset all buttons
            btnAll.setBackgroundColor(ContextCompat.getColor(this, R.color.gray_light));
            btnCritical.setBackgroundColor(ContextCompat.getColor(this, R.color.gray_light));
            btnWarning.setBackgroundColor(ContextCompat.getColor(this, R.color.gray_light));
            btnInfo.setBackgroundColor(ContextCompat.getColor(this, R.color.gray_light));

            // Highlight active button
            MaterialButton clicked = (MaterialButton) v;
            clicked.setBackgroundColor(ContextCompat.getColor(this, R.color.safe_primary));

            // Set active filter
            String tag = (String) clicked.getTag();
            if (tag != null) {
                activeFilter = tag;
                filterNotifications();
            }
        };

        btnAll.setTag("all");
        btnCritical.setTag("critical");
        btnWarning.setTag("warning");
        btnInfo.setTag("info");

        btnAll.setOnClickListener(filterClickListener);
        btnCritical.setOnClickListener(filterClickListener);
        btnWarning.setOnClickListener(filterClickListener);
        btnInfo.setOnClickListener(filterClickListener);
    }

    private void filterNotifications() {
        List<Notification> filtered = new ArrayList<>();

        for (Notification n : notificationList) {
            if ("all".equals(activeFilter)) {
                filtered.add(n);
            } else if ("critical".equals(activeFilter) && "critical".equals(n.getSeverity())) {
                filtered.add(n);
            } else if ("warning".equals(activeFilter) && "warning".equals(n.getSeverity())) {
                filtered.add(n);
            } else if ("info".equals(activeFilter) &&
                    ("info".equals(n.getSeverity()) || "success".equals(n.getSeverity()))) {
                filtered.add(n);
            }
        }

        adapter.updateList(filtered);
    }

    private void dismissNotification(String id) {
        for (int i = 0; i < notificationList.size(); i++) {
            if (notificationList.get(i).getId().equals(id)) {
                notificationList.remove(i);
                break;
            }
        }

        filterNotifications();
        updateSummary();
    }

    private void activateSOS() {
        // Implement SOS functionality
        // Show dialog or start emergency service
    }
}