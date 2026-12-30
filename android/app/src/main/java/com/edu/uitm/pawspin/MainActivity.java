package com.edu.uitm.pawspin;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.appbar.MaterialToolbar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import android.graphics.Color;
import androidx.activity.SystemBarStyle;

public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;

    // Refresh management - Dina
    private boolean isLoadingReports = false;
    private boolean pendingRefresh = false;
    private Dialog errorDialog;

    // Category filter - Dina
    private JSONArray cachedReports = new JSONArray();
    private String selectedCategory = "All";

    // Cache custom paw marker icons
    private final Map<String, BitmapDescriptor> markerIcons =
            new HashMap<>();

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    // Auto refresh after returning from report form - Dina
    private final ActivityResultLauncher<Intent> reportFormLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (mMap != null) {

                            if (isLoadingReports) {
                                pendingRefresh = true;
                            } else {
                                loadReports();
                            }
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        // Category filter - Dina
        ChipGroup categoryFilter =
                findViewById(R.id.categoryFilter);

        categoryFilter.setOnCheckedStateChangeListener(
                (group, checkedIds) -> {

                    if (checkedIds.isEmpty()) {
                        return;
                    }

                    int checkedId = checkedIds.get(0);

                    if (checkedId == R.id.chipNeedsHelp) {

                        selectedCategory = "Needs Help";

                    } else if (checkedId == R.id.chipFeedingSpot) {

                        selectedCategory = "Feeding Spot";

                    } else if (checkedId == R.id.chipAdoption) {

                        selectedCategory = "Up for Adoption";

                    } else {

                        selectedCategory = "All";
                    }

                    // Filter existing reports without another API request
                    displayMarkers(cachedReports);
                });

        // Open report form - Bat
        findViewById(R.id.btnReport).setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    ReportFormActivity.class);

            reportFormLauncher.launch(intent);

        });
        MaterialToolbar aboutToolbar = findViewById(R.id.toolbar);
        aboutToolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_about) {
                startActivity(new Intent(this, AboutActivity.class));
                return true;
            }
            return false;
        });

        // Manual refresh button - Dina
        findViewById(R.id.btnRefresh).setOnClickListener(v -> {

            if (mMap != null) {

                loadReports();

            } else {

                Toast.makeText(
                        this,
                        "Map is not ready yet",
                        Toast.LENGTH_SHORT).show();
            }
        });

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

        // Custom marker info window
        mMap.setInfoWindowAdapter(
                new ReportInfoWindowAdapter(this));

        // Enable map controls
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setCompassEnabled(true);

        // Default location: UiTM Machang
        LatLng uitmMachang =
                new LatLng(5.7569967, 102.2734983);

        mMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        uitmMachang, 15f));

        // Check location permission
        enableUserLocation();

        // Load animal reports automatically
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

        // Prevent multiple simultaneous requests
        if (mMap == null || isLoadingReports) {
            return;
        }

        isLoadingReports = true;

        findViewById(R.id.btnRefresh).setEnabled(false);

        // Remove previous error message
        dismissErrorDialog();

        new Thread(() -> {

            HttpURLConnection connection = null;
            JSONArray downloadedReports = null;

            try {

                URL url = new URL(ApiConfig.GET_REPORTS);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setUseCaches(false);

                connection.setRequestProperty(
                        "Accept", "application/json");

                int responseCode =
                        connection.getResponseCode();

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

                downloadedReports =
                        new JSONArray(response.toString());

            } catch (Exception e) {

                android.util.Log.e(
                        "PawspinAPI",
                        "Unable to load reports", e);

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

            final JSONArray reports = downloadedReports;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                // Enable refresh button after request
                isLoadingReports = false;

                findViewById(R.id.btnRefresh).setEnabled(true);

                if (reports != null) {

                    // Cache reports for category filtering
                    cachedReports = reports;

                    // Display reports using selected category
                    displayMarkers(cachedReports);

                } else {

                    // Keep existing markers when connection fails
                    showLoadError();
                }

                // Handle return from report form during loading
                if (pendingRefresh) {

                    pendingRefresh = false;
                    loadReports();
                }
            });

        }).start();
    }

    // Error popup with Retry button - Dina, Afiq
    private void showLoadError() {

        dismissErrorDialog();

        errorDialog = new Dialog(this, R.style.Theme_PawsPin_Popup);
        errorDialog.setTitle(R.string.error_load_title);
        errorDialog.setContentView(R.layout.dialog_load_error);

        errorDialog.findViewById(R.id.btnRetry)
                .setOnClickListener(v -> loadReports());

        errorDialog.findViewById(R.id.btnCloseError)
                .setOnClickListener(v -> dismissErrorDialog());

        errorDialog.show();

        // Keep the popup narrower than the screen, also on tablets
        Window window = errorDialog.getWindow();

        if (window != null) {

            float density = getResources().getDisplayMetrics().density;
            int screenWidth = getResources().getDisplayMetrics().widthPixels;

            int popupWidth = Math.min(
                    screenWidth - Math.round(48 * density),
                    Math.round(340 * density));

            window.setLayout(
                    popupWidth,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void dismissErrorDialog() {

        if (errorDialog != null) {
            errorDialog.dismiss();
            errorDialog = null;
        }
    }

    @Override
    protected void onDestroy() {

        dismissErrorDialog();
        super.onDestroy();
    }

    // Display animal report markers - Dina
    private void displayMarkers(JSONArray reports) {

        if (mMap == null) {
            return;
        }

        // Remove old markers to prevent duplicates
        mMap.clear();

        int markerCount = 0;

        for (int i = 0; i < reports.length(); i++) {

            try {

                JSONObject report =
                        reports.getJSONObject(i);

                String username =
                        report.getString("username");

                String category =
                        report.getString("category");

                // Filter markers by selected category
                if (!selectedCategory.equals("All")
                        && !selectedCategory.equals(category)) {

                    continue;
                }

                String description =
                        report.getString("description");

                String createdAt =
                        report.getString("created_at");

                double latitude =
                        report.getDouble("latitude");

                double longitude =
                        report.getDouble("longitude");

                // Validate GPS coordinates
                if (Double.isNaN(latitude)
                        || Double.isNaN(longitude)
                        || latitude < -90 || latitude > 90
                        || longitude < -180 || longitude > 180) {

                    continue;
                }

                LatLng position =
                        new LatLng(latitude, longitude);

                // Display custom paw marker
                mMap.addMarker(new MarkerOptions()
                        .position(position)
                        .title(category)
                        .snippet(description
                                + "\nReported by: " + username
                                + "\nDate: " + createdAt)
                        .icon(getPawMarkerIcon(category))
                        .anchor(0.5f, 1f));

                markerCount++;

            } catch (Exception e) {

                android.util.Log.e(
                        "PawspinAPI",
                        "Invalid report data", e);
            }
        }

        Toast.makeText(
                this,
                markerCount + " animal reports displayed",
                Toast.LENGTH_SHORT).show();
    }

    // Create custom paw marker icon by category - Dina
    private BitmapDescriptor getPawMarkerIcon(String category) {

        // Reuse existing icon to reduce memory usage
        BitmapDescriptor cachedIcon = markerIcons.get(category);

        if (cachedIcon != null) {
            return cachedIcon;
        }

        int drawableId;

        // Select drawable based on report category
        switch (category) {

            case "Feeding Spot":
                drawableId = R.drawable.ic_paw_marker_orange;
                break;

            case "Up for Adoption":
                drawableId = R.drawable.ic_paw_marker_green;
                break;

            case "Needs Help":
                drawableId = R.drawable.ic_paw_marker;
                break;

            default:
                return BitmapDescriptorFactory.defaultMarker(
                        BitmapDescriptorFactory.HUE_BLUE);
        }

        Drawable drawable = ContextCompat.getDrawable(
                this, drawableId);

        if (drawable == null) {
            return BitmapDescriptorFactory.defaultMarker();
        }

        // Preserve original marker dimensions
        int width = drawable.getIntrinsicWidth();
        int height = drawable.getIntrinsicHeight();

        // Convert vector drawable to bitmap
        Bitmap bitmap = Bitmap.createBitmap(
                width,
                height,
                Bitmap.Config.ARGB_8888);

        Canvas canvas = new Canvas(bitmap);

        drawable.setBounds(
                0,
                0,
                width,
                height);

        // Preserve original colors and white paw icon
        drawable.draw(canvas);

        BitmapDescriptor icon =
                BitmapDescriptorFactory.fromBitmap(bitmap);

        // Save icon for reuse
        markerIcons.put(category, icon);

        return icon;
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
