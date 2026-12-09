package bt.device.tracker;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Environment;
import android.os.IBinder;
import android.os.PowerManager;
import android.preference.PreferenceManager;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import android.text.format.DateUtils;
import android.util.Log;
import android.widget.Toast;

public class StoreLoc extends Service {

    public static final String PREFS_NAME = "btVol";
    float MAX_ACC = 20; // worst acceptable location in meters
    long MAX_TIME = 10000; // gps listener timout time in milliseconds

    SharedPreferences preferences;
    private MyApplication application;
    private LocationManager locationManager;
    private boolean toasts = true;
    private boolean usePass = false;
    private boolean useNet = true;
    String a2dpDir = "";
    boolean local;
    String car;
    private static final String LOG_TAG = "Device_Tracker_StoreLoc";
    private DeviceDB DB; // database of device data stored in SQlite
    btDevice btdConn;
    Long dtime = null;
    Location l = null, lstore = null; // the most recent location
    Location l3 = null, l3store = null; // the most accurate location
    Location l4 = null, l4store = null; // the best location
    boolean gpsEnabled = false;
    int formatFlags;
    private NotificationManager mNotificationManager = null;
    private NotificationManagerCompat notificationManagerCompat = null;
    private static final String A2DP_STORLOC = "a2dp_storeloc_foreground";
    private static final int STORELOC_NOTIFICATION_ID = 3;
    NotificationChannel channel_fs;
    Notification not;
    NotificationCompat.Builder mCBuilder;
    int grabLocationCount = 0;
    private PowerManager.WakeLock wakeLock = null;
    private CountDownTimer timer = null;
    private boolean locSaved = false;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    @SuppressWarnings("MissingPermission")
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            Log.w(LOG_TAG, "StoreLoc received null intent");
            this.stopSelf();
            return START_NOT_STICKY;
        }

        try {
            preferences = PreferenceManager
                    .getDefaultSharedPreferences(application);
            toasts = preferences.getBoolean("toasts", true);
            usePass = preferences.getBoolean("usePassive", false);
            useNet = preferences.getBoolean("useNetwork", true);

            Long yyy = Long.valueOf(preferences.getString("gpsTime", "15000"));
            MAX_TIME = yyy;

            Float xxx = Float.valueOf(preferences.getString("gpsDistance", "10"));
            MAX_ACC = xxx;

            local = preferences.getBoolean("useLocalStorage", true);
            if (local) {
                a2dpDir = getFilesDir().toString();
            } else {
                File extDir = null;
                File[] externalDirs = androidx.core.content.ContextCompat.getExternalFilesDirs(this, null);
                for (int i = 1; i < externalDirs.length; i++) {
                    if (externalDirs[i] != null && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(externalDirs[i]))) {
                        extDir = externalDirs[i];
                        break;
                    }
                }
                if (extDir == null && Environment.isExternalStorageRemovable()
                        && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) {
                    extDir = getExternalFilesDir(null);
                }
                a2dpDir = (extDir != null ? extDir : getFilesDir()).toString();
            }
        } catch (NumberFormatException e) {
            MAX_ACC = 10;
            MAX_TIME = 15000;
            car = "My Device";
            Log.e(LOG_TAG, "prefs failed to load " + e.getMessage());
        }
        l = null;
        l3 = null;
        l4 = null;

        String device;
        try {
            device = intent.getStringExtra("device");
            if (device != null && DB != null) {
                btdConn = DB.getBTD(device);
                if (btdConn != null)
                    car = btdConn.getDesc2();
            }
        } catch (Exception e) {
            Log.i(LOG_TAG, "Location service device fetch failed: " + e.getMessage());
            e.printStackTrace();
        }
        if (car == null || car.isEmpty()) car = "My Device";

        Log.i(LOG_TAG, "Storing location for " + car);
        if (toasts) {
            Toast.makeText(application, getString(R.string.storing_location) + ": " + car, Toast.LENGTH_LONG).show();
        }

        locationManager = (LocationManager) this
                .getSystemService(Context.LOCATION_SERVICE);

        dtime = System.currentTimeMillis();

        if ((channel_fs == null)) {
            createNotificationChannel();
        }

        Intent notificationIntent = new Intent(this, main.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mCBuilder = new NotificationCompat.Builder(application, A2DP_STORLOC)
                    .setContentTitle(
                            getString(R.string.storing_location))
                    .setContentIntent(contentIntent)
                    .setSmallIcon(R.drawable.car2)
                    .setCategory(Notification.CATEGORY_SERVICE)
                    .setContentText(car)
                    .setProgress((int) MAX_TIME, 0, false)
                    .setSilent(true)
                    .setChannelId(A2DP_STORLOC);
            not = mCBuilder.build();
        } else {
            mCBuilder = new NotificationCompat.Builder(application, A2DP_STORLOC)
                    .setContentTitle(getString(R.string.storing_location))
                    .setContentIntent(contentIntent)
                    .setSmallIcon(R.drawable.car2)
                    .setContentText(car)
                    .setProgress((int) MAX_TIME, 0, false)
                    .setSilent(true);
            not = mCBuilder.build();
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.startForeground(STORELOC_NOTIFICATION_ID, not, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                this.startForeground(STORELOC_NOTIFICATION_ID, not);
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "startForeground error in StoreLoc onStartCommand: " + e.getMessage());
        }

        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                if (wakeLock == null) {
                    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "bt.device.tracker:StoreLocWakeLock");
                }
                if (!wakeLock.isHeld()) {
                    wakeLock.acquire(MAX_TIME + 5000);
                }
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "Error acquiring WakeLock: " + e.getMessage());
        }

        locSaved = false;
        grabLocationCount = 0;
        if (timer != null) {
            timer.cancel();
            timer = null;
        }

        grabGPS();
        registerListeners();

        if (MAX_TIME > 0 && !locSaved) {
            timer = new CountDownTimer(MAX_TIME, 2000) {
                public void onTick(long millisUntilFinished) {
                    int prog = (int) (MAX_TIME - millisUntilFinished);
                    try {
                        mCBuilder.setProgress((int) MAX_TIME, prog, false);
                        if (notificationManagerCompat != null) {
                            notificationManagerCompat.notify(STORELOC_NOTIFICATION_ID, mCBuilder.build());
                        }
                    } catch (Exception ignored) {}
                }

                public void onFinish() {
                    try {
                        mCBuilder.setProgress(0, 0, true);
                        if (notificationManagerCompat != null) {
                            notificationManagerCompat.notify(STORELOC_NOTIFICATION_ID, mCBuilder.build());
                        }
                    } catch (Exception ignored) {}
                    clearLoc();
                }
            };
            timer.start();
        } else if (!locSaved) {
            clearLoc();
        }

        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onCreate() {
        this.application = (MyApplication) this.getApplication();
        this.DB = new DeviceDB(application);
        formatFlags = DateUtils.FORMAT_ABBREV_ALL;
        formatFlags |= DateUtils.FORMAT_SHOW_DATE;
        formatFlags |= DateUtils.FORMAT_SHOW_TIME;
        formatFlags |= DateUtils.FORMAT_SHOW_YEAR;

        if ((channel_fs == null)) {
            createNotificationChannel();
        }

        Intent notificationIntent = new Intent(this, main.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mCBuilder = new NotificationCompat.Builder(application, A2DP_STORLOC)
                    .setContentTitle(
                            getString(R.string.storing_location))
                    .setContentIntent(contentIntent)
                    .setSmallIcon(R.drawable.car2)
                    .setCategory(Notification.CATEGORY_SERVICE)
                    .setContentText(car != null ? car : "")
                    .setProgress((int) MAX_TIME, 0, false)
                    .setSilent(true)
                    .setChannelId(A2DP_STORLOC);
            not = mCBuilder.build();
        } else {
            mCBuilder = new NotificationCompat.Builder(application, A2DP_STORLOC)
                    .setContentTitle(getString(R.string.storing_location))
                    .setContentIntent(contentIntent)
                    .setSmallIcon(R.drawable.car2)
                    .setContentText(car != null ? car : "")
                    .setProgress((int) MAX_TIME, 0, false)
                    .setSilent(true);
            not = mCBuilder.build();
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.startForeground(STORELOC_NOTIFICATION_ID, not, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                this.startForeground(STORELOC_NOTIFICATION_ID, not);
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "startForeground error in StoreLoc onCreate: " + e.getMessage());
        }
    }

    @Override
    public void onDestroy() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            try {
                wakeLock.release();
            } catch (Exception ignored) {}
        }
        if (this.DB != null && this.DB.getDb() != null && this.DB.getDb().isOpen()) {
            this.DB.getDb().close();
        }
        this.stopForeground(true);
        if (locationListener != null && locationManager != null) {
            try {
                if (ActivityCompat.checkSelfPermission(application, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    locationManager.removeUpdates(locationListener);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        super.onDestroy();
    }

    void grabGPS() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        List<String> providers = Objects.requireNonNull(lm).getProviders(true);

        long deltat = 9999999;
        long olddt = 9999999;
        float oldacc = 99999999;
        float bestacc = 99999999;
        Location l2 = null;

        if (l4 != null)
            if (l4.hasAccuracy()) {
                bestacc = l4.getAccuracy();
                if (l4store == null) l4store = l4;
            }
        if (l3 != null)
            if (l3.hasAccuracy()) {
                oldacc = l3.getAccuracy();
                if (l3store == null) l3store = l3;
            }
        if (l != null) {
            olddt = System.currentTimeMillis() - l.getTime();
            if (lstore == null) lstore = l;
        }
        try {
            if (!providers.isEmpty()) {
                for (int i = providers.size() - 1; i >= 0; i--) {
                    if (ActivityCompat.checkSelfPermission(application, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        return;
                    }
                    l2 = lm.getLastKnownLocation(providers.get(i));

                    if (l2 != null) {
                        if (l2.hasAccuracy()) {
                            float acc = l2.getAccuracy();
                            if (acc < oldacc) {
                                l3 = l2;
                                l3store = l3;
                                oldacc = acc;
                            }
                            if ((acc < bestacc)
                                    && (l2.getTime() > (dtime - MAX_TIME))) {
                                l4 = l2;
                                l4store = l4;
                                bestacc = acc;
                            }
                        }
                        olddt = deltat;
                        deltat = System.currentTimeMillis() - l2.getTime();
                        if (deltat < olddt) {
                            l = l2;
                            lstore = l;
                        }
                    }
                }
            } else {
                Log.i(LOG_TAG, "No location data available");
                return;
            }

            if (locationListener != null && l4 != null) {
                float x = l4.getAccuracy();
                if (x < MAX_ACC
                        && x > 0
                        && (System.currentTimeMillis() - l4.getTime()) < MAX_TIME)
                    clearLoc();
            }
        } catch (Exception e1) {
            return;
        }

        DecimalFormat df = new DecimalFormat("#.#");
        String locTime = "";
        if (l4 != null) {
            l4store = l4;
            locTime = DateUtils.formatDateTime(application, l4.getTime(), formatFlags);
            String urlStr;
            try {
                urlStr = URLEncoder.encode(
                        l4.getLatitude() + "," + l4.getLongitude() + "(" + car
                                + " " + locTime + " acc="
                                + df.format(l4.getAccuracy()) + ")", "UTF-8");
            } catch (UnsupportedEncodingException e1) {
                urlStr = "";
                e1.printStackTrace();
            }
            try {
                FileOutputStream fos = openFileOutput("My_Last_Location", Context.MODE_PRIVATE);
                String temp = "https://maps.google.com/maps?q=" + urlStr;
                fos.write(temp.getBytes());
                fos.close();
                grabLocationCount++;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (l3 != null) {
            l3store = l3;
            locTime = DateUtils.formatDateTime(application, l3.getTime(), formatFlags);
            String urlStr;
            try {
                urlStr = URLEncoder.encode(
                        l3.getLatitude() + "," + l3.getLongitude() + "(" + car
                                + " " + locTime + " acc="
                                + df.format(l3.getAccuracy()) + ")", "UTF-8");
            } catch (UnsupportedEncodingException e1) {
                urlStr = (l3.getLatitude() + ","
                        + l3.getLongitude() + "(" + car + " " + locTime
                        + " acc=" + df.format(l3.getAccuracy()) + ")");
                e1.printStackTrace();
            }
            try {
                FileOutputStream fos = openFileOutput("My_Last_Location2", Context.MODE_PRIVATE);
                String temp = "https://maps.google.com/maps?q=" + urlStr;
                fos.write(temp.getBytes());
                fos.close();
                grabLocationCount++;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    LocationListener locationListener = new LocationListener() {
        public void onLocationChanged(Location location) {
            if (location != null) {
                l = location;
                lstore = location;
                if (l3 == null || (location.hasAccuracy() && location.getAccuracy() <= l3.getAccuracy())) {
                    l3 = location;
                    l3store = location;
                }
                if (l4 == null || (location.hasAccuracy() && location.getAccuracy() <= l4.getAccuracy())) {
                    l4 = location;
                    l4store = location;
                }
            }
            grabGPS();
        }

        public void onProviderEnabled(String provider) {}
        public void onProviderDisabled(String provider) {}
        public void onStatusChanged(String provider, int status, Bundle extras) {}
    };

    private void clearLoc() {
        if (locSaved) return;
        locSaved = true;

        if (timer != null) {
            timer.cancel();
            timer = null;
        }

        if (wakeLock != null && wakeLock.isHeld()) {
            try {
                wakeLock.release();
            } catch (Exception ignored) {}
        }

        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception e) {
                Log.e(LOG_TAG, "Error removing location updates: " + e.getMessage());
            }
        }

        grabGPS();

        if (l4store == null) {
            if (l3store != null) {
                l4store = l3store;
            } else if (lstore != null) {
                l4store = lstore;
            }
        }

        DecimalFormat df = new DecimalFormat("#.#");
        String locTime = "";
        try {
            File exportDir = new File(a2dpDir);
            if (!exportDir.exists()) {
                exportDir.mkdirs();
            }
            File file = new File(exportDir, car.replaceAll(" ", "_") + ".html");
            String temp = null;

            if (l4store != null) {
                locTime = DateUtils.formatDateTime(application, l4store.getTime(), formatFlags);
                String urlStr;
                try {
                    urlStr = URLEncoder.encode(
                            l4store.getLatitude() + "," + l4store.getLongitude()
                                    + "(" + car + " " + locTime + " acc="
                                    + df.format(l4store.getAccuracy()) + ")", "UTF-8");
                } catch (Exception e) {
                    urlStr = (l4store.getLatitude() + ","
                            + l4store.getLongitude() + "(" + car + " " + locTime
                            + " acc=" + df.format(l4store.getAccuracy()) + ")");
                    e.printStackTrace();
                }

                temp = "<hr /><bold><a href=\"https://maps.google.com/maps?q="
                        + urlStr + "\">" + car + "</a></bold> Best Location<br>Time: "
                        + locTime + "<br>Location type: " + l4store.getProvider()
                        + "<br>Accuracy: " + l4store.getAccuracy() + " meters<br>Elevation: "
                        + l4store.getAltitude() + " meters<br>Lattitude: "
                        + l4store.getLatitude() + "<br>Longitude: " + l4store.getLongitude();
            } else {
                locTime = DateUtils.formatDateTime(application, dtime, formatFlags);
                temp = "<hr />No Best Location Captured " + locTime + "<br>";
            }

            if (l3store != null) {
                locTime = DateUtils.formatDateTime(application, l3store.getTime(), formatFlags);
                String urlStr;
                try {
                    urlStr = URLEncoder.encode(
                            l3store.getLatitude() + "," + l3store.getLongitude()
                                    + "(" + car + " " + locTime + " acc="
                                    + df.format(l3store.getAccuracy()) + ")", "UTF-8");
                } catch (Exception e) {
                    urlStr = (l3store.getLatitude() + ","
                            + l3store.getLongitude() + "(" + car + " " + locTime
                            + " acc=" + df.format(l3store.getAccuracy()) + ")");
                    e.printStackTrace();
                }

                temp += "<hr /><bold><a href=\"https://maps.google.com/maps?q="
                        + urlStr + "\">" + car + "</a></bold> Most Accurate Location<br>Time: "
                        + locTime + "<br>Location type: " + l3store.getProvider()
                        + "<br>Accuracy: " + l3store.getAccuracy() + " meters<br>Elevation: "
                        + l3store.getAltitude() + " meters<br>Lattitude: "
                        + l3store.getLatitude() + "<br>Longitude: " + l3store.getLongitude();
            } else {
                locTime = DateUtils.formatDateTime(application, dtime, formatFlags);
                temp += "<hr />No Most Accurate Location Captured " + locTime + "<br>";
            }

            if (lstore != null) {
                locTime = DateUtils.formatDateTime(application, lstore.getTime(), formatFlags);
                String urlStr;
                try {
                    urlStr = URLEncoder.encode(
                            lstore.getLatitude() + "," + lstore.getLongitude() + "("
                                    + car + " " + locTime + " acc="
                                    + df.format(lstore.getAccuracy()) + ")", "UTF-8");
                } catch (Exception e) {
                    urlStr = (lstore.getLatitude() + ","
                            + lstore.getLongitude() + "(" + car + " " + locTime
                            + accStr(lstore) + ")");
                    e.printStackTrace();
                }

                temp += "<hr /><bold><a href=\"https://maps.google.com/maps?q="
                        + urlStr + "\">" + car + "</a></bold> Most Recent Location<br>Time: "
                        + locTime + "<br>Location type: " + lstore.getProvider()
                        + "<br>Accuracy: " + lstore.getAccuracy() + " meters<br>Elevation: "
                        + lstore.getAltitude() + " meters<br>Lattitude: "
                        + lstore.getLatitude() + "<br>Longitude: " + lstore.getLongitude();
            } else {
                locTime = DateUtils.formatDateTime(application, dtime, formatFlags);
                temp += "<hr />No Most Recent Location Captured " + locTime + "<br>";
            }

            if (!gpsEnabled)
                temp += "<br>GPS was not enabled";

            boolean written = false;
            if (!local) {
                try {
                    FileOutputStream fos = new FileOutputStream(file);
                    fos.write(temp.getBytes());
                    fos.close();
                    written = true;
                } catch (Exception e) {
                    Log.w(LOG_TAG, "External storage write failed: " + e.getMessage());
                }
            }

            if (!written) {
                try {
                    FileOutputStream fos = openFileOutput(file.getName(), Context.MODE_PRIVATE);
                    fos.write(temp.getBytes());
                    fos.close();
                } catch (Exception e) {
                    Log.e(LOG_TAG, "Internal storage write failed: " + e.getMessage());
                }
            }

            if (toasts) {
                Toast.makeText(application, "Location saved for " + car, Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(LOG_TAG, "Error saving location file: " + e.getMessage());
        }

        if (grabLocationCount < 1) {
            Location mlocation = l;
            if (l3 != null && l3.hasAccuracy()) mlocation = l3;
            if (l4 != null && l4.hasAccuracy()) mlocation = l4;

            if (mlocation != null) {
                locTime = DateUtils.formatDateTime(application, mlocation.getTime(), formatFlags);
                String accStr = mlocation.hasAccuracy() ? (" acc=" + df.format(mlocation.getAccuracy())) : "";
                String urlStr;
                try {
                    urlStr = URLEncoder.encode(
                            mlocation.getLatitude() + "," + mlocation.getLongitude() + "(" + car
                                    + " " + locTime + accStr + ")", "UTF-8");
                } catch (Exception e1) {
                    urlStr = (mlocation.getLatitude() + ","
                            + mlocation.getLongitude() + "(" + car + " " + locTime
                            + accStr + ")");
                    e1.printStackTrace();
                }
                try {
                    FileOutputStream fos = openFileOutput("My_Last_Location", Context.MODE_PRIVATE);
                    String temp = "https://maps.google.com/maps?q=" + urlStr;
                    fos.write(temp.getBytes());
                    fos.close();
                    grabLocationCount++;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        l = null;
        l3 = null;
        l4 = null;
        btdConn = null;

        if (notificationManagerCompat != null) {
            notificationManagerCompat.cancel(STORELOC_NOTIFICATION_ID);
        }

        final String done = "bt.device.tracker.service.NOTIFY";
        Intent i = new Intent();
        i.setAction(done);
        application.sendBroadcast(i);

        Log.i(LOG_TAG, "Location capture done");
        this.stopForeground(true);
        this.stopSelf();
    }

    private String accStr(Location loc) {
        return loc != null && loc.hasAccuracy() ? " acc=" + loc.getAccuracy() : "";
    }

    private void registerListeners() {
        boolean hasFine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!hasFine && !hasCoarse) {
            Log.e(LOG_TAG, "No location permissions granted for StoreLoc service");
            return;
        }

        try {
            if (hasFine && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 0, 0, locationListener);
                gpsEnabled = true;
            } else {
                gpsEnabled = false;
            }

            if (useNet && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 0, 0, locationListener);
            }

            if (usePass && hasFine && locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.PASSIVE_PROVIDER, 0, 0, locationListener);
            } else {
                usePass = false;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    if (locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                                LocationManager.FUSED_PROVIDER, 0, 0, locationListener);
                    }
                } catch (Exception ignored) {}
            }
        } catch (SecurityException se) {
            Log.e(LOG_TAG, "SecurityException registering location listeners: " + se.getMessage());
        }
    }

    private void createNotificationChannel() {
        mNotificationManager = getSystemService(NotificationManager.class);
        notificationManagerCompat = NotificationManagerCompat.from(application);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence cname = getString(R.string.storeloc_channel_name);
            String desc = getString(R.string.storeloc_channel_desc);
            int importance2 = NotificationManager.IMPORTANCE_LOW;
            channel_fs = new NotificationChannel(A2DP_STORLOC, cname, importance2);
            channel_fs.setDescription(desc);
            mNotificationManager.createNotificationChannel(channel_fs);
        }
    }
}
