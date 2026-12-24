# DeviceTracker

# Device Tracker

A lightweight, privacy-focused Android utility that automatically records the GPS location when your paired Bluetooth devices disconnect from your phone.

Designed for simplicity—whether you want to remember where you parked your car, dropped a helmet intercom, or left a pair of headphones—Device Tracker saves disconnect coordinates locally so you can pull up the spot in a maps app with one tap.

> **Documentation:** For step-by-step setup instructions, permissions guidance, and troubleshooting, see the [User Manual](USER_MANUAL.md).

---

## Features

* **Automatic Disconnect Logging:** Monitors paired Bluetooth devices in the background and detects when they disconnect.
* **Bounded GPS Capture:** Turns on the location listener only on disconnect, captures an accurate fix, and stops automatically (or on timeout) to preserve battery.
* **Local-Only Storage:** Device lists and captured locations are stored in a local file on your Android device—no cloud accounts, no analytics, and no ads.
* **One-Tap Maps Links:** Tap any device in the list to view its stored location data and open the coordinates directly in Google Maps or any app that handles `geo:` links.

---

## Quick Start

1. Pair your Bluetooth device(s) in Android **Settings** > **Connected devices** / **Bluetooth**.
2. Install and open **Device Tracker**.
3. Grant the required **Bluetooth / Nearby Devices** and **Location (Allow all the time)** permissions (plus **Notifications** on Android 13+ if prompted).
4. Load your paired devices and select the ones you want to track.
5. After a tracked device connects and disconnects, tap it in the list to view its last saved location and open it in Maps.

For full details, see the [User Manual](USER_MANUAL.md).

---

## Privacy

Device Tracker is free, open-source, contains no ads, and collects no telemetry or personal data. All captured location records stay strictly on your device.

---

## Background

Device Tracker is built using components from [A2DP Volume](https://github.com/jroal/a2dpvolume), distilled down to focus purely on Bluetooth disconnect location tracking without media volume controls, text-to-speech readers, or app-launching automation.

---

## Issues & Contributions

If you run into a bug or want to suggest an improvement, please open an issue in the [Issues](https://github.com/jroal/DeviceTracker/issues) tab of this repository.
