package com.example.smartroad.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.smartroad.R;
import com.example.smartroad.model.Hazard;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReportFragment extends Fragment {

    private AutoCompleteTextView spinnerHazardType;
    private TextInputEditText inputDescription;
    private TextView txtGpsStatus;
    private ProgressBar progressGps;
    private MaterialCardView cardPhotoContainer;
    private ImageView imgPreview;
    private View layoutAddPhoto;
    private MaterialButton btnClearPhoto;
    private MaterialButton btnSubmit;
    private ProgressBar progressSubmit;

    private FusedLocationProviderClient fusedLocationClient;
    private Location capturedLocation = null;
    private Uri selectedImageUri = null;
    private Uri cameraImageUri = null;

    private final Map<String, String> typeMap = new HashMap<>();

    // Location Permission Request
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if ((fineGranted != null && fineGranted) || (coarseGranted != null && coarseGranted)) {
                    fetchLocation();
                } else {
                    txtGpsStatus.setText("Permission denied. Enable location to report.");
                    progressGps.setVisibility(View.GONE);
                }
            });

    // Gallery Picker Launcher
    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    setPhotoUri(uri);
                }
            });

    // Camera Photo Launcher
    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    setPhotoUri(cameraImageUri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_report, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        spinnerHazardType = view.findViewById(R.id.spinner_hazard_type);
        inputDescription = view.findViewById(R.id.input_description);
        txtGpsStatus = view.findViewById(R.id.txt_gps_status);
        progressGps = view.findViewById(R.id.progress_gps);
        cardPhotoContainer = view.findViewById(R.id.card_photo_container);
        imgPreview = view.findViewById(R.id.img_preview);
        layoutAddPhoto = view.findViewById(R.id.layout_add_photo);
        btnClearPhoto = view.findViewById(R.id.btn_clear_photo);
        btnSubmit = view.findViewById(R.id.btn_submit);
        progressSubmit = view.findViewById(R.id.progress_submit);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        setupDropdown();
        checkLocationPermissions();

        cardPhotoContainer.setOnClickListener(v -> showPhotoSelectionDialog());
        btnClearPhoto.setOnClickListener(v -> clearPhotoSelection());
        btnSubmit.setOnClickListener(v -> submitReport());
    }

    private void setupDropdown() {
        String[] displayTypes = new String[]{"Pothole", "Flood", "Accident", "Fallen Tree", "Road Sign", "Traffic Light", "Roadblock"};
        typeMap.put("Pothole", "pothole");
        typeMap.put("Flood", "flood");
        typeMap.put("Accident", "accident");
        typeMap.put("Fallen Tree", "fallen_tree");
        typeMap.put("Road Sign", "road_sign");
        typeMap.put("Traffic Light", "traffic_light");
        typeMap.put("Roadblock", "roadblock");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, displayTypes);
        spinnerHazardType.setAdapter(adapter);
    }

    private void checkLocationPermissions() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchLocation() {
        txtGpsStatus.setText("Auto-capturing location...");
        progressGps.setVisibility(View.VISIBLE);

        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                    .addOnSuccessListener(requireActivity(), location -> {
                        progressGps.setVisibility(View.GONE);
                        if (location != null) {
                            capturedLocation = location;
                            txtGpsStatus.setText("Lat: " + String.format("%.4f", location.getLatitude()) + 
                                    ", Lng: " + String.format("%.4f", location.getLongitude()));
                        } else {
                            txtGpsStatus.setText("Could not capture GPS. Tap submit to try again.");
                        }
                    })
                    .addOnFailureListener(e -> {
                        progressGps.setVisibility(View.GONE);
                        txtGpsStatus.setText("GPS capture failed.");
                    });
        }
    }

    private void showPhotoSelectionDialog() {
        String[] options = {"Take Photo (Camera)", "Select Photo (Gallery)"};
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Attach Photo");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                launchCamera();
            } else {
                launchGallery();
            }
        });
        builder.show();
    }

    private void launchGallery() {
        galleryLauncher.launch("image/*");
    }

    private void launchCamera() {
        try {
            cameraImageUri = getTmpFileUri();
            cameraLauncher.launch(cameraImageUri);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "Failed to open camera: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private Uri getTmpFileUri() {
        File tmpFile = new File(requireContext().getCacheDir(), "shared_images");
        if (!tmpFile.exists()) {
            tmpFile.mkdirs();
        }
        File image = new File(tmpFile, "temp_camera_photo.jpg");
        try {
            if (image.exists()) {
                image.delete();
            }
            image.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".fileprovider", image);
    }

    private void setPhotoUri(Uri uri) {
        selectedImageUri = uri;
        imgPreview.setImageURI(uri);
        imgPreview.setVisibility(View.VISIBLE);
        layoutAddPhoto.setVisibility(View.GONE);
        btnClearPhoto.setVisibility(View.VISIBLE);
    }

    private void clearPhotoSelection() {
        selectedImageUri = null;
        imgPreview.setVisibility(View.GONE);
        layoutAddPhoto.setVisibility(View.VISIBLE);
        btnClearPhoto.setVisibility(View.GONE);
    }

    private void submitReport() {
        String displayType = spinnerHazardType.getText().toString();
        String dbType = typeMap.get(displayType);
        String description = inputDescription.getText().toString().trim();

        if (dbType == null) {
            Toast.makeText(requireContext(), "Please select a Hazard Type", Toast.LENGTH_SHORT).show();
            return;
        }

        if (capturedLocation == null) {
            Toast.makeText(requireContext(), "Still fetching GPS location. Please wait...", Toast.LENGTH_SHORT).show();
            // Retry fetching location
            fetchLocation();
            return;
        }

        setLoading(true);

        // Prepare request parts
        RequestBody typeBody = RequestBody.create(MediaType.parse("text/plain"), dbType);
        RequestBody descBody = RequestBody.create(MediaType.parse("text/plain"), description);
        RequestBody latBody = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(capturedLocation.getLatitude()));
        RequestBody lngBody = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(capturedLocation.getLongitude()));

        MultipartBody.Part photoPart = null;
        if (selectedImageUri != null) {
            File photoFile = getFileFromUri(selectedImageUri);
            if (photoFile != null) {
                String mimeType = requireContext().getContentResolver().getType(selectedImageUri);
                if (mimeType == null || mimeType.equals("image/*") || mimeType.isEmpty()) {
                    String fileName = photoFile.getName().toLowerCase();
                    if (fileName.endsWith(".png")) {
                        mimeType = "image/png";
                    } else {
                        mimeType = "image/jpeg";
                    }
                }
                RequestBody photoFileBody = RequestBody.create(MediaType.parse(mimeType), photoFile);
                photoPart = MultipartBody.Part.createFormData("photo", photoFile.getName(), photoFileBody);
            }
        }

        // Custom User Agent Header (Backend logs this)
        String userAgentString = "Android " + Build.VERSION.RELEASE + " (Device: " + Build.MODEL + ")";

        // Retrofit call
        ApiClient.getApiService(requireContext()).createHazard(typeBody, descBody, latBody, lngBody, photoPart)
                .enqueue(new Callback<ApiResponse<Hazard>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<Hazard>> call, @NonNull Response<ApiResponse<Hazard>> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<Hazard> apiResponse = response.body();
                            if (apiResponse.isSuccess()) {
                                Toast.makeText(requireContext(), "Hazard reported successfully!", Toast.LENGTH_SHORT).show();
                                resetForm();
                                // Navigate to Map tab
                                if (requireActivity() instanceof MainActivity) {
                                    ((MainActivity) requireActivity()).selectTab(R.id.nav_map);
                                }
                            } else {
                                String errMsg = apiResponse.getError() != null ? apiResponse.getError() : "Failed to submit report";
                                Toast.makeText(requireContext(), errMsg, Toast.LENGTH_LONG).show();
                            }
                        } else {
                            String errorMsg = "Server error. Please try again.";
                            if (response.errorBody() != null) {
                                try {
                                    String errJson = response.errorBody().string();
                                    org.json.JSONObject obj = new org.json.JSONObject(errJson);
                                    if (obj.has("error")) {
                                        errorMsg = obj.getString("error");
                                    }
                                } catch (Exception e) {
                                    // ignore
                                }
                            }
                            Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<Hazard>> call, @NonNull Throwable t) {
                        setLoading(false);
                        Toast.makeText(requireContext(), "Connection failed: " + t.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private File getFileFromUri(Uri uri) {
        try {
            File tempFile = new File(requireContext().getCacheDir(), "temp_upload_image.jpg");
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) return null;
            OutputStream outputStream = new FileOutputStream(tempFile);
            byte[] buffer = new byte[1024];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, read);
            }
            outputStream.flush();
            outputStream.close();
            inputStream.close();
            return tempFile;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressSubmit.setVisibility(View.VISIBLE);
            btnSubmit.setEnabled(false);
        } else {
            progressSubmit.setVisibility(View.GONE);
            btnSubmit.setEnabled(true);
        }
    }

    private void resetForm() {
        spinnerHazardType.setText("", false);
        inputDescription.setText("");
        clearPhotoSelection();
        capturedLocation = null;
        fetchLocation();
    }
}
