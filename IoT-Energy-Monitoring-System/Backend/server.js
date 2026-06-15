const express = require("express");
const cors = require("cors");
const pool = require("./db");

const app = express();

app.use(cors());
app.use(express.json());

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

app.get("/latest", async (req, res) => {
  try {
    const result = await pool.query(
      "SELECT * FROM measurements ORDER BY created_at DESC LIMIT 1"
    );

    res.json(result.rows[0] || {});
  } catch (err) {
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
    res.status(500).json({ error: "Database error" });
  }
});

app.get("/settings", async (req, res) => {
  try {
    const result = await pool.query(
      "SELECT * FROM settings ORDER BY id DESC LIMIT 1"
    );

    res.json(result.rows[0]);
  } catch (err) {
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
        SUM(energy_kwh) AS total_energy
      FROM measurements
    `);

    res.json(result.rows[0]);
  } catch (err) {
    res.status(500).json({ error: "Database error" });
  }
});

const PORT = process.env.PORT || 3000;

app.listen(PORT, "0.0.0.0", () => {
  console.log(`Backend running on port ${PORT}`);
});