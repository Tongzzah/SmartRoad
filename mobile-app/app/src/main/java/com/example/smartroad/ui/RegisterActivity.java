package com.example.smartroad.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smartroad.R;
import com.example.smartroad.data.SessionManager;
import com.example.smartroad.model.LoginResponseData;
import com.example.smartroad.model.RegisterRequest;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout layoutFullname;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutUsername;
    private TextInputLayout layoutPassword;
    private TextInputLayout layoutConfirmPassword;

    private TextInputEditText inputFullname;
    private TextInputEditText inputEmail;
    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private TextInputEditText inputConfirmPassword;

    private Button btnRegister;
    private TextView txtLoginLink;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        layoutFullname = findViewById(R.id.layout_fullname);
        layoutEmail = findViewById(R.id.layout_email);
        layoutUsername = findViewById(R.id.layout_username);
        layoutPassword = findViewById(R.id.layout_password);
        layoutConfirmPassword = findViewById(R.id.layout_confirm_password);

        inputFullname = findViewById(R.id.input_fullname);
        inputEmail = findViewById(R.id.input_email);
        inputUsername = findViewById(R.id.input_username);
        inputPassword = findViewById(R.id.input_password);
        inputConfirmPassword = findViewById(R.id.input_confirm_password);

        btnRegister = findViewById(R.id.btn_register);
        txtLoginLink = findViewById(R.id.txt_login_link);
        progressBar = findViewById(R.id.progress_bar);

        btnRegister.setOnClickListener(v -> performRegister());
        txtLoginLink.setOnClickListener(v -> finish());
    }

    private void performRegister() {
        String fullName = inputFullname.getText().toString().trim();
        String email = inputEmail.getText().toString().trim();
        String username = inputUsername.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        String confirmPassword = inputConfirmPassword.getText().toString().trim();

        boolean isValid = true;

        // Validation - Full name
        if (fullName.isEmpty()) {
            layoutFullname.setError("Full name is required");
            isValid = false;
        } else {
            layoutFullname.setError(null);
        }

        // Validation - Email (Optional)
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError("Invalid email format");
            isValid = false;
        } else {
            layoutEmail.setError(null);
        }

        // Validation - Username
        if (username.isEmpty()) {
            layoutUsername.setError("Username is required");
            isValid = false;
        } else if (username.length() < 3 || username.length() > 50) {
            layoutUsername.setError("Username must be between 3 and 50 characters");
            isValid = false;
        } else {
            layoutUsername.setError(null);
        }

        // Validation - Password
        if (password.isEmpty()) {
            layoutPassword.setError("Password is required");
            isValid = false;
        } else if (password.length() < 6) {
            layoutPassword.setError("Password must be at least 6 characters");
            isValid = false;
        } else {
            layoutPassword.setError(null);
        }

        // Validation - Confirm Password
        if (confirmPassword.isEmpty()) {
            layoutConfirmPassword.setError("Please confirm your password");
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            layoutConfirmPassword.setError("Passwords do not match");
            isValid = false;
        } else {
            layoutConfirmPassword.setError(null);
        }

        if (!isValid) return;

        setLoading(true);

        RegisterRequest request = new RegisterRequest(fullName, email, username, password);
        ApiClient.getApiService(this).register(request).enqueue(new Callback<ApiResponse<LoginResponseData>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<LoginResponseData>> call, @NonNull Response<ApiResponse<LoginResponseData>> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<LoginResponseData> apiResponse = response.body();
                    if (apiResponse.isSuccess() && apiResponse.getData() != null) {
                        LoginResponseData data = apiResponse.getData();
                        SessionManager.getInstance(RegisterActivity.this).saveAuthSession(
                                data.getToken(),
                                data.getUser()
                        );
                        Toast.makeText(RegisterActivity.this, "Welcome " + data.getUser().getFullName(), Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        String errMsg = apiResponse.getError() != null ? apiResponse.getError() : "Registration failed";
                        Toast.makeText(RegisterActivity.this, errMsg, Toast.LENGTH_LONG).show();
                    }
                } else {
                    String errMsg = "Server error. Please try again later.";
                    if (response.errorBody() != null) {
                        try {
                            String errJson = response.errorBody().string();
                            org.json.JSONObject obj = new org.json.JSONObject(errJson);
                            if (obj.has("error")) {
                                errMsg = obj.getString("error");
                            }
                        } catch (Exception e) {
                            // ignore and use default
                        }
                    }
                    Toast.makeText(RegisterActivity.this, errMsg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<LoginResponseData>> call, @NonNull Throwable t) {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, "Network error: " + t.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnRegister.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnRegister.setEnabled(true);
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
