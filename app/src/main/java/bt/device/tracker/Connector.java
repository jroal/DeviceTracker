package bt.device.tracker;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import android.util.Log;
import android.widget.Toast;

public class Connector extends Service {

    public static Context application;
    private static final String A2DP_FOREGROUND = "a2dp_foreground";
    NotificationChannel channel_f;
    private String PREFS = "bt.device.tracker.ConnectWidget";
    private static final String PREF_PREFIX_KEY = "appwidget_";
    private static String LOG_TAG = "Connector";
    private String dname;
    private String bt_mac;
    private NotificationManager mNotificationManager = null;
    private NotificationManagerCompat notificationManagerCompat = null;
    int w_id;

    @Override
    public void onDestroy() {
        done();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Bundle extras = intent.getExtras();
        application = getApplicationContext();

        if (extras != null) {
            w_id = extras.getInt(PREF_PREFIX_KEY + "ID", 0);
            Log.i(LOG_TAG, "Starting " + w_id);
        } else {
            Toast.makeText(application, "Oops", Toast.LENGTH_LONG).show();
            done();
        }

        SharedPreferences preferences = getSharedPreferences(PREFS, 0);
        bt_mac = preferences.getString(String.valueOf(PREF_PREFIX_KEY + w_id), "");
        dname = preferences.getString(PREF_PREFIX_KEY + w_id + "_name", "oops");

        createNotificationChannel();
        Notification not = new NotificationCompat.Builder(application, A2DP_FOREGROUND)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Connecting to " + dname)
                .setSmallIcon(R.drawable.car2)
                .setChannelId(A2DP_FOREGROUND)
                .build();
        try {
            startForeground(2, not);
        } catch (Exception e) {
            Log.e(LOG_TAG, "startForeground error: " + e.getMessage());
        }

        done();
        return START_NOT_STICKY;
    }

    private void createNotificationChannel() {
        mNotificationManager = getSystemService(NotificationManager.class);
        notificationManagerCompat = NotificationManagerCompat.from(application);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = getString(R.string.foreground_channel_name);
            String desc = getString(R.string.foreground_channel_description);
            int importance = NotificationManager.IMPORTANCE_LOW;
            channel_f = new NotificationChannel(A2DP_FOREGROUND, name, importance);
            channel_f.setDescription(desc);
            mNotificationManager.createNotificationChannel(channel_f);
        }
    }

    private void done() {
        stopForeground(true);
        stopSelf();
    }
}
