const express = require("express");
const cors = require("cors");
const pool = require("./db");

const app = express();

app.use(cors());
app.use(express.json());

// =======================
// ESP32 DATA
// =======================

app.post("/data", async (req, res) => {
  try {
    const { current, power, energy, status, relay } = req.body;

    await pool.query(
      `INSERT INTO measurements 
       (current_value, power_value, energy_kwh, status, relay_state)
       VALUES ($1, $2, $3, $4, $5)`,
      [current, power, energy, status, relay]
    );

    res.json({ message: "Data saved successfully" });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

// =======================
// BASIC DATA ROUTES
// =======================

app.get("/latest", async (req, res) => {
  try {
    const result = await pool.query(
      "SELECT * FROM measurements ORDER BY created_at DESC LIMIT 1"
    );

    res.json(result.rows[0] || {});
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

app.get("/history", async (req, res) => {
  try {
    const result = await pool.query(
      "SELECT * FROM measurements ORDER BY created_at DESC LIMIT 50"
    );

    res.json(result.rows);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

app.get("/stats", async (req, res) => {
  try {
    const result = await pool.query(`
      SELECT 
        AVG(current_value) AS avg_current,
        MAX(current_value) AS max_current,
        MIN(current_value) AS min_current,
        AVG(power_value) AS avg_power,
        MAX(power_value) AS max_power,
        (
          SELECT energy_kwh 
          FROM measurements 
          ORDER BY created_at DESC 
          LIMIT 1
        ) AS total_energy
      FROM (
        SELECT *
        FROM measurements
        WHERE current_value <= 1.20
          AND power_value <= 15
        ORDER BY created_at DESC
        LIMIT 50
      ) AS recent
    `);

    res.json(result.rows[0]);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

// =======================
// SETTINGS
// =======================

app.get("/settings", async (req, res) => {
  try {
    const result = await pool.query(
      "SELECT * FROM settings ORDER BY id DESC LIMIT 1"
    );

    res.json(result.rows[0] || {});
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

app.post("/settings", async (req, res) => {
  try {
    const { threshold, price_per_kwh, notifications_enabled } = req.body;

    await pool.query(
      `UPDATE settings 
       SET threshold = $1, price_per_kwh = $2, notifications_enabled = $3
       WHERE id = 1`,
      [threshold, price_per_kwh, notifications_enabled]
    );

    res.json({ message: "Settings updated" });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Database error" });
  }
});

// =======================
// LOGIN WITH ROLES
// =======================

app.post("/login", async (req, res) => {
  try {
    const { username, password } = req.body;

    const result = await pool.query(
      `SELECT id, username, role 
       FROM users 
       WHERE username = $1 AND password = $2`,
      [username, password]
    );

    if (result.rows.length === 0) {
      return res.status(401).json({
        success: false,
        message: "Invalid username or password"
      });
    }

    res.json({
      success: true,
      user: result.rows[0]
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Login error" });
  }
});

// =======================
// MACHINE LEARNING FUNCTION
// =======================

function linearRegressionPredict(data) {
  const points = data
    .map((row, index) => ({
      x: index + 1,
      y: Number(row.power_value) || 0
    }))
    .filter(p => p.y > 0 && p.y < 100);

  const n = points.length;

  if (n < 2) {
    return {
      predicted_monthly_kwh: 0,
      confidence: 0
    };
  }

  let sumX = 0;
  let sumY = 0;
  let sumXY = 0;
  let sumXX = 0;

  points.forEach(p => {
    sumX += p.x;
    sumY += p.y;
    sumXY += p.x * p.y;
    sumXX += p.x * p.x;
  });

  const slope = (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX);
  const intercept = (sumY - slope * sumX) / n;

  const nextX = n + 1;
  let predictedPower = intercept + slope * nextX;

  if (predictedPower < 0) predictedPower = 0;

  const predictedDailyKwh = (predictedPower * 24) / 1000;
  const predictedMonthlyKwh = predictedDailyKwh * 30;

  const confidence = Math.min(95, Math.max(50, n * 2));

  return {
    predicted_monthly_kwh: Number(predictedMonthlyKwh.toFixed(4)),
    confidence: confidence
  };
}

// =======================
// AI / MACHINE LEARNING ANALYSIS
// =======================

app.get("/ai-analysis", async (req, res) => {
  try {
    const result = await pool.query(`
      SELECT current_value, power_value, energy_kwh, status, created_at
      FROM measurements
      WHERE power_value <= 15 AND current_value <= 1.20
      ORDER BY created_at DESC
      LIMIT 50
    `);

    const data = result.rows;

    if (data.length === 0) {
      return res.json({
        energy_score: 100,
        avg_power: 0,
        max_power: 0,
        overloads: 0,
        predicted_daily_kwh: 0,
        ml_predicted_monthly_kwh: 0,
        ml_confidence: 0,
        recommendation: "Няма достатъчно данни за извършване на AI анализ."
      });
    }

    let avgPower = 0;
    let maxPower = 0;
    let overloads = 0;

    data.forEach(row => {
      const power = Number(row.power_value) || 0;

      avgPower += power;

      if (power > maxPower) {
        maxPower = power;
      }

      if (row.status === "OVERLOAD") {
        overloads++;
      }
    });

    avgPower = avgPower / data.length;

    let energyScore = 100;

    if (avgPower > 5) energyScore -= 15;
    if (avgPower > 8) energyScore -= 20;
    if (maxPower > 10) energyScore -= 15;
    if (overloads > 0) energyScore -= overloads * 10;

    if (energyScore < 0) energyScore = 0;
    if (energyScore > 100) energyScore = 100;

    const predictedDailyConsumption = (avgPower * 24) / 1000;
    const mlPrediction = linearRegressionPredict(data);

    let recommendation = "";

    if (energyScore >= 80) {
      recommendation =
        "Консумацията е ефективна. Не са засечени сериозни проблеми.";
    } else if (energyScore >= 50) {
      recommendation =
        "Консумацията е умерена. Препоръчва се намаляване на ненужните товари.";
    } else {
      recommendation =
        "Засечена е висока консумация или претоварване. Проверете свързаните консуматори и намалете товара.";
    }

    res.json({
      energy_score: Math.round(energyScore),
      avg_power: Number(avgPower.toFixed(2)),
      max_power: Number(maxPower.toFixed(2)),
      overloads: overloads,
      predicted_daily_kwh: Number(predictedDailyConsumption.toFixed(4)),
      ml_predicted_monthly_kwh: mlPrediction.predicted_monthly_kwh,
      ml_confidence: mlPrediction.confidence,
      recommendation: recommendation
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "AI analysis error" });
  }
});

// =======================
// RESET DATA
// =======================

app.post("/reset-data", async (req, res) => {
  try {
    await pool.query("DELETE FROM measurements");

    res.json({
      success: true,
      message: "Measurements reset successfully"
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: "Reset error" });
  }
});

// =======================
// SERVER START
// =======================

const PORT = process.env.PORT || 3000;

app.listen(PORT, "0.0.0.0", () => {
  console.log(`Backend running on port ${PORT}`);
});