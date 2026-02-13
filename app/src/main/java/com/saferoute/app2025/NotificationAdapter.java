package com.saferoute.app2025;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private List<Notification> notifications;
    private OnDismissListener dismissListener;
    private Context context;

    public interface OnDismissListener {
        void onDismiss(String id);
    }

    public NotificationAdapter(Context context, List<Notification> notifications, OnDismissListener listener) {
        this.context = context;
        this.notifications = notifications;
        this.dismissListener = listener;
    }

    public void updateList(List<Notification> newList) {
        this.notifications = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Notification notification = notifications.get(position);

        holder.tvTitle.setText(notification.getTitle());
        holder.tvMessage.setText(notification.getMessage());
        holder.tvTime.setText(notification.getTimestamp());

        // Set severity text
        String severityText = notification.getSeverity().toUpperCase();
        holder.tvSeverity.setText(severityText);

        if (notification.getLocation() != null && !notification.getLocation().isEmpty()) {
            holder.tvLocation.setVisibility(View.VISIBLE);
            holder.tvLocation.setText(notification.getLocation());
        } else {
            holder.tvLocation.setVisibility(View.GONE);
            // Hide location icon too
            if (holder.tvLocation.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) holder.tvLocation.getParent();
                if (parent.getChildAt(0) instanceof ImageView) {
                    parent.setVisibility(View.GONE);
                }
            }
        }

        // Set severity color
        int bgColorResId;
        int textColorResId;

        switch (notification.getSeverity()) {
            case "critical":
                bgColorResId = R.color.safe_alert_light;
                textColorResId = R.color.safe_alert;
                break;
            case "warning":
                bgColorResId = R.color.safe_warning_light;
                textColorResId = R.color.safe_warning;
                break;
            case "success":
                bgColorResId = R.color.safe_success_light;
                textColorResId = R.color.safe_success;
                break;
            case "info":
            default:
                bgColorResId = R.color.gray_light;
                textColorResId = R.color.gray_dark;
                break;
        }

        holder.severityIndicator.setBackgroundColor(ContextCompat.getColor(context, bgColorResId));
        holder.tvSeverity.setTextColor(ContextCompat.getColor(context, textColorResId));

        // Show new badge
        if (notification.isNew()) {
            holder.newBadge.setVisibility(View.VISIBLE);
        } else {
            holder.newBadge.setVisibility(View.GONE);
        }

        // Dismiss button
        holder.btnDismiss.setOnClickListener(v -> {
            if (dismissListener != null) {
                dismissListener.onDismiss(notification.getId());
            }
        });
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        View severityIndicator;
        TextView tvTitle, tvMessage, tvTime, tvLocation, tvSeverity;
        ImageView btnDismiss;
        View newBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_notification);
            severityIndicator = itemView.findViewById(R.id.severity_indicator);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvMessage = itemView.findViewById(R.id.tv_message);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvLocation = itemView.findViewById(R.id.tv_location);
            tvSeverity = itemView.findViewById(R.id.tv_severity);
            btnDismiss = itemView.findViewById(R.id.btn_dismiss);
            newBadge = itemView.findViewById(R.id.new_badge);
        }
    }
}