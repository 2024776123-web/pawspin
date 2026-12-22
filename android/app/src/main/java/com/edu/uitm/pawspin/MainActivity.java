package com.edu.uitm.pawspin;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btnReport).setOnClickListener(v ->
        startActivity(new Intent(this, ReportFormActivity.class)));

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom);

                    return insets;
                });

        // Initialize location services
        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        // Initialize Google Map
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {

        mMap = googleMap;
        mMap.setInfoWindowAdapter(new ReportInfoWindowAdapter(this));

        // Enable map controls
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setCompassEnabled(true);

        // Default location: UiTM Machang
        LatLng uitmMachang = new LatLng(5.7569967, 102.2734983);

        mMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(uitmMachang, 15f));

        // Check location permission
        enableUserLocation();

        // Load animal reports from server
        loadReports();
    }

    private void enableUserLocation() {

        if (mMap == null) {
            return;
        }

        boolean fineLocation =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        boolean coarseLocation =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        if (!fineLocation && !coarseLocation) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST_CODE);

            return;
        }

        // Display blue location dot
        mMap.setMyLocationEnabled(true);
        mMap.getUiSettings().setMyLocationButtonEnabled(true);

        // Get current user location
        int priority = fineLocation
                ? Priority.PRIORITY_HIGH_ACCURACY
                : Priority.PRIORITY_BALANCED_POWER_ACCURACY;

        fusedLocationClient.getCurrentLocation(priority, null)
                .addOnSuccessListener(this, location -> {

                    if (location != null && mMap != null) {

                        LatLng currentLocation = new LatLng(
                                location.getLatitude(),
                                location.getLongitude());

                        mMap.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                        currentLocation, 16f));

                    } else {

                        Toast.makeText(
                                this,
                                "Current location is unavailable",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(this, e -> {

                    Toast.makeText(
                            this,
                            "Unable to get current location",
                            Toast.LENGTH_SHORT).show();
                });
    }

    // Download reports from PHP API
    private void loadReports() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.GET_REPORTS);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty(
                        "Accept", "application/json");

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw new Exception(
                            "Server response: " + responseCode);
                }

                StringBuilder response = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream(),
                                StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }

                JSONArray reports =
                        new JSONArray(response.toString());

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        displayMarkers(reports);
                    }
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "PawspinAPI",
                        "Unable to load reports", e);

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                MainActivity.this,
                                "Unable to load animal reports",
                                Toast.LENGTH_LONG).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // Display animal report markers
    private void displayMarkers(JSONArray reports) {

        if (mMap == null) {
            return;
        }

        mMap.clear();

        int markerCount = 0;

        for (int i = 0; i < reports.length(); i++) {

            try {

                JSONObject report = reports.getJSONObject(i);

                String username = report.getString("username");
                String category = report.getString("category");
                String description = report.getString("description");
                String createdAt = report.getString("created_at");

                double latitude = report.getDouble("latitude");
                double longitude = report.getDouble("longitude");

                if (Double.isNaN(latitude)
                        || Double.isNaN(longitude)
                        || latitude < -90 || latitude > 90
                        || longitude < -180 || longitude > 180) {
                    continue;
                }

                LatLng position = new LatLng(latitude, longitude);

                float markerColor = getMarkerColor(category);

                mMap.addMarker(new MarkerOptions()
                        .position(position)
                        .title(category)
                        .snippet(description
                                + "\nReported by: " + username
                                + "\nDate: " + createdAt)
                        .icon(BitmapDescriptorFactory
                                .defaultMarker(markerColor)));

                markerCount++;

            } catch (Exception e) {

                android.util.Log.e(
                        "PawspinAPI",
                        "Invalid report data", e);
            }
        }

        Toast.makeText(
                this,
                markerCount + " animal reports loaded",
                Toast.LENGTH_SHORT).show();
    }

    // Assign marker color based on category
    private float getMarkerColor(String category) {

        switch (category) {

            case "Needs Help":
                return BitmapDescriptorFactory.HUE_RED;

            case "Feeding Spot":
                return BitmapDescriptorFactory.HUE_ORANGE;

            case "Up for Adoption":
                return BitmapDescriptorFactory.HUE_GREEN;

            default:
                return BitmapDescriptorFactory.HUE_AZURE;
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {

            boolean permissionGranted = false;

            for (int result : grantResults) {

                if (result == PackageManager.PERMISSION_GRANTED) {
                    permissionGranted = true;
                    break;
                }
            }

            if (permissionGranted) {

                enableUserLocation();

            } else {

                Toast.makeText(
                        this,
                        "Location permission denied",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}
