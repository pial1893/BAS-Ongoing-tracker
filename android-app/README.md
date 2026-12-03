# BAS WIP Tracker — Free Android App

Native Kotlin + Jetpack Compose Android app connected to your **Google Sheet (`ALL Project Raw`)** via **Google Apps Script** (100% free, zero servers or paid tiers).

## Features
- **Dashboard:** Live KPIs (Total PO, Billed, Remaining, Avg WIP %), Status Exposure, Category Mix, Engineering Workload, Sales Pipeline, and **BDT / Lakh / Cr** unit toggle.
- **Projects & Field Updates:** Search, filter by Status / Category / Project Incharge / Sales Person, and tap **Update** on any project to change `Current Status`, `Work in Progress %`, and `Remarks` directly back to the Google Sheet.
- **Offline Cache:** Caches the last synced data locally so the app opens instantly even on weak site internet.

---

## Step 1: Deploy the Free Google Apps Script Backend
1. Open your Google Sheet → **Extensions → Apps Script**.
2. Paste `../WIP Dashboard Code.gs` into `Code.gs`.
3. Create an HTML file named `Index` and paste `../WIP Dashboard Index.html`.
4. Click **Deploy → New deployment → Web app**:
   - **Execute as:** `Me`
   - **Who has access:** `Anyone` *(required so the Android app can call the JSON API without browser cookies; you can optionally set `CONFIG.EDIT_PIN` in `Code.gs` for write protection)*.
5. Copy the **Web App URL** (`https://script.google.com/macros/s/.../exec`).

## Step 2: Build the `.apk` for Free on GitHub Actions (No SDK Needed on PC)
1. Create a free repository on GitHub (public or private).
2. Upload/push the **contents of this `android-app` folder** to the `main` branch (make sure `.github/workflows/build-apk.yml` is at the root of the repo).
3. Go to the **Actions** tab on GitHub → wait ~2–3 minutes for **Build Android Debug APK** to finish.
4. Download **`BAS-WIP-Tracker-APK`** (`app-debug.apk`), transfer it to your Android phone, and install it.

## Step 3: Connect the App
1. Open **BAS WIP Tracker** on your phone → go to **Settings**.
2. Paste your **Apps Script Web App URL** (and Edit PIN if you set one) → tap **Save & Sync Now**.
