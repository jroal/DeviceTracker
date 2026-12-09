package bt.device.tracker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.preference.PreferenceManager;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import android.util.Log;
import android.widget.Toast;

public class service extends Service {

    private static final String A2DP_BACKGROUND = "a2dp_background";
    private static final String A2DP_FOREGROUND = "a2dp_foreground";
    private static final String ACTION_RELOAD_LIST = "bt.device.tracker.main.RELOAD_LIST";
    NotificationChannel channel_b, channel_f;
    private static final String LOG_TAG = "Device_Tracker_Service";
    private MyApplication application;
    private DeviceDB DB;
    public static Integer connects = 0;
    public static boolean run = false;
    private static String notify_pref = "always";
    public static btDevice[] btdConn = new btDevice[20];
    private static final List<btDevice> connectedDevices = new ArrayList<>();
    private boolean toasts = true;
    private SharedPreferences preferences;
    private NotificationManager mNotificationManager = null;
    Notification not = null;

    public static synchronized boolean isConnected(String mac) {
        if (!run || mac == null) return false;
        for (btDevice device : connectedDevices) {
            if (mac.equalsIgnoreCase(device.getMac())) {
                return true;
            }
        }
        return false;
    }

    private static synchronized boolean addConnectedDevice(btDevice btd) {
        if (btd == null || btd.getMac() == null) return false;
        for (btDevice existing : connectedDevices) {
            if (btd.getMac().equalsIgnoreCase(existing.getMac())) {
                return false;
            }
        }
        if (connectedDevices.size() < btdConn.length - 1) {
            connectedDevices.add(btd);
            syncConnectedArray();
            return true;
        }
        return false;
    }

    private static synchronized void removeConnectedDevice(String mac) {
        if (mac == null) return;
        for (int i = 0; i < connectedDevices.size(); i++) {
            if (mac.equalsIgnoreCase(connectedDevices.get(i).getMac())) {
                connectedDevices.remove(i);
                syncConnectedArray();
                return;
            }
        }
    }

    private static synchronized void clearConnectedDevices() {
        connectedDevices.clear();
        syncConnectedArray();
    }

    private static synchronized void syncConnectedArray() {
        Arrays.fill(btdConn, null);
        connects = connectedDevices.size();
        for (int i = 0; i < connectedDevices.size() && (i + 1) < btdConn.length; i++) {
            btdConn[i + 1] = connectedDevices.get(i);
        }
    }

    private static synchronized List<btDevice> getConnectedSnapshot() {
        return new ArrayList<>(connectedDevices);
    }

