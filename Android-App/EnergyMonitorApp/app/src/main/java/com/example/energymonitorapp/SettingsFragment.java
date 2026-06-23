package com.example.energymonitorapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class SettingsFragment extends Fragment {

    private EditText thresholdEdit, priceEdit;
    private CheckBox notificationsCheck;
    private Button saveSettingsButton;

    private static final String BACKEND_IP = "172.20.10.4";
    private static final String SETTINGS_URL = "http://" + BACKEND_IP + ":3000/settings";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        thresholdEdit = view.findViewById(R.id.thresholdEdit);
        priceEdit = view.findViewById(R.id.priceEdit);
        notificationsCheck = view.findViewById(R.id.notificationsCheck);
        saveSettingsButton = view.findViewById(R.id.saveSettingsButton);

        loadSettings();

        saveSettingsButton.setOnClickListener(v -> saveSettings());

        return view;
    }

    private void loadSettings() {
        new Thread(() -> {
            try {
                URL url = new URL(SETTINGS_URL);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(con.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();
                con.disconnect();

                JSONObject json = new JSONObject(response.toString());

                double threshold = json.getDouble("threshold");
                double price = json.getDouble("price_per_kwh");
                boolean notifications = json.getBoolean("notifications_enabled");

                requireActivity().runOnUiThread(() -> {
                    thresholdEdit.setText(String.valueOf(threshold));
                    priceEdit.setText(String.valueOf(price));
                    notificationsCheck.setChecked(notifications);
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "Грешка при зареждане", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void saveSettings() {
        new Thread(() -> {
            try {
                double threshold = Double.parseDouble(thresholdEdit.getText().toString());
                double price = Double.parseDouble(priceEdit.getText().toString());
                boolean notifications = notificationsCheck.isChecked();

                JSONObject json = new JSONObject();
                json.put("threshold", threshold);
                json.put("price_per_kwh", price);
                json.put("notifications_enabled", notifications);

                URL url = new URL(SETTINGS_URL);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();

                con.setRequestMethod("POST");
                con.setRequestProperty("Content-Type", "application/json");
                con.setDoOutput(true);

                OutputStream os = con.getOutputStream();
                os.write(json.toString().getBytes());
                os.flush();
                os.close();

                int responseCode = con.getResponseCode();
                con.disconnect();

                requireActivity().runOnUiThread(() -> {
                    if (responseCode == 200) {
                        Toast.makeText(getContext(), "Настройките са запазени", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Грешка при запис", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "Невалидни стойности", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }
}