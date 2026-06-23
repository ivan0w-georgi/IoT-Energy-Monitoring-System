package com.example.energymonitorapp;

import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class AnalysisFragment extends Fragment {

    private TextView aiCard, energyCard, scoreCard;

    private static final String BACKEND_IP = "172.20.10.4";
    private static final String URL_STATS = "http://" + BACKEND_IP + ":3000/stats";
    private static final String URL_AI = "http://" + BACKEND_IP + ":3000/ai-analysis";
    private static final String URL_SETTINGS = "http://" + BACKEND_IP + ":3000/settings";

    private double pricePerKwh = 0.30;

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_analysis,
                container,
                false);

        aiCard = view.findViewById(R.id.aiCard);
        energyCard = view.findViewById(R.id.energyCard);
        scoreCard = view.findViewById(R.id.scoreCard);

        loadSettingsAndAnalysis();

        return view;
    }

    private String getJsonFromUrl(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection con = (HttpURLConnection) url.openConnection();

        con.setConnectTimeout(3000);
        con.setReadTimeout(3000);

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(con.getInputStream()));

        StringBuilder sb = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }

        reader.close();
        con.disconnect();

        return sb.toString();
    }

    private void loadSettingsAndAnalysis() {
        new Thread(() -> {
            try {
                String response = getJsonFromUrl(URL_SETTINGS);
                JSONObject obj = new JSONObject(response);

                pricePerKwh = obj.optDouble("price_per_kwh", 0.30);

            } catch (Exception ignored) {
                pricePerKwh = 0.30;
            }

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    loadAiAnalysis();
                    loadStats();
                });
            }
        }).start();
    }

    private void loadAiAnalysis() {
        new Thread(() -> {
            try {
                String response = getJsonFromUrl(URL_AI);
                JSONObject obj = new JSONObject(response);

                double predictedDailyKwh = obj.optDouble("predicted_daily_kwh", 0);
                double mlPredictedMonthlyKwh = obj.optDouble("ml_predicted_monthly_kwh", 0);
                int mlConfidence = obj.optInt("ml_confidence", 0);
                double avgPower = obj.optDouble("avg_power", 0);
                double maxPower = obj.optDouble("max_power", 0);
                double predictedPower = avgPower * 1.10;
                String recommendation = obj.optString(
                        "recommendation",
                        "Няма налична препоръка."
                );

                double predictedMonthlyKwh = predictedDailyKwh * 30.0;
                double predictedMonthlyBill = predictedMonthlyKwh * pricePerKwh;

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        aiCard.setText(
                                "🤖 AI Energy Advisor\n\n" +

                                        "Средна мощност: " +
                                        String.format("%.1f", avgPower) + " W\n" +

                                        "Максимална мощност: " +
                                        String.format("%.1f", maxPower) + " W\n" +

                                        "Прогнозна мощност: " +
                                        String.format("%.1f", predictedPower) + " W\n\n" +

                                        "AI препоръка:\n" +
                                        recommendation + "\n\n" +

                                        "🧠 Machine Learning Forecast\n" +
                                        "ML прогноза за месец: " +
                                        String.format("%.4f", mlPredictedMonthlyKwh) +
                                        " kWh\n" +

                                        "Достоверност на модела: " +
                                        mlConfidence + "%"
                        );
                    });
                }

            } catch (Exception e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            aiCard.setText("🤖 AI Energy Advisor\nГрешка при зареждане на AI анализа.")
                    );
                }
            }
        }).start();
    }

    private void loadStats() {
        new Thread(() -> {
            try {
                String response = getJsonFromUrl(URL_STATS);
                JSONObject obj = new JSONObject(response);

                double avgCurrent = obj.optDouble("avg_current", 0);
                double maxCurrent = obj.optDouble("max_current", 0);
                double avgPower = obj.optDouble("avg_power", 0);
                double maxPower = obj.optDouble("max_power", 0);
                double totalEnergy = obj.optDouble("total_energy", 0);

                int score = calculateEnergyScore(avgCurrent, maxCurrent);

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        energyCard.setText(
                                "⚡ Обща енергия: " + String.format("%.6f", totalEnergy) + " kWh\n" +
                                        "Среден ток: " + String.format("%.2f", avgCurrent) + " A\n" +
                                        "Максимален ток: " + String.format("%.2f", maxCurrent) + " A\n"
                        );

                        scoreCard.setText("Energy Score\n" + score + "/100");

                        if (score >= 80) {
                            scoreCard.setBackgroundColor(Color.parseColor("#22C55E"));
                        } else if (score >= 60) {
                            scoreCard.setBackgroundColor(Color.parseColor("#F59E0B"));
                        } else {
                            scoreCard.setBackgroundColor(Color.parseColor("#EF4444"));
                        }
                    });
                }

            } catch (Exception e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        energyCard.setText("Грешка при зареждане на анализа");
                        scoreCard.setText("Energy Score\n--/100");
                    });
                }
            }
        }).start();
    }

    private int calculateEnergyScore(double avgCurrent, double maxCurrent) {
        int score = 100;

        if (avgCurrent > 0.20) score -= 10;
        if (avgCurrent > 0.40) score -= 15;
        if (avgCurrent > 0.60) score -= 20;

        if (maxCurrent > 0.65) score -= 25;

        if (score < 0) score = 0;

        return score;
    }
}