# Device Tracker — User Manual

## 1. Overview
**Device Tracker** is a lightweight, open-source Android utility that automatically records the GPS location where your paired Bluetooth devices disconnect from your phone. Whether you want to remember where you parked your car, dropped your motorcycle intercom, or left a pair of headphones, Device Tracker logs the coordinates locally so you can pull up the spot in a maps app with one tap.

* **Privacy-First:** No ads, no analytics, and no cloud uploads. All device lists and location logs remain stored strictly in a local file on your Android device.
* **Lightweight & Focused:** Derived from the Bluetooth location-capture engine of [A2DP Volume](https://github.com/jroal/a2dpvolume), Device Tracker focuses solely on disconnect location tracking.

---

## 2. How It Works
Device Tracker does **not** pair Bluetooth devices itself; it monitors devices that are already paired in Android Settings.

1. Pair and connect a Bluetooth device (e.g., car stereo, helmet headset, speaker, smartwatch) as you normally would.
2. When that device **disconnects** from your phone, Device Tracker detects the disconnect event in the background.
3. The app triggers the phone's location/GPS listener to capture the most accurate available coordinates.
4. Once an accurate fix is obtained—or a timeout is reached to preserve battery—Device Tracker stops the GPS listener and saves the timestamped location to a local file on your device.

---

## 3. Initial Setup

### Step 1: Pair Your Bluetooth Devices
If you haven't already paired your devices:
1. Open Android **Settings** > **Connected devices** (or **Bluetooth**).
2. Pair and connect each device you want to track.

### Step 2: Grant Required Permissions
When you first launch Device Tracker, grant the prompted runtime permissions so background tracking works reliably:
* **Bluetooth / Nearby Devices:** Required to detect paired devices and listen for connect/disconnect events.
* **Location (Allow all the time):** Required so Device Tracker can capture GPS coordinates when a device disconnects while your phone is locked or in your pocket.
* **Notifications (Android 13+):** Recommended so you can see when the background monitoring service is active or when a location is captured.

### Step 3: Load & Select Devices
1. Ensure Bluetooth is turned **ON** on your phone.
2. Open **Device Tracker** and tap **Load Devices** (or refresh your paired list).
3. Your phone's paired Bluetooth devices will appear in the main list.
4. Tap a device in the list to configure its tracking options or rename it with a friendlier label.

---

## 4. Viewing Saved Locations & Opening Maps
After a tracked device has connected and then disconnected:
1. Open **Device Tracker**.
2. Tap the device in the list.
3. The app displays the stored location details (coordinates and timestamp captured at disconnect) read from the local file.
4. Tap the **Maps link** to open the saved pin directly in Google Maps or any installed app that handles `geo:` / map links.

> **Note:** If you were already connected to a Bluetooth device when you first installed or configured Device Tracker, you will need to disconnect and reconnect it once before the next disconnect triggers location capture.

---

## 5. Battery & Accuracy Behavior
To avoid draining your battery, Device Tracker uses a bounded GPS capture approach:
* The GPS listener turns **ON** only when a tracked Bluetooth disconnect occurs.
* As soon as a location fix meets the accuracy target—or when the timeout period expires—the listener shuts **OFF** automatically.
* If **Location** is turned off or background location permission is denied, the app can still detect disconnects but may fail to capture coordinates or fall back to a less accurate last-known location.

---

## 6. Troubleshooting

| Issue | What to Check |
| :--- | :--- |
| **Device does not appear in list** | Confirm Bluetooth is ON and the device is paired in Android **Settings** > **Bluetooth**, then reload the list in Device Tracker. |
| **Location is not saved on disconnect** | Verify Location permission is set to **Allow all the time** and that Android battery optimization isn't stopping the background service (set App battery usage to **Unrestricted**). |
| **Inaccurate location saved** | Moving indoors or into an underground garage immediately after disconnect can weaken GPS signal. Wait a few extra seconds near the vehicle before turning off Bluetooth if precision matters. |
| **Map link does not open** | Ensure Google Maps or another app registered for `geo:` / map links is installed and enabled on your device. |

---

## 7. Data & Privacy Summary
* **Storage:** All captured location records are saved locally on the device.
* **Network:** No location data is transmitted to any external server by Device Tracker.
* **Source Code:** Open-source at [https://github.com/jroal/DeviceTracker](https://github.com/jroal/DeviceTracker).
* 
