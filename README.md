# 🚗 SmartRoad - Real-time Road Hazard Reporting & Management System

SmartRoad is a full-stack solution designed to empower citizens to report road hazards (potholes, floods, accidents, fallen trees, broken road signs, malfunctioning traffic lights, and roadblocks) directly from their mobile devices, while providing road authorities with a powerful web dashboard to track, geolocate, investigate, and resolve issues.

---

## 🏗️ Repository Architecture

The repository is structured into distinct application components:

```
SmartRoad/
├── mobile-app/         # Android Native App (Java, Material Design 3, Google Maps SDK)
├── admin-web/          # Admin Web Dashboard (React.js, Vite, Light Theme)
├── backend/            # Express.js REST API Server (Node.js, JWT, Multer)
├── db/                 # Database initialization schema (init.sql)
├── docker-compose.yml  # Docker environment setup for PostgreSQL
└── README.md           # Project Documentation
```

---

## ✨ Features

### 📱 Mobile App (`mobile-app`)
- **User Authentication**: Login & Registration with JWT token storage.
- **Interactive Hazard Map**: Real-time Google Maps interface with custom markers for hazard types.
- **Hazard Reporting**: Submit hazard reports with photo evidence, GPS coordinates, description, and hazard type.
- **Nearby Hazards Feed**: List view of reported hazards sorted by proximity.
- **User Profile & History**: View personal report history and account details.

### 💻 Admin Web Dashboard (`admin-web`)
- **Executive Analytics**: Statistics cards summarizing Total, New, Investigating, and Resolved hazards.
- **Report Management Table**: Filter hazards by status or type, search descriptions, and view reverse-geocoded road names.
- **Reverse Geocoding**: Automatically resolves GPS coordinates to detailed road and place names (e.g. `📍 Lebuh AMJ, Jasin District, Malacca`).
- **Interactive Google Maps Link**: Direct links to open report coordinates in Google Maps.
- **Status Management**: Update hazard statuses (`New` ➔ `Investigating` ➔ `Resolved`).
- **Photo Evidence Viewer**: Crisp modal viewer for hazard evidence photos.

### ⚙️ Backend API (`backend`)
- **RESTful API**: Node.js + Express.js backend.
- **PostgreSQL Database**: Relational schema with foreign keys, status audit logs, and `ON DELETE CASCADE`.
- **Automatic Reverse Geocoding**: Serves exact road/place names directly from OpenStreetMap data.
- **Static Photo Serving**: Express static middleware for serving uploaded photo evidence.

---

## 🛠️ Tech Stack & Technologies

| Layer | Technologies |
| :--- | :--- |
| **Mobile App** | Android SDK (Java), Retrofit 2, OkHttp 3, Google Maps SDK, ViewBinding, Material 3 |
| **Admin Web** | React.js, Vite, Vanilla CSS Design System, Lucide Icons |
| **Backend API** | Node.js, Express.js, JWT, Multer, Express Validator |
| **Database** | PostgreSQL 15, Docker Compose |

---

## 🚀 Getting Started & Setup Guide

### 1. 🗄️ Database Setup (Docker)
Start the PostgreSQL container:
```bash
docker-compose up -d
```
The database will be initialized automatically using `db/init.sql`.

---

### 2. ⚡ Backend Server Setup
Navigate to the `backend` directory and start the Node.js server:
```bash
cd backend
npm install
node app.js
```
The backend API will run on `http://localhost:3000`.

---

### 3. 🌐 Admin Web Dashboard Setup
Navigate to the `admin-web` directory and start the Vite dev server:
```bash
cd admin-web
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.

---

### 4. 📱 Mobile App Setup
1. Open the `mobile-app` directory in **Android Studio**.
2. Create `local.properties` in `mobile-app/` with your SDK location and Google Maps API key:
   ```properties
   sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk
   MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
   ```
3. Sync Gradle and run on an Android Emulator or physical device.

---

## 🔑 Default Admin Credentials

| Role | Username | Password |
| :--- | :--- | :--- |
| **System Admin** | `admin` | `admin123` |

---

## 📡 Key API Endpoints

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :---: |
| `POST` | `/api/auth/login` | Authenticate user & get JWT token | ❌ |
| `POST` | `/api/auth/register` | Register a new user account | ❌ |
| `GET` | `/api/hazards` | Retrieve all hazard reports (supports filters) | ✅ |
| `POST` | `/api/hazards` | Submit a new hazard report (with photo) | ✅ |
| `GET` | `/api/hazards/:id` | Get details for a specific hazard report | ✅ |
| `PATCH` | `/api/hazards/:id/status` | Update hazard status (`new`, `investigating`, `resolved`) | ✅ |
| `DELETE` | `/api/hazards/:id` | Delete a hazard report | ✅ |
| `GET` | `/api/admin/stats` | Retrieve system analytics & statistics | ✅ |

---

## 📄 License
This project is developed for educational and demonstration purposes. All rights reserved.
