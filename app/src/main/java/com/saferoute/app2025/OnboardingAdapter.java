package com.saferoute.app2025;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.airbnb.lottie.LottieAnimationView;

import java.util.List;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.ViewHolder> {

    private final List<OnboardingItem> items;

    public OnboardingAdapter(List<OnboardingItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_onboarding, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OnboardingItem item = items.get(position);

        // Set Lottie animation dynamically
        holder.lottieAnimation.setAnimation(item.animationRes);
        holder.lottieAnimation.playAnimation();
        holder.lottieAnimation.loop(true);

        // Set title and description
        holder.tvTitle.setText(item.title);
        holder.tvDescription.setText(item.description);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDescription;
        LottieAnimationView lottieAnimation;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            lottieAnimation = itemView.findViewById(R.id.lottieAnimation);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
        }
    }

    // Updated OnboardingItem class to use Lottie animation
    public static class OnboardingItem {
        String title;
        String description;
        int animationRes; // raw JSON

        public OnboardingItem(String title, String description, int animationRes) {
            this.title = title;
            this.description = description;
            this.animationRes = animationRes;
        }
    }
}
