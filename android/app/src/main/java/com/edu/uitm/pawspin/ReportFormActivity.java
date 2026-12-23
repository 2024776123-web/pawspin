package com.edu.uitm.pawspin;

import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.appbar.MaterialToolbar;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.graphics.Color;
import androidx.activity.SystemBarStyle;


public class ReportFormActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etDescription;
    private RadioGroup rgCategory;
    private TextView tvLocation;
    private double latitude = 0;
    private double longitude = 0;
    private boolean hasLocation = false;

    private Button btnSubmit;
    private FusedLocationProviderClient fusedClient;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String deviceInfo;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                        boolean granted =
                                Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                        if (granted) {
                            fetchLocation();
                        } else {
                            tvLocation.setText("Location: permission denied");
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_report_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etUsername = findViewById(R.id.etUsername);
        etDescription = findViewById(R.id.etDescription);
        rgCategory = findViewById(R.id.rgCategory);
        tvLocation = findViewById(R.id.tvLocation);

        btnSubmit = findViewById(R.id.btnSubmit);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        deviceInfo = Build.MANUFACTURER + " " + Build.MODEL
                + " (Android " + Build.VERSION.RELEASE + ")";

        // Lokasi dihantar dari skrin peta (kalau ada)
        if (getIntent().hasExtra("latitude") && getIntent().hasExtra("longitude")) {
            latitude = getIntent().getDoubleExtra("latitude", 0);
            longitude = getIntent().getDoubleExtra("longitude", 0);
            hasLocation = true;
            tvLocation.setText("Location: " + latitude + ", " + longitude);
        }else{
            requestLocation();
        }

        findViewById(R.id.btnSubmit).setOnClickListener(v -> submitReport());
    }

    private void submitReport() {
        String username = String.valueOf(etUsername.getText()).trim();
        String description = String.valueOf(etDescription.getText()).trim();
        int checkedId = rgCategory.getCheckedRadioButtonId();

        if (username.isEmpty()) {
            etUsername.setError("Please enter your name");
            return;
        }
        if (checkedId == -1) {
            Toast.makeText(this, "Please choose a category", Toast.LENGTH_SHORT).show();
            return;
        }
        if (description.isEmpty()) {
            etDescription.setError("Please add a description");
            return;
        }
        if (!hasLocation) {
            Toast.makeText(this, "Location not ready yet. Please wait or turn on GPS.",
                    Toast.LENGTH_SHORT).show();
            requestLocation();
            return;
        }

        RadioButton selected = findViewById(checkedId);
        String category = selected.getText().toString(); // sama dengan ENUM dalam database

        sendReport(username, category, description);
    }
    //Update feature/report-submit (Bat)
    private void requestLocation() {
        boolean fine = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (fine || coarse) {
            fetchLocation();
        } else {
            tvLocation.setText("Location: waiting for permission...");
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        tvLocation.setText("Location: getting GPS...");
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        latitude = location.getLatitude();
                        longitude = location.getLongitude();
                        hasLocation = true;
                        tvLocation.setText("Location: " + latitude + ", " + longitude);
                    } else {
                        tvLocation.setText("Location: not available (turn on GPS)");
                    }
                })
                .addOnFailureListener(e -> tvLocation.setText("Location: failed to get GPS"));
    }

    private void sendReport(String username, String category, String description) {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Sending...");

        executor.execute(() -> {
            boolean success = false;
            String serverMessage = "";
            HttpURLConnection conn = null;

            try {
                String body = "username=" + enc(username)
                        + "&category=" + enc(category)
                        + "&description=" + enc(description)
                        + "&latitude=" + String.format(Locale.US, "%.7f", latitude)
                        + "&longitude=" + String.format(Locale.US, "%.7f", longitude)
                        + "&device_info=" + enc(deviceInfo);

                URL url = new URL(ApiConfig.ADD_REPORT);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                InputStream stream = (code >= 200 && code < 400)
                        ? conn.getInputStream() : conn.getErrorStream();
                String response = readAll(stream);

                success = (code == 200 || code == 201);
                if (!success) {
                    try {
                        JSONObject json = new JSONObject(response);
                        serverMessage = json.optString("message", json.optString("error", ""));
                    } catch (Exception ignored) {
                        // response was not JSON
                    }
                }
            } catch (Exception e) {
                success = false;
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }

            final boolean ok = success;
            final String msg = serverMessage;
            runOnUiThread(() -> onSendResult(ok, msg));
        });
    }

    private void onSendResult(boolean ok, String serverMessage) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        btnSubmit.setEnabled(true);
        btnSubmit.setText("Submit report");

        if (ok) {
            Toast.makeText(this, "Report submitted. Thank you!", Toast.LENGTH_LONG).show();
            setResult(RESULT_OK);
            finish();
        } else {
            String text = serverMessage.isEmpty()
                    ? "Failed to send report. Check your connection and try again."
                    : "Failed: " + serverMessage;
            Toast.makeText(this, text, Toast.LENGTH_LONG).show();
        }
    }

    private static String enc(String value) throws UnsupportedEncodingException {
        return URLEncoder.encode(value, "UTF-8");
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader =
                     new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}