package com.projects.minesworkermonitoring;

import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.projects.minesworkermonitoring.models.DataModifiedModel;
import com.projects.minesworkermonitoring.retrofit.IotApiService;
import com.projects.minesworkermonitoring.retrofit.RetrofitClient;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {
    private TextView tvLocation1, tvTemperature1, tvHeartRate1, tvLastUpdateTime1;
    private TextView tvLocation2, tvTemperature2, tvHeartRate2, tvLastUpdateTime2;

    private String lastUpdateTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initializations();
        requestNotificationPermission();
        getDataFromServer(1);
        getDataFromServer(2);


    }

    private void requestNotificationPermission() {

        int permissionState;
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            permissionState = ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS);
            if (permissionState == PackageManager.PERMISSION_DENIED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        } else {
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (!notificationManager.areNotificationsEnabled()) {
                // Notifications are not enabled, open settings to enable
                Intent intent = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                startActivity(intent);
            }
        }

    }

    private void initializations() {
        tvLocation1 = findViewById(R.id.tvLocation1);
        tvTemperature1 = findViewById(R.id.tvTemperature1);
        tvHeartRate1 = findViewById(R.id.tvHeartRate1);
        tvLastUpdateTime1 = findViewById(R.id.tvLastUpdateTime1);

        tvLocation2 = findViewById(R.id.tvLocation2);
        tvTemperature2 = findViewById(R.id.tvTemperature2);
        tvHeartRate2 = findViewById(R.id.tvHeartRate2);
        tvLastUpdateTime2 = findViewById(R.id.tvLastUpdateTime2);
        lastUpdateTime = getString(R.string.last_update_time);

    }

    private void getDataFromServer(int minerNo) {

        IotApiService iotApiService = RetrofitClient.getIotApiService();
        Call<DataModifiedModel> call = iotApiService.get_fields(30 + minerNo, "android");

        call.enqueue(new Callback<DataModifiedModel>() {
            @Override
            public void onResponse(Call<DataModifiedModel> call, Response<DataModifiedModel> response) {
                DataModifiedModel dataModel = response.body();
                if (dataModel != null) {
                    if (minerNo == 1) {
                        tvTemperature1.setText(dataModel.getField4().getValue());
                        tvHeartRate1.setText(dataModel.getField2().getValue());
                        tvLocation1.setText(getLocationWithLatLong(dataModel.getField1().getValue().split(",")));
                        tvLastUpdateTime1.setText(String.format(lastUpdateTime, dataModel.getField1().getLast_update_time()));
                    } else if (minerNo == 2) {
                        tvTemperature2.setText(dataModel.getField4().getValue());
                        tvHeartRate2.setText(dataModel.getField2().getValue());
                        tvLocation2.setText(getLocationWithLatLong(dataModel.getField1().getValue().split(",")));
                        tvLastUpdateTime2.setText(String.format(lastUpdateTime, dataModel.getField1().getLast_update_time()));
                    }

                }
            }

            @Override
            public void onFailure(Call<DataModifiedModel> call, Throwable t) {

            }
        });
    }

    private String getLocationWithLatLong(String[] latLong) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        List<Address> addresses = null;
        try {

            addresses = geocoder.getFromLocation(Double.parseDouble(latLong[0]),
                    Double.parseDouble(latLong[1]), 1);
            return addresses.get(0).getAddressLine(0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    Handler handler = new Handler();
    Runnable runnable;
    int delay = 5000;

    @Override
    protected void onResume() {
        handler.postDelayed(runnable = new Runnable() {
            public void run() {
                handler.postDelayed(runnable, delay);
                getDataFromServer(1);
                getDataFromServer(2);
            }
        }, delay);
        super.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(runnable); //stop handler when activity not visible super.onPause();
    }

}