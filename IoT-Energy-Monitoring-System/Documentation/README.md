# IoT Energy Monitoring System

 Work in Progress (Bachelor Thesis Project)

## Overview

IoT Energy Monitoring System is a bachelor thesis project developed for monitoring and analysis of electrical energy consumption.

The system measures electrical current using an ACS712 current sensor connected to an ESP32 microcontroller. The collected data is transmitted via Wi-Fi to a Node.js backend server, stored in a PostgreSQL database and visualized through an Android mobile application.

The project provides real-time monitoring, overload protection, energy consumption statistics and intelligent energy efficiency analysis.

---

## Project Status

This project is currently under active development.

Core functionality has been implemented and tested, including ESP32 data acquisition, energy monitoring, backend communication, PostgreSQL storage and Android visualization.

Additional features such as AI-based analysis, user authentication, role management and final hardware enclosure integration are planned for future releases.

## Features

- Real-time current monitoring
- Power calculation
- Energy consumption tracking (kWh)
- Overload detection and protection
- Relay control
- Wi-Fi communication
- REST API integration
- PostgreSQL data storage
- Android mobile application
- Historical data visualization
- Energy Score analysis
- Smart energy recommendations

---

## System Architecture

```text
ACS712 Current Sensor
        │
        ▼
      ESP32
        │
     Wi-Fi
        │
        ▼
 Node.js Server
        │
        ▼
 PostgreSQL Database
        │
        ▼
 Android Application
```

---

## Technologies Used

### Hardware

- ESP32 Development Board
- ACS712 Current Sensor
- 16x2 LCD Display (I2C)
- Relay Module
- LEDs
- Power Supply

### Software

- Arduino IDE
- Java
- Android Studio
- Node.js
- Express.js
- PostgreSQL
- REST API

---

## Project Structure

```text
IoT-Energy-Monitoring-System
│
├── ESP32
│   └── esp32_energy_monitor.ino
│
├── Backend
│   ├── server.js
│   ├── db.js
│   └── package.json
│
├── Database
│   └── database.sql
│
├── Android-App
│   ├── screenshots
│   └── EnergyMonitor.apk
│
├── Hardware
│   ├── hardware_prototype.jpg
│   ├── overload_mode.jpg
│   └── architecture.png
│
└── Documentation
    └── Diploma-Thesis.pdf
```

---

## Android Application

The Android application consists of four main fragments:

### Dashboard
Displays real-time measurements and system status.

### History
Displays historical measurements and consumption trends.

### Analysis
Provides Energy Score evaluation and smart recommendations.

### Settings
Allows configuration of system parameters and notifications.

---

## Database

The PostgreSQL database contains two main tables:

### measurements

- current_value
- power_value
- energy_kwh
- status
- relay_state
- created_at

### settings

- threshold
- notifications_enabled
- day_price

---

## Future Improvements

- User authentication
- Admin and User roles
- Advanced analytics dashboard
- AI-based consumption prediction
- Cloud deployment
- Push notifications

---

## Author

Georgi Ivanov

Bachelor Degree Project

Technical University of Sofia – Plovdiv Branch

Faculty of Electronics and Automation

Computer Systems and Technologies