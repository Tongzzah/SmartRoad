package com.example.smartroad.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.smartroad.BuildConfig;
import com.example.smartroad.R;
import com.example.smartroad.model.Hazard;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private FloatingActionButton fabFilter;
    private FloatingActionButton fabRefresh;
    private TextView txtFilterBadge;

    private String selectedType = null;
    private String selectedStatus = null;
    private final List<Marker> currentMarkers = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fabFilter = view.findViewById(R.id.fab_filter);
        fabRefresh = view.findViewById(R.id.fab_refresh);
        txtFilterBadge = view.findViewById(R.id.txt_filter_badge);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        fabFilter.setOnClickListener(v -> showFilterDialog());
        fabRefresh.setOnClickListener(v -> fetchHazards());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        int topPadding = (int) (64 * getResources().getDisplayMetrics().density);
        googleMap.setPadding(0, topPadding, 0, 0);

        googleMap.setOnMarkerClickListener(marker -> {
            Hazard hazard = (Hazard) marker.getTag();
            if (hazard != null) {
                showHazardDetail(hazard);
                googleMap.animateCamera(CameraUpdateFactory.newLatLng(marker.getPosition()));
            }
            return true;
        });

        // Zoom to user location initially
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
            fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
                if (location != null) {
                    LatLng userLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 12f));
                }
            });
        }

        fetchHazards();
    }

    private void fetchHazards() {
        ApiClient.getApiService(requireContext()).getHazards(selectedType, selectedStatus)
                .enqueue(new Callback<ApiResponse<List<Hazard>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<Hazard>>> call, @NonNull Response<ApiResponse<List<Hazard>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            List<Hazard> hazards = response.body().getData();
                            plotHazards(hazards);
                        } else {
                            Toast.makeText(requireContext(), "Failed to load hazards", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<Hazard>>> call, @NonNull Throwable t) {
                        Toast.makeText(requireContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void plotHazards(List<Hazard> hazards) {
        if (googleMap == null) return;

        // Clear existing markers
        for (Marker marker : currentMarkers) {
            marker.remove();
        }
        currentMarkers.clear();

        if (hazards == null || hazards.isEmpty()) {
            Toast.makeText(requireContext(), "No hazards reported yet.", Toast.LENGTH_SHORT).show();
            return;
        }

        for (Hazard hazard : hazards) {
            LatLng latLng = new LatLng(hazard.getLatitude(), hazard.getLongitude());
            BitmapDescriptor icon = getMarkerIcon(hazard.getHazardType(), hazard.getStatus());

            MarkerOptions markerOptions = new MarkerOptions()
                    .position(latLng)
                    .title(formatName(hazard.getHazardType()))
                    .icon(icon);

            Marker marker = googleMap.addMarker(markerOptions);
            if (marker != null) {
                marker.setTag(hazard);
                currentMarkers.add(marker);
            }
        }
    }

    private BitmapDescriptor getMarkerIcon(String type, String status) {
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (42 * density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Status color
        int statusColor = Color.RED;
        if ("new".equalsIgnoreCase(status)) {
            statusColor = Color.parseColor("#EF4444"); // Red
        } else if ("investigating".equalsIgnoreCase(status)) {
            statusColor = Color.parseColor("#F59E0B"); // Orange
        } else if ("resolved".equalsIgnoreCase(status)) {
            statusColor = Color.parseColor("#10B981"); // Green
        }

        // Outer white border circle
        paint.setColor(Color.WHITE);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);

        // Inner status colored circle
        paint.setColor(statusColor);
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - (3 * density), paint);

        // Vector icon in center
        int drawableId = R.drawable.ic_hazard_pothole;
        if ("pothole".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_pothole;
        } else if ("flood".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_flood;
        } else if ("accident".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_accident;
        } else if ("fallen_tree".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_tree;
        } else if ("road_sign".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_sign;
        } else if ("traffic_light".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_light;
        } else if ("roadblock".equalsIgnoreCase(type)) {
            drawableId = R.drawable.ic_hazard_roadblock;
        }

        Drawable drawable = ContextCompat.getDrawable(requireContext(), drawableId);
        if (drawable != null) {
            int iconSize = (int) (22 * density);
            int margin = (size - iconSize) / 2;
            drawable.setBounds(margin, margin, margin + iconSize, margin + iconSize);
            drawable.draw(canvas);
        }

        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private void showHazardDetail(Hazard hazard) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_hazard_detail, null);

        ImageView imgPhoto = view.findViewById(R.id.img_hazard_photo);
        TextView txtNoPhoto = view.findViewById(R.id.txt_no_photo);
        TextView txtType = view.findViewById(R.id.txt_hazard_type);
        TextView txtStatus = view.findViewById(R.id.txt_hazard_status);
        TextView txtDesc = view.findViewById(R.id.txt_hazard_description);
        TextView txtDate = view.findViewById(R.id.txt_hazard_date);
        com.google.android.material.card.MaterialCardView cardStatus = view.findViewById(R.id.card_status_pill);

        // Populate fields
        txtType.setText(formatName(hazard.getHazardType()));
        txtStatus.setText(hazard.getStatus().toUpperCase());
        txtDesc.setText(hazard.getDescription());
        
        // Format creation date: extract YYYY-MM-DD HH:MM
        String rawDate = hazard.getCreatedAt();
        if (rawDate != null && rawDate.length() >= 16) {
            txtDate.setText("Reported on: " + rawDate.substring(0, 10) + " " + rawDate.substring(11, 16));
        } else {
            txtDate.setText("Reported on: " + rawDate);
        }

        // Set status color
        int statusColor = Color.RED;
        if ("new".equalsIgnoreCase(hazard.getStatus())) {
            statusColor = Color.parseColor("#EF4444");
        } else if ("investigating".equalsIgnoreCase(hazard.getStatus())) {
            statusColor = Color.parseColor("#F59E0B");
        } else if ("resolved".equalsIgnoreCase(hazard.getStatus())) {
            statusColor = Color.parseColor("#10B981");
        }
        cardStatus.setCardBackgroundColor(statusColor);

        // Image Loading
        String photoUrl = hazard.getPhotoUrl();
        if (photoUrl != null && !photoUrl.isEmpty()) {
            if (!photoUrl.startsWith("http://") && !photoUrl.startsWith("https://")) {
                String baseUrl = BuildConfig.API_BASE_URL;
                String baseHost = baseUrl;
                if (baseUrl.contains("/api")) {
                    baseHost = baseUrl.substring(0, baseUrl.indexOf("/api"));
                }
                if (photoUrl.startsWith("/")) {
                    photoUrl = baseHost + photoUrl;
                } else {
                    photoUrl = baseHost + "/" + photoUrl;
                }
            }
            imgPhoto.setVisibility(View.VISIBLE);
            txtNoPhoto.setVisibility(View.GONE);
            Glide.with(requireContext()).load(photoUrl).placeholder(R.color.bottom_nav_color).into(imgPhoto);
        } else {
            imgPhoto.setVisibility(View.GONE);
            txtNoPhoto.setVisibility(View.VISIBLE);
        }

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }

    private void showFilterDialog() {
        BottomSheetDialog filterDialog = new BottomSheetDialog(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_filter, null);

        ChipGroup chipGroupType = view.findViewById(R.id.chip_group_type);
        ChipGroup chipGroupStatus = view.findViewById(R.id.chip_group_status);

        // Restore selection
        if (selectedType != null) {
            for (int i = 0; i < chipGroupType.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupType.getChildAt(i);
                if (selectedType.equalsIgnoreCase((String) chip.getTag())) {
                    chip.setChecked(true);
                    break;
                }
            }
        }

        if (selectedStatus != null) {
            for (int i = 0; i < chipGroupStatus.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupStatus.getChildAt(i);
                if (selectedStatus.equalsIgnoreCase((String) chip.getTag())) {
                    chip.setChecked(true);
                    break;
                }
            }
        }

        view.findViewById(R.id.btn_apply).setOnClickListener(v -> {
            int checkedTypeId = chipGroupType.getCheckedChipId();
            if (checkedTypeId != View.NO_ID) {
                Chip chip = view.findViewById(checkedTypeId);
                selectedType = (String) chip.getTag();
            } else {
                selectedType = null;
            }

            int checkedStatusId = chipGroupStatus.getCheckedChipId();
            if (checkedStatusId != View.NO_ID) {
                Chip chip = view.findViewById(checkedStatusId);
                selectedStatus = (String) chip.getTag();
            } else {
                selectedStatus = null;
            }

            updateFilterBadge();
            fetchHazards();
            filterDialog.dismiss();
        });

        view.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            selectedType = null;
            selectedStatus = null;
            updateFilterBadge();
            fetchHazards();
            filterDialog.dismiss();
        });

        filterDialog.setContentView(view);
        filterDialog.show();
    }

    private void updateFilterBadge() {
        int count = 0;
        if (selectedType != null) count++;
        if (selectedStatus != null) count++;

        if (count > 0) {
            txtFilterBadge.setText(String.valueOf(count));
            txtFilterBadge.setVisibility(View.VISIBLE);
        } else {
            txtFilterBadge.setVisibility(View.GONE);
        }
    }

    private String formatName(String name) {
        if (name == null || name.isEmpty()) return "";
        String clean = name.replace("_", " ");
        return clean.substring(0, 1).toUpperCase() + clean.substring(1);
    }
}
