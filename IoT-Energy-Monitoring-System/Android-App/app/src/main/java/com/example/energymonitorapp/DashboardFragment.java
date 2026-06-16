package com.example.energymonitorapp;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class DashboardFragment extends Fragment {

    private TextView currentText, powerText, statusText, relayText;
    private Button resetButton;

    private static final String BACKEND_IP = "172.20.10.4";
    private static final String DATA_URL = "http://" + BACKEND_IP + ":3000/latest";

    private static final String ESP32_IP = "172.20.10.2";
    private static final String RESET_URL = "http://" + ESP32_IP + "/reset";

    private Handler handler = new Handler();

    private final Runnable autoRefresh = new Runnable() {
        @Override
        public void run() {
            loadData();
            handler.postDelayed(this, 1000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        currentText = view.findViewById(R.id.currentText);
        powerText = view.findViewById(R.id.powerText);
        statusText = view.findViewById(R.id.statusText);
        relayText = view.findViewById(R.id.relayText);
        resetButton = view.findViewById(R.id.resetButton);

        resetButton.setOnClickListener(v -> resetRelay());

        loadData();
        handler.postDelayed(autoRefresh, 1000);

        return view;
    }

    private void resetRelay() {
        new Thread(() -> {
            try {
                URL url = new URL(RESET_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(3000);

                int responseCode = connection.getResponseCode();
                connection.disconnect();

                requireActivity().runOnUiThread(() -> {
                    if (responseCode == 200) {
                        Toast.makeText(getContext(), "Релето е включено", Toast.LENGTH_SHORT).show();
                        loadData();
                    } else {
                        Toast.makeText(getContext(), "Грешка при включване на релето", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "Няма връзка с ESP32", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void loadData() {
        new Thread(() -> {
            try {
                URL url = new URL(DATA_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(3000);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();
                connection.disconnect();

                JSONObject json = new JSONObject(response.toString());

                double current = json.getDouble("current_value");
                double power = json.getDouble("power_value");
                String status = json.getString("status");
                String relay = json.getString("relay_state");

                requireActivity().runOnUiThread(() -> {
                    currentText.setText(String.format("Ток: %.2f A", current));
                    powerText.setText(String.format("Мощност: %.1f W", power));

                    relayText.setText("Реле: " + (relay.equals("ON") ? "ВКЛЮЧЕНО" : "ИЗКЛЮЧЕНО"));

                    if (status.equals("OVERLOAD")) {
                        statusText.setText("ПРЕТОВАРВАНЕ");
                        statusText.setBackgroundColor(Color.parseColor("#EF4444"));
                    } else {
                        statusText.setText("НОРМАЛНО СЪСТОЯНИЕ");
                        statusText.setBackgroundColor(Color.parseColor("#22C55E"));
                    }
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    statusText.setText("НЯМА ВРЪЗКА С BACKEND");
                    statusText.setBackgroundColor(Color.parseColor("#F59E0B"));
                });
            }
        }).start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(autoRefresh);
    }
}