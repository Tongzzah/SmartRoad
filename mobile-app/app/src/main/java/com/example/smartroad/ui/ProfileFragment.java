package com.example.smartroad.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smartroad.R;
import com.example.smartroad.data.SessionManager;
import com.example.smartroad.model.User;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.material.button.MaterialButton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private TextView txtAvatarInitials;
    private TextView txtFullName;
    private TextView txtUsername;
    private TextView txtEmail;
    private TextView txtTotalCount;
    private TextView txtResolvedCount;
    private MaterialButton btnLogout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        txtAvatarInitials = view.findViewById(R.id.txt_avatar_initials);
        txtFullName = view.findViewById(R.id.txt_full_name);
        txtUsername = view.findViewById(R.id.txt_username);
        txtEmail = view.findViewById(R.id.txt_email);
        txtTotalCount = view.findViewById(R.id.txt_total_count);
        txtResolvedCount = view.findViewById(R.id.txt_resolved_count);
        btnLogout = view.findViewById(R.id.btn_logout);

        View cardAbout = view.findViewById(R.id.card_about);
        if (cardAbout != null) {
            cardAbout.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), AboutActivity.class);
                startActivity(intent);
            });
        }

        btnLogout.setOnClickListener(v -> performLogout());

        fetchUserProfile();
    }

    private void fetchUserProfile() {
        ApiClient.getApiService(requireContext()).getUserProfile().enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<User>> call, @NonNull Response<ApiResponse<User>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user != null) {
                        populateUserDetails(user);
                    }
                } else {
                    Toast.makeText(requireContext(), "Failed to load user profile", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                Toast.makeText(requireContext(), "Error: " + t.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateUserDetails(User user) {
        txtFullName.setText(user.getFullName());
        txtUsername.setText("@" + user.getUsername());
        txtEmail.setText(user.getEmail() != null && !user.getEmail().isEmpty() ? user.getEmail() : "No email linked");
        txtTotalCount.setText(String.valueOf(user.getTotalReports()));
        txtResolvedCount.setText(String.valueOf(user.getResolvedReports()));

        // Set Initials Avatar
        if (user.getFullName() != null && !user.getFullName().isEmpty()) {
            txtAvatarInitials.setText(user.getFullName().substring(0, 1).toUpperCase());
        } else if (user.getUsername() != null && !user.getUsername().isEmpty()) {
            txtAvatarInitials.setText(user.getUsername().substring(0, 1).toUpperCase());
        } else {
            txtAvatarInitials.setText("U");
        }
    }

    private void performLogout() {
        SessionManager.getInstance(requireContext()).clearSession();
        Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
