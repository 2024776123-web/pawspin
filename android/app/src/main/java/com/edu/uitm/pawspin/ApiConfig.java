package com.edu.uitm.pawspin;

import android.os.Build;

public final class ApiConfig {

    private static boolean isEmulator() {

        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.PRODUCT.contains("sdk_gphone");
    }

    public static final String BASE_URL = isEmulator()
            ? "http://10.0.2.2/pawspin/server/api/"
            : "http://127.0.0.1:8080/pawspin/server/api/";

    public static final String GET_REPORTS =
            BASE_URL + "get_reports.php";

    public static final String ADD_REPORT =
            BASE_URL + "add_report.php";

    private ApiConfig() {
    }
}
