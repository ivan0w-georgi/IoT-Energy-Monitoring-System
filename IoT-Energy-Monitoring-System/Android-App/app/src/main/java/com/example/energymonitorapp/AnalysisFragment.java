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

    private TextView energyCard, billCard, scoreCard, recommendationCard;

    private static final String BACKEND_IP = "172.20.10.4";
    private static final String URL_STATS = "http://" + BACKEND_IP + ":3000/stats";

    private static final double PRICE_PER_KWH_EUR = 0.14986;

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_analysis,
                container,
                false);

        energyCard = view.findViewById(R.id.energyCard);
        billCard = view.findViewById(R.id.billCard);
        scoreCard = view.findViewById(R.id.scoreCard);
        recommendationCard = view.findViewById(R.id.recommendationCard);

        loadStats();

        return view;
    }

    private void loadStats() {
        new Thread(() -> {
            try {
                URL url = new URL(URL_STATS);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();

                BufferedReader reader =
                        new BufferedReader(new InputStreamReader(con.getInputStream()));

                StringBuilder sb = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }

                reader.close();
                con.disconnect();

                JSONObject obj = new JSONObject(sb.toString());

                double avgCurrent = obj.optDouble("avg_current", 0);
                double maxCurrent = obj.optDouble("max_current", 0);
                double avgPower = obj.optDouble("avg_power", 0);
                double maxPower = obj.optDouble("max_power", 0);
                double totalEnergy = obj.optDouble("total_energy", 0);

                double monthlyForecastKwh = totalEnergy * 30.0;
                double monthlyBillEuro = monthlyForecastKwh * PRICE_PER_KWH_EUR;

                int score = calculateEnergyScore(avgCurrent, maxCurrent);

                String recommendation = getRecommendation(score);

                requireActivity().runOnUiThread(() -> {
                    energyCard.setText(
                            "⚡ Обща енергия: " + String.format("%.6f", totalEnergy) + " kWh\n" +
                                    "Среден ток: " + String.format("%.2f", avgCurrent) + " A\n" +
                                    "Максимален ток: " + String.format("%.2f", maxCurrent) + " A\n" +
                                    "Средна мощност: " + String.format("%.1f", avgPower) + " W\n" +
                                    "Максимална мощност: " + String.format("%.1f", maxPower) + " W"
                    );

                    billCard.setText(
                            "💶 Цена на електроенергия: " + PRICE_PER_KWH_EUR + " €/kWh\n" +
                                    "Прогнозна месечна консумация: " + String.format("%.4f", monthlyForecastKwh) + " kWh\n" +
                                    "Прогнозна месечна сметка: " + String.format("%.2f", monthlyBillEuro) + " €"
                    );

                    scoreCard.setText("Energy Score\n" + score + "/100");

                    if (score >= 80) {
                        scoreCard.setBackgroundColor(Color.parseColor("#22C55E"));
                    } else if (score >= 60) {
                        scoreCard.setBackgroundColor(Color.parseColor("#F59E0B"));
                    } else {
                        scoreCard.setBackgroundColor(Color.parseColor("#EF4444"));
                    }

                    recommendationCard.setText("✅ Препоръка:\n" + recommendation);
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    energyCard.setText("Грешка при зареждане на анализа");
                    billCard.setText("");
                    scoreCard.setText("Energy Score\n--/100");
                    recommendationCard.setText("");
                });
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

    private String getRecommendation(int score) {
        if (score >= 80) {
            return "Консумацията е ниска и системата работи ефективно.";
        } else if (score >= 60) {
            return "Консумацията е умерена. Препоръчва се наблюдение при включване на допълнителни товари.";
        } else {
            return "Засечена е висока консумация. Препоръчва се намаляване на товара или по-нисък праг за аларма.";
        }
    }
}