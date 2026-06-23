package com.example.energymonitorapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    private LinearLayout loginLayout, mainLayout;
    private EditText usernameEditText, passwordEditText;
    private Button loginButton;

    private static final String BACKEND_IP = "172.20.10.4";
    private static final String LOGIN_URL = "http://" + BACKEND_IP + ":3000/login";

    private String userRole = "USER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        loginLayout = findViewById(R.id.loginLayout);
        mainLayout = findViewById(R.id.mainLayout);

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);

        bottomNavigation = findViewById(R.id.bottomNavigation);

        loginButton.setOnClickListener(v -> {
            String username = usernameEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Въведи потребител и парола", Toast.LENGTH_SHORT).show();
                return;
            }

            loginUser(username, password);
        });

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_dashboard) {
                loadFragment(new DashboardFragment());
            } else if (id == R.id.nav_history) {
                loadFragment(new HistoryFragment());
            } else if (id == R.id.nav_analysis) {
                loadFragment(new AnalysisFragment());
            } else if (id == R.id.nav_settings) {
                if ("ADMIN".equals(userRole)) {
                    loadFragment(new SettingsFragment());
                } else {
                    Toast.makeText(this, "Нямате достъп до настройки", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }

            return true;
        });
    }

    private void loginUser(String username, String password) {
        new Thread(() -> {
            try {
                URL url = new URL(LOGIN_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(3000);

                JSONObject body = new JSONObject();
                body.put("username", username);
                body.put("password", password);

                OutputStream os = connection.getOutputStream();
                os.write(body.toString().getBytes());
                os.flush();
                os.close();

                int responseCode = connection.getResponseCode();

                Scanner scanner;

                if (responseCode >= 200 && responseCode < 300) {
                    scanner = new Scanner(connection.getInputStream());
                } else {
                    scanner = new Scanner(connection.getErrorStream());
                }

                StringBuilder response = new StringBuilder();

                while (scanner.hasNextLine()) {
                    response.append(scanner.nextLine());
                }

                scanner.close();
                connection.disconnect();

                if (responseCode == 200) {
                    JSONObject json = new JSONObject(response.toString());
                    JSONObject user = json.getJSONObject("user");

                    userRole = user.getString("role");

                    runOnUiThread(() -> openMainApp(userRole));
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(this, "Грешен потребител или парола", Toast.LENGTH_SHORT).show()
                    );
                }

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Няма връзка със сървъра", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void openMainApp(String role) {
        loginLayout.setVisibility(View.GONE);
        mainLayout.setVisibility(View.VISIBLE);

        if ("USER".equals(role)) {
            bottomNavigation.getMenu().findItem(R.id.nav_settings).setVisible(false);
            Toast.makeText(this, "Вход като USER", Toast.LENGTH_SHORT).show();
        } else {
            bottomNavigation.getMenu().findItem(R.id.nav_settings).setVisible(true);
            Toast.makeText(this, "Вход като ADMIN", Toast.LENGTH_SHORT).show();
        }

        bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        loadFragment(new DashboardFragment());
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}