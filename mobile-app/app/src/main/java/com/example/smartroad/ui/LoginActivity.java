package com.example.smartroad.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.smartroad.R;
import com.example.smartroad.data.SessionManager;
import com.example.smartroad.model.LoginRequest;
import com.example.smartroad.model.LoginResponseData;
import com.example.smartroad.network.ApiClient;
import com.example.smartroad.network.ApiResponse;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout layoutUsername;
    private TextInputLayout layoutPassword;
    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private Button btnLogin;
    private android.widget.TextView txtRegisterLink;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Check if already logged in
        if (SessionManager.getInstance(this).isLoggedIn()) {
            navigateToMain();
            return;
        }

        layoutUsername = findViewById(R.id.layout_username);
        layoutPassword = findViewById(R.id.layout_password);
        inputUsername = findViewById(R.id.input_username);
        inputPassword = findViewById(R.id.input_password);
        btnLogin = findViewById(R.id.btn_login);
        txtRegisterLink = findViewById(R.id.txt_register_link);
        progressBar = findViewById(R.id.progress_bar);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin();
            }
        });

        txtRegisterLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });
    }

    private void performLogin() {
        String username = inputUsername.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();

        boolean isValid = true;

        if (username.isEmpty()) {
            layoutUsername.setError("Username cannot be empty");
            isValid = false;
        } else {
            layoutUsername.setError(null);
        }

        if (password.isEmpty()) {
            layoutPassword.setError("Password cannot be empty");
            isValid = false;
        } else {
            layoutPassword.setError(null);
        }

        if (!isValid) return;

        setLoading(true);

        LoginRequest loginRequest = new LoginRequest(username, password);
        ApiClient.getApiService(this).login(loginRequest).enqueue(new Callback<ApiResponse<LoginResponseData>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponseData>> call, Response<ApiResponse<LoginResponseData>> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<LoginResponseData> apiResponse = response.body();
                    if (apiResponse.isSuccess() && apiResponse.getData() != null) {
                        LoginResponseData data = apiResponse.getData();
                        SessionManager.getInstance(LoginActivity.this).saveAuthSession(
                                data.getToken(),
                                data.getUser()
                        );
                        Toast.makeText(LoginActivity.this, "Welcome " + data.getUser().getFullName(), Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        String errMsg = apiResponse.getError() != null ? apiResponse.getError() : "Login failed";
                        Toast.makeText(LoginActivity.this, errMsg, Toast.LENGTH_LONG).show();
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
                    Toast.makeText(LoginActivity.this, errMsg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LoginResponseData>> call, Throwable t) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Network error: " + t.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnLogin.setEnabled(true);
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
