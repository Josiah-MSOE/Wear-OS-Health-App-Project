Watch This — Wear OS Biometric Safety Tracker
===================================

**Target API:** 30+ (Wear OS) | **Architecture:** Standalone Watch App + Dockerized Manager Dashboard

Watch This is a Wear OS smartwatch application designed specifically for trade workers to monitor their biometric and physical activity data during work hours. The app works passively to collect heart rate, physical activity, and environmental exposure data with minimal device interaction. Data is displayed in real-time on the watch and synchronized to a Manager Dashboard via MQTT for overview, analysis, and safety interventions.

------------------------


## Table of Contents
1. Application Features
2. General Usage
3. Connecting the Manager Dashboard (Docker/MQTT)
4. Installation & Setup
5. Known Faults & Troubleshooting
6. Team & License

1\. Application Features
------------------------

*   **Live Biometric Monitoring:** Real-time Heart Rate (BPM) tracking, including daily and hourly averages.

*   **Target Zone Alerts:** Haptic feedback automatically triggers when a worker's heart rate enters high-risk zones.

*   **High-Impact Activity (HIA):** Tracks the total duration of high-impact work sessions. Used to start tracking for manager dashboard.

*   **Vibration Exposure:** Uses linear acceleration to calculate daily exposure to heavy power tools, complete with customizable safe-limit haptic warnings.

*   **Movement Tracking:** Calculates total distance traveled and average speed throughout the workday.

*   **Manager Interventions:** Synchronizes live data to a manager's web dashboard. Managers can remotely trigger Break Reminders and custom haptic alerts on the worker's watch.

*   **Background Operation:** Continuous tracking and MQTT synchronization even when the watch screen is off or asleep.

*   **Ambidextrous Support:** UI and tracking support for wearing the device on either the left or right wrist.


2\. General Usage
-----------------

1.  **Launch:** Open the _WearOS App_ on your device.

2.  **Permissions:** Upon first launch, approve all required sensor and location permissions to ensure accurate tracking.

3.  **Navigation:** Swipe or scroll through the interface to view key metrics (Live BPM, Distance, Vibration Exposure).

4.  **Start a Session:** To begin transmitting data to the Manager Dashboard, initiate a High Impact session.

5.  **Alerts:** Any sensor errors or out-of-bounds metrics (e.g., hitting the vibration limit) will trigger an on-screen visual and a haptic buzz.


3\. Connecting the Manager Dashboard (Docker/MQTT)
--------------------------------------------------

To stream live watch data to the Manager's Vue dashboard, the watch must point to the machine hosting the Mosquitto broker.

### Step 1: Find the Host IPv4 Address

*   **Windows:** Open Command Prompt and run ipconfig.

*   **Mac:** Open Terminal and run ifconfig.

*   Locate your active Wi-Fi or Ethernet adapter and copy the IPv4 Address (e.g., 10.199.252.109).


### Step 2: Update the Watch App

Update the serverUri variable inside MqttManager.kt with your copied IP address. _Note: This exact IP configuration works for both an Android Emulator and a physical watch, provided they are on the same Wi-Fi network._

### Step 3: Launch the Backend

Inside the Manager Project Folder (refer to the Team-Blocks Manager Dashboard README), launch the Docker containers:

Inside Terminal:

docker compose down -v  
docker compose up --build   `

Access the live dashboard in your browser at: http://localhost:5173/

4\. Installation & Setup
------------------------

### Developer Instructions
1. Clone the repo  
   **Gitbash SSH:**  
   git clone git@gitlab.com:msoe.edu/sdl/y26swe2710-hasker/1-watch-this-wearos-swe2710s26.git  
   git pull  
   **Clone w/ HTTPS:**  
   https://gitlab.com/msoe.edu/sdl/y26swe2710-hasker/1-watch-this-wearos-swe2710s26.git

2. Open in Android Studio
3. Ensure Gradle is synced and proper JDK is installed
4. Connect your WearOS device via WIFI
5. Build and run the app
6. Grant permissions to utilize sensors

## Add your files
You can create or upload files using the Git command line
git add .
git commit -m "Commit message should be detailed"
git push origin <branch name>
### APK Installation (Physical Watch)

_Requirement: Laptop and watch must be on the exact same Wi-Fi network._

1.  Enable **Developer Options** and **ADB Debugging over Wi-Fi** on the watch.

2.  Connect to the watch via terminal: adb connect :

3.  Install the APK: adb install

4.  Look for the "Success" message, then launch the app from the watch's app drawer.


### APK Installation (Emulator)

_Requirement: Wear OS emulator running API 30._

1.  Start your emulated device in Android Studio.

2.  Simply drag and drop the .apk file directly onto the running watch screen.

3.  Open the app drawer and launch the application.

Unauthorized copying of the files in this repository is strictly prohibited.

5\. Known Faults & Troubleshooting
----------------------------------

### Emulator Troubleshooting

*   **Silent Failures:** If the app opens but displays no data, you must manually grant the Sensors permission in the emulator's Android OS settings.

*   **Network Drops:** If your host laptop goes to sleep or changes networks, the emulator's internal bridge may fail. Open the Device Manager in Android Studio and select **Cold Boot Now**.

6\. Team & License
------------------

### Development Team

*   **Cameron Delpage** | Developer | delpagec@msoe.edu

*   **Josiah Mathews** | Developer | mathewsj@msoe.edu

*   **Alena Her** | Developer | hera@msoe.edu

*   **Alexander Bujak** | Developer | bujaka@msoe.edu


### Support & Acknowledgements

For any issues, please contact a team member via email or open an issue in the repository. Special thanks to Hasker for technical guidance and to MSOE for providing the hardware required for this project.

## Licensing
Copyright (C) 2026 Watch This - All Rights Reserved. Unauthorized copying of the files in this repository is strictly prohibited.