    @Override
    public IBinder onBind(Intent arg0) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        updateNot();
        return START_STICKY;
    }

    @Override
    public void onCreate() {
        this.application = (MyApplication) this.getApplication();
        try {
            preferences = PreferenceManager.getDefaultSharedPreferences(application);
            toasts = preferences.getBoolean("toasts", true);
            notify_pref = preferences.getString("notify_pref", "always");
        } catch (Exception e) {
            Log.e(LOG_TAG, "prefs failed to load " + e.getMessage());
        }

        clearConnectedDevices();
        registerReceivers();

        this.DB = new DeviceDB(application);
        run = true;

        if (toasts) {
            Toast.makeText(this, R.string.ServiceStarted, Toast.LENGTH_LONG).show();
        }

        final String IRun = "bt.device.tracker.service.RUNNING";
        Intent i = new Intent();
        i.setAction(IRun);
        application.sendBroadcast(i);

        updateNot();
        checkCurrentlyConnectedDevices();
        sendReloadBroadcast();
    }

    private void registerReceivers() {
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
        IntentFilter filter2 = new IntentFilter(BluetoothDevice.ACTION_ACL_DISCONNECTED);

        IntentFilter updateNotification = new IntentFilter("bt.device.tracker.service.NOTIFY");
        ContextCompat.registerReceiver(application, runUpdate, updateNotification, ContextCompat.RECEIVER_EXPORTED);

        ContextCompat.registerReceiver(application, mReceiver, filter, ContextCompat.RECEIVER_EXPORTED);
        ContextCompat.registerReceiver(application, mReceiver2, filter2, ContextCompat.RECEIVER_EXPORTED);
    }

    private void sendReloadBroadcast() {
        Intent reload = new Intent(ACTION_RELOAD_LIST);
        reload.setPackage(getPackageName());
        application.sendBroadcast(reload);
    }

    private void checkCurrentlyConnectedDevices() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bluetoothManager != null ? bluetoothManager.getAdapter() : null;
        if (adapter == null || !adapter.isEnabled()) return;

        int[] profiles = {BluetoothProfile.A2DP, BluetoothProfile.HEADSET};
        for (final int profile : profiles) {
            try {
                adapter.getProfileProxy(application, new BluetoothProfile.ServiceListener() {
                    @Override
                    public void onServiceConnected(int p, BluetoothProfile proxy) {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    ContextCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                                return;
                            }
                            if (!run || DB == null || DB.getDb() == null || !DB.getDb().isOpen()) {
                                return;
                            }
                            boolean changed = false;
                            for (BluetoothDevice device : proxy.getConnectedDevices()) {
                                if (device != null) {
                                    btDevice btd = DB.getBTD(device.getAddress());
                                    if (btd != null && btd.getMac() != null && addConnectedDevice(btd)) {
                                        changed = true;
                                    }
                                }
                            }
                            if (changed) {
                                updateNot();
                                sendReloadBroadcast();
                            }
                        } catch (Exception e) {
                            Log.e(LOG_TAG, "Error checking connected profile " + p + ": " + e.getMessage());
                        } finally {
                            adapter.closeProfileProxy(p, proxy);
                        }
                    }

                    @Override
                    public void onServiceDisconnected(int p) {}
                }, profile);
            } catch (Exception e) {
                Log.e(LOG_TAG, "Failed to get profile proxy " + profile + ": " + e.getMessage());
            }
        }
    }

    @Override
    public void onDestroy() {
        if (mNotificationManager != null) {
            mNotificationManager.cancelAll();
        }
        run = false;
        clearConnectedDevices();
        sendReloadBroadcast();
        Log.i(LOG_TAG, "Service stopped");
        stopService(new Intent(application, StoreLoc.class));

        try {
            application.unregisterReceiver(mReceiver);
            application.unregisterReceiver(mReceiver2);
            application.unregisterReceiver(runUpdate);
        } catch (Exception ignored) {}

        if (DB != null && DB.getDb() != null) {
            DB.getDb().close();
        }

        stopForeground(true);
        super.onDestroy();
    }

    private final BroadcastReceiver runUpdate = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateNot();
        }
    };

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null && DB != null) {
                    btDevice btd = DB.getBTD(device.getAddress());
                    if (btd != null && btd.getMac() != null) {
                        addConnectedDevice(btd);
                        if (preferences != null) {
                            toasts = preferences.getBoolean("toasts", true);
                        }
                        if (toasts) {
                            Toast.makeText(application,
                                    getString(R.string.connectedTo) + " " + btd.getDesc2(),
                                    Toast.LENGTH_LONG).show();
                        }
                        updateNot();
                        sendReloadBroadcast();
                    }
                }
            }
        }
    };

    private final BroadcastReceiver mReceiver2 = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null && DB != null) {
                    btDevice btd = DB.getBTD(device.getAddress());
                    removeConnectedDevice(device.getAddress());
                    if (btd != null && btd.getMac() != null) {
                        if (preferences != null) {
                            toasts = preferences.getBoolean("toasts", true);
                        }
                        if (toasts) {
                            Toast.makeText(application,
                                    "Disconnected from " + btd.getDesc2(),
                                    Toast.LENGTH_LONG).show();
                        }
                        if (btd.isGetLoc()) {
                            Intent i = new Intent(application, StoreLoc.class);
                            i.putExtra("device", btd.getMac());
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                startForegroundService(i);
                            } else {
                                startService(i);
                            }
                        }
                    }
                    updateNot();
                    sendReloadBroadcast();
                }
            }
        }
    };

    private void createNotificationChannel() {
        mNotificationManager = getSystemService(NotificationManager.class);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mNotificationManager != null) {
            CharSequence name = getString(R.string.background_channel_name);
            String desc = getString(R.string.background_channel_description);
            int importance = NotificationManager.IMPORTANCE_MIN;
            channel_b = new NotificationChannel(A2DP_BACKGROUND, name, importance);
            channel_b.setDescription(desc);
            channel_b.setSound(null, null);
            channel_b.enableVibration(false);
            mNotificationManager.createNotificationChannel(channel_b);

            CharSequence name2 = getString(R.string.foreground_channel_name);
            String desc2 = getString(R.string.foreground_channel_description);
            int importance2 = NotificationManager.IMPORTANCE_LOW;
            channel_f = new NotificationChannel(A2DP_FOREGROUND, name2, importance2);
            channel_f.setDescription(desc2);
            channel_f.setSound(null, null);
            channel_f.enableVibration(false);
            mNotificationManager.createNotificationChannel(channel_f);
        }
    }

    private void updateNot() {
        createNotificationChannel();

        Intent notificationIntent = new Intent(this, main.class);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        List<btDevice> connected = getConnectedSnapshot();
        boolean hasConnected = !connected.isEmpty();
        String channelId = hasConnected ? A2DP_FOREGROUND : A2DP_BACKGROUND;
        int smallIcon = R.drawable.car2;
        String str = getString(R.string.ServRunning);

        if (hasConnected) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < connected.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(connected.get(i).getDesc2());
            }
            str = getString(R.string.connectedTo) + " " + sb;
            int deviceIcon = connected.get(connected.size() - 1).getIcon();
            if (deviceIcon != 0) {
                smallIcon = deviceIcon;
            }
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(application, channelId)
                .setContentTitle(getString(R.string.app_name))
                .setContentIntent(contentIntent)
                .setSmallIcon(smallIcon)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setContentText(str)
                .setSilent(true)
                .setOngoing(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setChannelId(channelId);
        } else {
            builder.setPriority(hasConnected ? NotificationCompat.PRIORITY_LOW : NotificationCompat.PRIORITY_MIN);
        }
        not = builder.build();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.startForeground(1, not, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            } else {
                this.startForeground(1, not);
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "startForeground error: " + e.getMessage());
        }
    }
}
