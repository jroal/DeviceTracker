package bt.device.tracker;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.preference.PreferenceManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

public class Starter extends BroadcastReceiver {
    private static final String LOG_TAG = "Device_Tracker_Starter";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (!preferences.getBoolean("bootstart", true)) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            Log.w(LOG_TAG, "Skipping auto-start: BLUETOOTH_CONNECT permission not granted");
            return;
        }

        Intent serviceIntent = new Intent(context, service.class);
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                context.startService(serviceIntent);
            } else {
                context.startForegroundService(serviceIntent);
            }
            Log.i(LOG_TAG, "Started service from " + action);
        } catch (Exception e) {
            Log.e(LOG_TAG, "Failed to start service from " + action + ": " + e.getMessage());
        }
    }
}
