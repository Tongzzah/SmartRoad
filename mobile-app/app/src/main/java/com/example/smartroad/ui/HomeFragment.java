package com.example.smartroad.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartroad.R;
import com.example.smartroad.data.SessionManager;
import com.example.smartroad.model.Hazard;
import com.example.smartroad.model.User;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment implements OnMapReadyCallback {

    private static final float FIFTEEN_KM_METERS = 15000f;

    private TextView textGreeting;
    private TextView textLocationStatus;
    private TextView txtNearbySubtitle;
    private ImageView btnRefreshNearby;
    private ProgressBar progressNearby;
    private MaterialCardView cardEmptyNearby;
    private RecyclerView recyclerNearbyHazards;

    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation = null;
    private NearbyHazardAdapter adapter;

    private final ActivityResultLauncher<String[]> locationPermissionRequest =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if ((fineLocationGranted != null && fineLocationGranted) || (coarseLocationGranted != null && coarseLocationGranted)) {
                    fetchLocation();
                } else {
                    textLocationStatus.setText("Location permission denied.");
                    Toast.makeText(requireContext(), "Location permission is required to show current location & nearby hazards", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        textGreeting = view.findViewById(R.id.text_greeting);
        textLocationStatus = view.findViewById(R.id.text_location_status);
        txtNearbySubtitle = view.findViewById(R.id.txt_nearby_subtitle);
        btnRefreshNearby = view.findViewById(R.id.btn_refresh_nearby);
        progressNearby = view.findViewById(R.id.progress_nearby);
        cardEmptyNearby = view.findViewById(R.id.card_empty_nearby);
        recyclerNearbyHazards = view.findViewById(R.id.recycler_nearby_hazards);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        User user = SessionManager.getInstance(requireContext()).getUserDetails();
        if (user != null && user.getFullName() != null && !user.getFullName().isEmpty()) {
            textGreeting.setText("Welcome, " + user.getFullName() + "!");
        } else if (user != null && user.getUsername() != null) {
            textGreeting.setText("Welcome, " + user.getUsername() + "!");
        }

        // Setup RecyclerView
        adapter = new NearbyHazardAdapter(hazard -> {
            // Clicking a hazard navigates to Map tab
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectTab(R.id.nav_map);
            }
        });
        recyclerNearbyHazards.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerNearbyHazards.setAdapter(adapter);

        btnRefreshNearby.setOnClickListener(v -> {
            if (currentLocation != null) {
                fetchNearbyHazards(currentLocation);
            } else {
                fetchLocation();
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map_preview);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        checkLocationPermissions();
    }

    private void checkLocationPermissions() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchLocation();
        } else {
            locationPermissionRequest.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        textLocationStatus.setText("Fetching location...");
        
        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(requireActivity(), location -> {
                    if (location != null) {
                        currentLocation = location;
                        updateMapLocation(location);
                        fetchNearbyHazards(location);
                    } else {
                        fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), lastLoc -> {
                            if (lastLoc != null) {
                                currentLocation = lastLoc;
                                updateMapLocation(lastLoc);
                                fetchNearbyHazards(lastLoc);
                            } else {
                                textLocationStatus.setText("Unable to fetch location.");
                            }
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), lastLoc -> {
                        if (lastLoc != null) {
                            currentLocation = lastLoc;
                            updateMapLocation(lastLoc);
                            fetchNearbyHazards(lastLoc);
                        } else {
                            textLocationStatus.setText("Failed to get location.");
                        }
                    });
                });
    }

    private void updateMapLocation(Location location) {
        textLocationStatus.setText("Lat: " + String.format("%.4f", location.getLatitude()) + 
                ", Lng: " + String.format("%.4f", location.getLongitude()));
                
        if (googleMap != null) {
            LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
            googleMap.addMarker(new MarkerOptions().position(currentLatLng).title("You are here"));
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
        }
    }

    private void fetchNearbyHazards(Location userLocation) {
        if (!isAdded()) return;

        progressNearby.setVisibility(View.VISIBLE);
        cardEmptyNearby.setVisibility(View.GONE);

        ApiClient.getApiService(requireContext()).getHazards(null, null)
                .enqueue(new Callback<ApiResponse<List<Hazard>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<Hazard>>> call, @NonNull Response<ApiResponse<List<Hazard>>> response) {
                        if (!isAdded()) return;
                        progressNearby.setVisibility(View.GONE);

                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            List<Hazard> allHazards = response.body().getData();
                            filterAndDisplayNearby(allHazards, userLocation);
                        } else {
                            txtNearbySubtitle.setText("Failed to load nearby hazards");
                            cardEmptyNearby.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<Hazard>>> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        progressNearby.setVisibility(View.GONE);
                        txtNearbySubtitle.setText("Network error fetching hazards");
                        cardEmptyNearby.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void filterAndDisplayNearby(List<Hazard> hazards, Location userLocation) {
        if (hazards == null || hazards.isEmpty()) {
            txtNearbySubtitle.setText("No hazards reported within 15 km");
            adapter.setItems(new ArrayList<>());
            cardEmptyNearby.setVisibility(View.VISIBLE);
            return;
        }

        List<NearbyHazardAdapter.HazardItem> nearbyList = new ArrayList<>();
        float[] distResults = new float[1];

        for (Hazard h : hazards) {
            Location.distanceBetween(
                    userLocation.getLatitude(), userLocation.getLongitude(),
                    h.getLatitude(), h.getLongitude(),
                    distResults
            );
            float distanceMeters = distResults[0];

            if (distanceMeters <= FIFTEEN_KM_METERS) {
                nearbyList.add(new NearbyHazardAdapter.HazardItem(h, distanceMeters));
            }
        }

        // Sort by distance (closest first)
        Collections.sort(nearbyList, Comparator.comparingDouble(a -> a.distanceMeters));

        if (nearbyList.isEmpty()) {
            txtNearbySubtitle.setText("No hazards reported within 15 km");
            adapter.setItems(new ArrayList<>());
            cardEmptyNearby.setVisibility(View.VISIBLE);
        } else {
            txtNearbySubtitle.setText(nearbyList.size() + " hazard" + (nearbyList.size() > 1 ? "s" : "") + " within 15 km");
            adapter.setItems(nearbyList);
            cardEmptyNearby.setVisibility(View.GONE);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        if (currentLocation != null) {
            updateMapLocation(currentLocation);
        }
    }
}
