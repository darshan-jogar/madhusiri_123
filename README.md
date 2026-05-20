# 🐝 Madhu Siri – Smart Beekeeping Alert App

## 📌 Project Overview
Madhu Siri is an Android application designed to support beekeepers by providing pesticide spraying alerts, hive health tracking, educational tips, and nearby location awareness through maps.

The main objective of the application is to help protect bee colonies from harmful pesticide exposure while improving beekeeping management and awareness.

---

# ✨ Features

## 🔔 Pesticide Spray Alerts
- Receive notifications about nearby pesticide spraying activities.
- Helps beekeepers take preventive actions to protect bee colonies.
- Firebase Cloud Messaging (FCM) integration for real-time alerts.

## 🐝 Hive Health Monitoring
- Record and track hive health details.
- Store observations such as:
  - Hive condition
  - Bee activity
  - Disease symptoms
  - Honey production notes

## 🗺️ Google Maps Integration
- View map locations related to spraying alerts.
- Supports location-based awareness for nearby agricultural activities.

## 📚 Beekeeping Tips
- Educational tips and best practices for beekeeping.
- Useful for beginners and experienced beekeepers.

## 🔐 User Authentication
- Firebase Authentication support.
- Secure login and registration functionality.

## ☁️ Firebase Integration
- Firebase Authentication
- Firebase Firestore Database
- Firebase Cloud Messaging

---

# 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Kotlin | Android App Development |
| Android SDK | Mobile Application Framework |
| Firebase Authentication | User Login & Registration |
| Firebase Firestore | Cloud Database |
| Firebase Cloud Messaging | Push Notifications |
| Google Maps API | Map and Location Services |
| RecyclerView | Dynamic Lists |
| Material Design | UI Components |

---

# 📂 Project Structure

```plaintext
MadhuSiri/
│
├── app/
│   ├── src/main/java/com/madhusiri/app/
│   │   ├── data/
│   │   ├── repository/
│   │   ├── services/
│   │   ├── ui/
│   │   │   ├── alerts/
│   │   │   ├── health/
│   │   │   ├── home/
│   │   │   ├── map/
│   │   │   └── tips/
│   │   └── MadhuSiriApp.kt
│   │
│   ├── res/
│   └── AndroidManifest.xml
│
├── build.gradle
├── settings.gradle
└── README.md
```

---

# 📱 Screens Included

- Splash Screen
- Login/Register Screen
- Home Dashboard
- Alerts Screen
- Health Monitoring Screen
- Maps Screen
- Tips & Guidance Screen

---

# ⚙️ Installation Steps

## 1️⃣ Clone the Repository

```bash
git clone https://github.com/your-username/madhusiri.git
```

## 2️⃣ Open in Android Studio
- Open Android Studio
- Select **Open Existing Project**
- Choose the project folder

## 3️⃣ Configure Firebase
1. Create a Firebase project.
2. Add Android app package name.
3. Download `google-services.json`.
4. Place it inside:

```plaintext
app/google-services.json
```

## 4️⃣ Add Google Maps API Key
Open:

```plaintext
local.properties
```

Add:

```properties
MAPS_API_KEY=YOUR_API_KEY
```

## 5️⃣ Sync Gradle
- Click **Sync Project with Gradle Files**

## 6️⃣ Run the App
- Connect Android device/emulator
- Click **Run ▶**

---

# 🔑 Permissions Used

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
```

---

# 📦 Dependencies

Main libraries used in the project:

```gradle
implementation 'com.google.firebase:firebase-auth'
implementation 'com.google.firebase:firebase-firestore'
implementation 'com.google.firebase:firebase-messaging'
implementation 'com.google.android.gms:play-services-maps'
implementation 'androidx.recyclerview:recyclerview'
```

---

# 🚀 Future Enhancements

- AI-based pesticide risk prediction
- Weather forecasting integration
- Hive analytics dashboard
- Multi-language support including Kannada
- Farmer-to-beekeeper communication system
- Offline data storage support

---

# 🎯 Objective of the Project

The project aims to:
- Protect bee populations from pesticide exposure.
- Improve communication between farmers and beekeepers.
- Increase awareness about sustainable agriculture.
- Help beekeepers monitor and manage hive health effectively.

---

# 👨‍💻 Developed Using

- Android Studio
- Kotlin
- Firebase
- Google Maps API

---

# 📜 License

This project is developed for educational and academic purposes.

---

# 🙌 Acknowledgement

Special thanks to:
- Android Developers Documentation
- Firebase Documentation
- Google Maps Platform
- Open-source Android community

---

# 👤 Project Owner

**Owner Name:** Darshan Jogar

**College/Organization:** Bapuji institute of engineering and technology Davanagere

**Department:** Computer science and Engineering

**Project Guide/Mentor:** Jyothi mam

**Email:** darshujogar@gamail.com

**GitHub:** https://github.com/darshan-jogar

**LinkedIn:** https://www.linkedin.com/in/darshan-jogar-00a245257

---
# 📌 Additional Information

## Project Version
v6

## Release Date
13-05-2026

## Minimum Android Version
Android 7.0 (Nougat)

## Target Android Version
Android 14

## Firebase Project ID
madhusiri-app

## Repository Link
https://github.com/darshan-jogar/madhusiri.git

---

# 📝 Project Status

Current Status: completed

---

# 📧 Contact

Project Name: **Madhu Siri**

For queries or improvements, feel free to contribute or contact the project developer.

