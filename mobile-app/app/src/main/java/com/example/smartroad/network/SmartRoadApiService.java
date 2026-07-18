package com.example.smartroad.network;

import com.example.smartroad.model.LoginRequest;
import com.example.smartroad.model.LoginResponseData;
import com.example.smartroad.model.RegisterRequest;
import com.example.smartroad.model.Hazard;
import com.example.smartroad.model.User;
import java.util.List;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;

public interface SmartRoadApiService {
    @POST("auth/login")
    Call<ApiResponse<LoginResponseData>> login(@Body LoginRequest request);

    @POST("auth/register")
    Call<ApiResponse<LoginResponseData>> register(@Body RegisterRequest request);

    @GET("users/me")
    Call<ApiResponse<User>> getUserProfile();

    @GET("hazards")
    Call<ApiResponse<List<Hazard>>> getHazards(
            @Query("type") String type,
            @Query("status") String status
    );

    @Multipart
    @POST("hazards")
    Call<ApiResponse<Hazard>> createHazard(
            @Part("hazard_type") RequestBody hazardType,
            @Part("description") RequestBody description,
            @Part("latitude") RequestBody latitude,
            @Part("longitude") RequestBody longitude,
            @Part MultipartBody.Part photo
    );
}
