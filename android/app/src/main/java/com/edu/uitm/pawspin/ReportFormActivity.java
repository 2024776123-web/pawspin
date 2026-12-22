package com.edu.uitm.pawspin;

import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

public class ReportFormActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etDescription;
    private RadioGroup rgCategory;
    private TextView tvLocation;
    private double latitude = 0;
    private double longitude = 0;
    private boolean hasLocation = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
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

        // Lokasi dihantar dari skrin peta (kalau ada)
        if (getIntent().hasExtra("latitude") && getIntent().hasExtra("longitude")) {
            latitude = getIntent().getDoubleExtra("latitude", 0);
            longitude = getIntent().getDoubleExtra("longitude", 0);
            hasLocation = true;
            tvLocation.setText("Location: " + latitude + ", " + longitude);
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

        RadioButton selected = findViewById(checkedId);
        String category = selected.getText().toString(); // sama dengan ENUM dalam database

        // TODO: hantar ke server
        Toast.makeText(this, "Ready to send: " + category, Toast.LENGTH_SHORT).show();
    }
}