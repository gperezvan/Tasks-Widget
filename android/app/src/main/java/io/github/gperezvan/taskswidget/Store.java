package io.github.gperezvan.taskswidget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The script's address and the last numbers, kept in the app's private storage. */
final class Store {
    private final SharedPreferences prefs;

    Store(Context context) {
        prefs = context.getSharedPreferences("widget", Context.MODE_PRIVATE);
    }

    static boolean isAddress(String url) {
        return url.matches("https://script\\.google\\.com/macros/s/[\\w-]+/exec");
    }

    String url() {
        return prefs.getString("url", "");
    }

    void setUrl(String url) {
        prefs.edit().putString("url", url).apply();
    }

    long at() {
        return prefs.getLong("at", 0);
    }

    boolean failed() {
        return prefs.getBoolean("failed", false);
    }

    void setFailed() {
        prefs.edit().putBoolean("failed", true).apply();
    }

    void setBody(String body) {
        prefs.edit().putString("body", body).putLong("at", System.currentTimeMillis()).putBoolean("failed", false).apply();
    }

    Week week(LocalDate today) {
        try {
            String body = prefs.getString("body", null);
            return body == null ? null : new Week(rows(body), today);
        } catch (JSONException e) {
            return null;
        }
    }

    /** {"values": [["Day","New","Done"], ["12-25","6","2"], ...]} */
    static List<String[]> rows(String body) throws JSONException {
        JSONArray values = new JSONObject(body).getJSONArray("values");
        List<String[]> rows = new ArrayList<>();
        for (int i = Math.max(1, values.length() - 7); i < values.length(); i++) {
            JSONArray r = values.getJSONArray(i);
            String day = r.getString(0);
            if (!day.matches("(0?[1-9]|1[0-2])-(0?[1-9]|[12]\\d|3[01])")) throw new JSONException("Not a day: " + day);
            rows.add(new String[]{day, String.valueOf(r.getInt(1)), String.valueOf(r.getInt(2))});
        }
        if (rows.isEmpty()) throw new JSONException("No days");
        return rows;
    }

    /** Asks the script for the numbers and keeps them. Not for the main thread. */
    void load(String url) throws IOException, JSONException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setUseCaches(false);
            if (c.getResponseCode() != 200) throw new IOException("The script answered " + c.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] part = new byte[8192];
                for (int n; (n = in.read(part)) > 0; ) {
                    out.write(part, 0, n);
                    if (out.size() > 200000) throw new IOException("The answer is too long");
                }
            }
            String body = new String(out.toByteArray(), StandardCharsets.UTF_8);
            rows(body);
            setBody(body);
        } finally {
            c.disconnect();
        }
    }
}
