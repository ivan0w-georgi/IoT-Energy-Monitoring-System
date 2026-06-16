package com.example.energymonitorapp;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.components.Description;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class HistoryFragment extends Fragment {

    private TextView historyText;
    private LineChart lineChart;

    private static final String URL_HISTORY =
            "http://172.20.10.4:3000/history";

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_history,
                container,
                false);

        historyText = view.findViewById(R.id.historyText);
        lineChart = view.findViewById(R.id.lineChart);

        loadHistory();

        return view;
    }

    private void loadHistory() {
        new Thread(() -> {
            try {
                URL url = new URL(URL_HISTORY);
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

                JSONArray arr = new JSONArray(sb.toString());

                ArrayList<Entry> entries = new ArrayList<>();
                StringBuilder result = new StringBuilder();

                for (int i = arr.length() - 1; i >= 0; i--) {
                    JSONObject obj = arr.getJSONObject(i);

                    double current = obj.getDouble("current_value");
                    double power = obj.getDouble("power_value");
                    double energy = obj.getDouble("energy_kwh");
                    String status = obj.getString("status");

                    int index = arr.length() - 1 - i;

                    entries.add(new Entry(index, (float) current));

                    result.append("Ток: ")
                            .append(String.format("%.2f", current))
                            .append(" A | ");

                    result.append("Мощност: ")
                            .append(String.format("%.1f", power))
                            .append(" W | ");

                    result.append("Енергия: ")
                            .append(String.format("%.6f", energy))
                            .append(" kWh | ");

                    result.append("Статус: ")
                            .append(status)
                            .append("\n\n");
                }

                requireActivity().runOnUiThread(() -> {
                    historyText.setText(result.toString());
                    drawChart(entries);
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        historyText.setText("Грешка при зареждане на историята"));
            }
        }).start();
    }

    private void drawChart(ArrayList<Entry> entries) {
        LineDataSet dataSet = new LineDataSet(entries, "Ток (A)");
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(3f);
        dataSet.setValueTextSize(10f);

        LineData lineData = new LineData(dataSet);
        lineChart.setData(lineData);

        Description description = new Description();
        description.setText("Графика на тока");
        lineChart.setDescription(description);

        lineChart.getAxisRight().setEnabled(false);
        lineChart.invalidate();
    }
}