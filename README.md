# Advanced Fitness Tracker (Project 3)

[![Android Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg?logo=android&logoColor=white&style=flat-square)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?logo=kotlin&logoColor=white&style=flat-square)](https://kotlinlang.org)
[![MVVM Architecture](https://img.shields.io/badge/Architecture-MVVM-blue.svg?style=flat-square)](#architecture)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)

An advanced Android application that tracks steps and heart rate, supporting two distinct modes of operation: **Dataset Mode** (parsing records from imported CSV files) and **Live Sensor Mode** (using the Android hardware pedometer sensor).

---

## 🌟 Features

*   **Dual Tracking Modes**:
    *   **Dataset Mode (CSV Import)**: Ingest, parse, and analyze external CSV fitness data. Supports custom-header detection.
    *   **Live Sensor Mode**: Connects directly to the device's hardware pedometer step counter sensor to track walking metrics in real-time.
*   **Interactive Visual Analytics**: Integrates **MPAndroidChart** to display step trends and heart rate fluctuations with zooming, scaling, and interactive marker highlights.
*   **Custom Goal Management**: Configure personalized daily step goals. Goals are saved persistently using `SharedPreferences`.
*   **Goal Milestone Notifications**: Triggers system alerts and notifications immediately when target goals are accomplished.
*   **Dynamic Data Adapter**: A polymorphic RecyclerView adapter that smoothly lists steps and heart rate data under unified layouts.

---

## 🛠️ Tech Stack & Libraries

*   **Programming Language**: [Kotlin](https://kotlinlang.org/) (1.9.22)
*   **UI Framework**: Android XML (with ViewBinding) & Material Components
*   **Architecture**: MVVM (Model-View-ViewModel) with Repository pattern
*   **Asynchronous Flow**: Kotlin Coroutines & `StateFlow` / `LiveData` for reactive UI updates
*   **Navigation**: Jetpack Navigation Component
*   **Chart Visuals**: [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart)
*   **CSV Parsing**: [OpenCSV](https://opencsv.sourceforge.net/)
*   **Local Storage**: SharedPreferences

---

## 📁 Project Structure

```
com.mentor.fitnesstracker/
├── data/
│   ├── model/         # FitnessRecord (StepRecord & HeartRateRecord models)
│   ├── parser/        # CsvParser (Dynamic parsing logic for CSV files)
│   └── repository/    # FitnessRepository (Unified data and sensor cache management)
├── sensor/            # SensorTracker (Pedometer listener & lifecycle management)
├── ui/
│   ├── chart/         # ChartFragment & ChartViewModel (MPAndroidChart UI logic)
│   ├── dashboard/     # DashboardFragment & FitnessListAdapter (Record list/toggle)
│   ├── settings/      # SettingsFragment & SettingsViewModel (Goal settings)
│   └── ViewModelFactory # Factory for constructing custom ViewModels
└── MainActivity.kt    # App container with Jetpack Navigation graph
```

---

## 🚀 Getting Started

### Prerequisites
*   Android Studio (Iguana / Jellyfish / Ladybug or newer)
*   JDK 17
*   Android SDK 26 (Android 8.0) or higher (Physical device recommended for hardware sensor testing)

### 📲 Direct APK Installation (Quickest)
1. Download the [fitness-tracker.apk](https://github.com/guru-murtthy/ShadowFox-Intenship-Project-3-Advance-level-/raw/main/fitness-tracker.apk) directly from this repository.
2. Transfer it to your Android device (or download it directly on your device).
3. Open the downloaded `.apk` file and tap **Install** (enable "Install from Unknown Sources" if prompted).

### 🛠️ Building From Source
1.  **Clone the Repository**:
    ```bash
    git clone https://github.com/guru-murtthy/ShadowFox-Intenship-Project-3-Advance-level-.git
    ```
2.  **Open Project**:
    Launch Android Studio and open the project directory.
3.  **Sync Gradle**:
    Let Android Studio download dependencies and compile the Gradle files.
4.  **Run**:
    Connect a physical Android device (or emulator) and click the **Run** button (`Shift + F10`).

---

## ⚙️ How it Works

### 1. CSV Data Ingest
The app includes a flexible `CsvParser` that reads inputs and processes columns based on headers. It automatically looks for columns matching `step`, `count`, `heartrate`, `bpm`, `value`, `date`, `time`, and maps them to appropriate objects.

### 2. Sensor Integration
When switching to **Sensor Mode**, the app prompts for the `ACTIVITY_RECOGNITION` permission. Once granted, the `SensorTracker` subscribes to the hardware `TYPE_STEP_COUNTER` to record walking progress dynamically.

### 3. Local Notifications
The app runs a verification check whenever steps are updated. If the user meets their daily goal (e.g., 10,000 steps), the app utilizes `NotificationHelper` to create a notification channel and dispatch a milestone notification.
