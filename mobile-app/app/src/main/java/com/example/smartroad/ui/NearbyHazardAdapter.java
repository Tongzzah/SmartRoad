package com.example.smartroad.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.smartroad.BuildConfig;
import com.example.smartroad.R;
import com.example.smartroad.model.Hazard;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NearbyHazardAdapter extends RecyclerView.Adapter<NearbyHazardAdapter.ViewHolder> {

    public static class HazardItem {
        public final Hazard hazard;
        public final float distanceMeters;

        public HazardItem(Hazard hazard, float distanceMeters) {
            this.hazard = hazard;
            this.distanceMeters = distanceMeters;
        }
    }

    public interface OnHazardClickListener {
        void onHazardClick(Hazard hazard);
    }

    private final List<HazardItem> items = new ArrayList<>();
    private final OnHazardClickListener listener;
    private static final ExecutorService executor = Executors.newFixedThreadPool(4);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final Map<String, String> addressCache = new ConcurrentHashMap<>();

    public NearbyHazardAdapter(OnHazardClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<HazardItem> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hazard_nearby, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HazardItem item = items.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imgHazardIcon;
        private final TextView txtHazardTitle;
        private final TextView txtDistance;
        private final TextView txtRoadName;
        private final TextView txtHazardDesc;
        private final TextView txtStatusBadge;
        private final TextView txtCreatedAt;
        private final MaterialCardView cardThumbnail;
        private final ImageView imgThumbnail;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgHazardIcon = itemView.findViewById(R.id.img_hazard_icon);
            txtHazardTitle = itemView.findViewById(R.id.txt_hazard_title);
            txtDistance = itemView.findViewById(R.id.txt_distance);
            txtRoadName = itemView.findViewById(R.id.txt_road_name);
            txtHazardDesc = itemView.findViewById(R.id.txt_hazard_desc);
            txtStatusBadge = itemView.findViewById(R.id.txt_status_badge);
            txtCreatedAt = itemView.findViewById(R.id.txt_created_at);
            cardThumbnail = itemView.findViewById(R.id.card_thumbnail);
            imgThumbnail = itemView.findViewById(R.id.img_thumbnail);
        }

        public void bind(HazardItem item, OnHazardClickListener listener) {
            Context context = itemView.getContext();
            Hazard hazard = item.hazard;

            // Format Hazard Title & Icon
            String rawType = hazard.getHazardType() != null ? hazard.getHazardType() : "";
            txtHazardTitle.setText(formatHazardType(rawType));
            imgHazardIcon.setImageResource(getHazardIconRes(rawType));

            // Format Distance
            if (item.distanceMeters < 1000) {
                txtDistance.setText(String.format("%.0f m away", item.distanceMeters));
            } else {
                txtDistance.setText(String.format("%.1f km away", item.distanceMeters / 1000f));
            }

            // Road / Location Name via Reverse Geocoding
            fetchRoadName(context, hazard.getLatitude(), hazard.getLongitude());

            // Description
            if (hazard.getDescription() != null && !hazard.getDescription().trim().isEmpty()) {
                txtHazardDesc.setText(hazard.getDescription().trim());
                txtHazardDesc.setVisibility(View.VISIBLE);
            } else {
                txtHazardDesc.setText("No description provided.");
                txtHazardDesc.setVisibility(View.VISIBLE);
            }

            // Status Badge
            String status = hazard.getStatus() != null ? hazard.getStatus().toLowerCase() : "new";
            if (status.equals("resolved")) {
                txtStatusBadge.setText("RESOLVED");
                txtStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#10B981")));
            } else if (status.equals("investigating") || status.equals("in_progress") || status.equals("in progress")) {
                txtStatusBadge.setText("INVESTIGATING");
                txtStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F59E0B")));
            } else {
                txtStatusBadge.setText("NEW");
                txtStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#3B82F6")));
            }

            // Created At Date
            if (hazard.getCreatedAt() != null && hazard.getCreatedAt().length() >= 10) {
                txtCreatedAt.setText(hazard.getCreatedAt().substring(0, 10));
            } else {
                txtCreatedAt.setText("Recently");
            }

            // Photo Thumbnail
            if (hazard.getPhotoUrl() != null && !hazard.getPhotoUrl().isEmpty()) {
                cardThumbnail.setVisibility(View.VISIBLE);
                String fullUrl = hazard.getPhotoUrl().startsWith("http")
                        ? hazard.getPhotoUrl()
                        : BuildConfig.API_BASE_URL + hazard.getPhotoUrl();
                Glide.with(context)
                        .load(fullUrl)
                        .centerCrop()
                        .placeholder(R.drawable.ic_app_logo)
                        .into(imgThumbnail);
            } else {
                cardThumbnail.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onHazardClick(hazard);
                }
            });
        }

        private void fetchRoadName(Context context, double lat, double lng) {
            String cacheKey = String.format(Locale.US, "%.5f,%.5f", lat, lng);
            if (addressCache.containsKey(cacheKey)) {
                txtRoadName.setText("📍 " + addressCache.get(cacheKey));
                return;
            }

            txtRoadName.setText("📍 Resolving road...");

            executor.execute(() -> {
                String resolvedName = null;
                try {
                    Geocoder geocoder = new Geocoder(context, Locale.getDefault());
                    List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address addr = addresses.get(0);
                        StringBuilder sb = new StringBuilder();

                        String road = addr.getThoroughfare();
                        if (road == null || road.isEmpty()) {
                            road = addr.getFeatureName();
                        }

                        String district = addr.getSubAdminArea();
                        if (district == null || district.isEmpty()) {
                            district = addr.getLocality();
                        }

                        String state = addr.getAdminArea();

                        if (road != null && !road.isEmpty()) {
                            sb.append(road);
                        }
                        if (district != null && !district.isEmpty()) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(district);
                        }
                        if (state != null && !state.isEmpty()) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(state);
                        }

                        if (sb.length() > 0) {
                            resolvedName = sb.toString();
                        }
                    }
                } catch (Exception e) {
                    // ignore error
                }

                if (resolvedName == null || resolvedName.isEmpty()) {
                    resolvedName = String.format(Locale.US, "%.4f, %.4f", lat, lng);
                }

                String finalName = resolvedName;
                addressCache.put(cacheKey, finalName);

                mainHandler.post(() -> txtRoadName.setText("📍 " + finalName));
            });
        }

        private String formatHazardType(String type) {
            if (type == null) return "Hazard";
            switch (type.toLowerCase()) {
                case "pothole": return "Pothole";
                case "flood": return "Flood";
                case "accident": return "Accident";
                case "fallen_tree":
                case "fallen tree": return "Fallen Tree";
                case "road_sign":
                case "road sign": return "Road Sign";
                case "traffic_light":
                case "traffic light": return "Traffic Light";
                case "roadblock": return "Roadblock";
                default: return type.substring(0, 1).toUpperCase() + type.substring(1);
            }
        }

        private int getHazardIconRes(String type) {
            if (type == null) return R.drawable.ic_hazard_pothole;
            switch (type.toLowerCase()) {
                case "pothole": return R.drawable.ic_hazard_pothole;
                case "flood": return R.drawable.ic_hazard_flood;
                case "accident": return R.drawable.ic_hazard_accident;
                case "fallen_tree":
                case "fallen tree": return R.drawable.ic_hazard_tree;
                case "road_sign":
                case "road sign": return R.drawable.ic_hazard_sign;
                case "traffic_light":
                case "traffic light": return R.drawable.ic_hazard_light;
                case "roadblock": return R.drawable.ic_hazard_roadblock;
                default: return R.drawable.ic_hazard_pothole;
            }
        }
    }
}
