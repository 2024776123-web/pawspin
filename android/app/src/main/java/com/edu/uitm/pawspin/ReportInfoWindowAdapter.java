package com.edu.uitm.pawspin;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.Marker;

public class ReportInfoWindowAdapter
        implements GoogleMap.InfoWindowAdapter {

    private final View infoWindow;

    public ReportInfoWindowAdapter(Context context) {

        android.widget.LinearLayout container =
                new android.widget.LinearLayout(context);

        infoWindow = LayoutInflater.from(context)
                .inflate(R.layout.info_window, container, false);

        container.addView(infoWindow);
    }

    private void renderInfoWindow(Marker marker) {

        TextView tvCategory =
                infoWindow.findViewById(R.id.tvCategory);

        TextView tvDescription =
                infoWindow.findViewById(R.id.tvDescription);

        TextView tvReporter =
                infoWindow.findViewById(R.id.tvReporter);

        TextView tvDate =
                infoWindow.findViewById(R.id.tvDate);

        String category = marker.getTitle();
        String snippet = marker.getSnippet();

        tvCategory.setText(category);

        // Reset report information
        tvDescription.setText("");
        tvReporter.setText("");
        tvDate.setText("");

        // Display information from API
        if (snippet != null) {

            String[] details = snippet.split(
                    "\nReported by: |\nDate: ", 3);

            if (details.length > 0) {
                tvDescription.setText(details[0]);
            }

            if (details.length > 1) {
                tvReporter.setText(
                        "Reported by: " + details[1]);
            }

            if (details.length > 2) {
                tvDate.setText(
                        "Date: " + details[2]);
            }
        }

        // Set category text color
        if ("Needs Help".equals(category)) {

            tvCategory.setTextColor(
                    Color.parseColor("#D32F2F"));

        } else if ("Feeding Spot".equals(category)) {

            tvCategory.setTextColor(
                    Color.parseColor("#E65100"));

        } else if ("Up for Adoption".equals(category)) {

            tvCategory.setTextColor(
                    Color.parseColor("#2E7D32"));

        } else {

            tvCategory.setTextColor(
                    Color.parseColor("#5D4037"));
        }
    }

    @Nullable
    @Override
    public View getInfoWindow(@NonNull Marker marker) {

        return null;
    }

    @Nullable
    @Override
    public View getInfoContents(@NonNull Marker marker) {

        renderInfoWindow(marker);

        return (View) infoWindow.getParent();
    }
}
