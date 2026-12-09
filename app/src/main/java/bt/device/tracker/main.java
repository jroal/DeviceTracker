package bt.device.tracker;

import static android.Manifest.permission.BLUETOOTH_CONNECT;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.AdapterView.OnItemLongClickListener;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Set;
import java.util.Vector;

public class main extends androidx.appcompat.app.AppCompatActivity {

    static AudioManager am;
    Button serv;
    boolean servrun = false;
    ListView lvl = null;
    Vector<btDevice> vec = new Vector<>();
    private DeviceDB myDB;
    private MyApplication application;
    SharedPreferences preferences;
    public static final String PREFS_NAME = "btVol";
    public String[] lstring = null;
    ArrayAdapter<String> ladapt;
    int connects;
    static final int ENABLE_BLUETOOTH = 1;
    static final int RELOAD = 2;
    static final int EDITED_DATA = 4;
    boolean toasts = true;
    private String a2dpDir = "";
    private static final String LOG_TAG = "Device_Tracker_main";
    private static int resourceID = android.R.layout.simple_list_item_1;

    private final int PERMISSION_LOCATION = 2;
    private final int PERMISSION_STORAGE = 5;
    private final int PERMISSION_BLUETOOTH = 7;
    private final int PERMISSION_NOTIFICATION = 8;

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.display_loc) {
            try {
                File file = findLocationFile("My_Last_Location.txt");
                if (file != null) {
                    Intent intent = new Intent(this, LocViewer.class);
                    intent.putExtra("filestr", Uri.fromFile(file).toString());
                    intent.putExtra("name", "Last Location");
                    startActivity(intent);
                } else {
                    Locationbtn();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return true;
        } else if (itemId == R.id.Manage_data) {
            Intent i = new Intent(this, ManageData.class);
            startActivityForResult(i, RELOAD);
            return true;
        } else if (itemId == R.id.pmenu) {
            startActivity(new Intent(this, Preferences.class));
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action != null && action.equalsIgnoreCase("bt.device.tracker.main.RELOAD_LIST")) {
                servrun = service.run;
                if (serv != null) {
                    serv.setText(servrun ? R.string.StopService : R.string.StartService);
                }
                getConnects();
                refreshList(loadFromDB());
            }
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

        this.application = (MyApplication) this.getApplication();
        this.myDB = new DeviceDB(application);

        preferences = PreferenceManager.getDefaultSharedPreferences(application);

        updateLocationDir();

        lvl = findViewById(R.id.listView1);
        final Button getb = findViewById(R.id.GETbutton);
        final Button locbtn = findViewById(R.id.Locationbtn);
        serv = findViewById(R.id.ServButton);

        IntentFilter filter = new IntentFilter("bt.device.tracker.main.RELOAD_LIST");
        ContextCompat.registerReceiver(application, mReceiver, filter, ContextCompat.RECEIVER_EXPORTED);

        locbtn.setOnClickListener(v -> Locationbtn());

        locbtn.setOnLongClickListener(v -> {
            openStoredLocation("My_Last_Location2", "My_Last_Location");
            return true;
        });

        serv.setOnClickListener(v -> {
            if (servrun) {
                stopService(new Intent(main.this, service.class));
                servrun = false;
                serv.setText(R.string.StartService);
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        ActivityCompat.checkSelfPermission(main.this, BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    check_permissions(PERMISSION_BLUETOOTH);
                    return;
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                    startService(new Intent(main.this, service.class));
                } else {
                    startForegroundService(new Intent(main.this, service.class));
                }
                servrun = true;
                serv.setText(R.string.StopService);
            }
        });

        getb.setOnClickListener(v -> {
            BluetoothAdapter mBTA = BluetoothAdapter.getDefaultAdapter();
            if (mBTA == null) {
                Toast.makeText(main.this, R.string.NobtSupport, Toast.LENGTH_LONG).show();
                return;
            }

            if (!mBTA.isEnabled()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(main.this, BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    check_permissions(PERMISSION_BLUETOOTH);
                    return;
                }
                Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                startActivityForResult(enableBtIntent, ENABLE_BLUETOOTH);
            } else {
                getDevices();
            }
        });

        lvl.setOnItemClickListener((parent, view, position, id) -> {
            if (vec.isEmpty()) return;
            btDevice bt = vec.get(position);
            Intent i = new Intent(main.this, EditDevice.class);
            i.putExtra("btd", bt.mac);
            startActivityForResult(i, EDITED_DATA);
        });

        lvl.setOnItemLongClickListener((parent, view, position, id) -> {
            if (vec.isEmpty()) return true;
            final btDevice bt = vec.get(position);
            String fileName = bt.desc2.replaceAll(" ", "_") + ".html";
            File file = findLocationFile(fileName);
            if (file != null) {
                Intent intent = new Intent(main.this, LocViewer.class);
                intent.putExtra("filestr", Uri.fromFile(file).toString());
                intent.putExtra("name", bt.desc2);
                startActivity(intent);
            } else {
                Toast.makeText(main.this, "No saved location for " + bt.desc2, Toast.LENGTH_LONG).show();
            }
            return true;
        });

        startTrackerServiceIfNeeded();
        servrun = service.run || servrun;
        serv.setText(servrun ? R.string.StopService : R.string.StartService);

        getConnects();
        refreshList(loadFromDB());

        int ps = permission_scan();
        if (ps > 0) check_permissions(ps);
    }

    private void startTrackerServiceIfNeeded() {
        if (service.run) return;
        if (!preferences.getBoolean("bootstart", true)) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ActivityCompat.checkSelfPermission(this, BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent serviceIntent = new Intent(main.this, service.class);
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                startService(serviceIntent);
            } else {
                startForegroundService(serviceIntent);
            }
            servrun = true;
            if (serv != null) {
                serv.setText(R.string.StopService);
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "Failed to auto-start service: " + e.getMessage());
        }
    }

    private int permission_scan() {
        int ret = 0;
        if (!preferences.getBoolean("LocationPermission", false)) ret = PERMISSION_LOCATION;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !preferences.getBoolean("StoragePermission", false)) ret = PERMISSION_STORAGE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !preferences.getBoolean("BluetoothPermission", false)) ret = PERMISSION_BLUETOOTH;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !preferences.getBoolean("NotificationPermission", false)) ret = PERMISSION_NOTIFICATION;
        return ret;
    }

    private void check_permissions(int perm) {
        switch (perm) {
            case PERMISSION_LOCATION:
                boolean hasFine = ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                boolean hasCoarse = ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

                if (!hasFine && !hasCoarse) {
                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
                        askPermission(R.string.askLocation, PERMISSION_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION);
                    } else {
                        ActivityCompat.requestPermissions(this,
                                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                                PERMISSION_LOCATION);
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                        askPermission(R.string.askLocation, PERMISSION_LOCATION, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
                    } else {
                        ActivityCompat.requestPermissions(this,
                                new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                                PERMISSION_LOCATION);
                    }
                } else {
                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putBoolean("LocationPermission", true);
                    editor.apply();
                    int ps = permission_scan();
                    if (ps > 0 && ps != perm) check_permissions(ps);
                }
                break;

            case PERMISSION_STORAGE:
                if (ContextCompat.checkSelfPermission(application, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
                        askPermission(R.string.askStorage, PERMISSION_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE);
                    } else {
                        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSION_STORAGE);
                    }
                } else {
                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putBoolean("StoragePermission", true);
                    editor.apply();
                    int ps = permission_scan();
                    if (ps > 0 && ps != perm) check_permissions(ps);
                }
                break;

            case PERMISSION_BLUETOOTH:
                if (ContextCompat.checkSelfPermission(application, BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, BLUETOOTH_CONNECT)) {
                        askPermission(R.string.askBluetooth, PERMISSION_BLUETOOTH, Manifest.permission.BLUETOOTH_CONNECT);
                    } else {
                        ActivityCompat.requestPermissions(this, new String[]{BLUETOOTH_CONNECT}, PERMISSION_BLUETOOTH);
                    }
                } else {
                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putBoolean("BluetoothPermission", true);
                    editor.apply();
                    int ps = permission_scan();
                    if (ps > 0 && ps != perm) check_permissions(ps);
                }
                break;

            case PERMISSION_NOTIFICATION:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(application, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) {
                            askPermission(R.string.askNotification, PERMISSION_NOTIFICATION, Manifest.permission.POST_NOTIFICATIONS);
                        } else {
                            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_NOTIFICATION);
                        }
                    } else {
                        SharedPreferences.Editor editor = preferences.edit();
                        editor.putBoolean("NotificationPermission", true);
                        editor.apply();
                        int ps = permission_scan();
                        if (ps > 0 && ps != perm) check_permissions(ps);
                    }
                }
                break;
        }
    }

    private void askPermission(int message, final int mperm, final String permission) {
        AlertDialog.Builder dial = new AlertDialog.Builder(this);
        dial.setMessage(message)
                .setNegativeButton(R.string.No, (dialogInterface, i) -> {})
                .setPositiveButton(R.string.askSetPerm, (dialoginterface, i) -> ActivityCompat.requestPermissions(main.this, new String[]{permission}, mperm))
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String permissions[], @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case PERMISSION_LOCATION: {
                boolean hasBg = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                        ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
                boolean requestedBg = false;
                if (permissions != null) {
                    for (String p : permissions) {
                        if (Manifest.permission.ACCESS_BACKGROUND_LOCATION.equals(p)) {
                            requestedBg = true;
                            break;
                        }
                    }
                }

                if (!hasBg && !requestedBg && (ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        || ContextCompat.checkSelfPermission(application, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)) {
                    check_permissions(PERMISSION_LOCATION);
                    return;
                }

                SharedPreferences.Editor editor = preferences.edit();
                editor.putBoolean("LocationPermission", true);
                editor.apply();
                break;
            }
            case PERMISSION_STORAGE: {
                SharedPreferences.Editor editor = preferences.edit();
                editor.putBoolean("StoragePermission", true);
                editor.apply();
                break;
            }
            case PERMISSION_BLUETOOTH: {
                SharedPreferences.Editor editor = preferences.edit();
                editor.putBoolean("BluetoothPermission", true);
                editor.apply();
                startTrackerServiceIfNeeded();
                break;
            }
            case PERMISSION_NOTIFICATION: {
                SharedPreferences.Editor editor = preferences.edit();
                editor.putBoolean("NotificationPermission", true);
                editor.apply();
                break;
            }
        }
        int ps = permission_scan();
        if (ps > 0) check_permissions(ps);
    }

    private void getConnects() {
        if (servrun) {
            connects = service.connects;
        } else
            connects = 0;
    }

    @Override
    protected void onResume() {
        updateLocationDir();
        servrun = service.run;
        if (serv != null) {
            serv.setText(servrun ? R.string.StopService : R.string.StartService);
        }
        getConnects();
        refreshList(loadFromDB());
        super.onResume();
    }

    private void updateLocationDir() {
        boolean local = preferences.getBoolean("useLocalStorage", true);
        if (local) {
            a2dpDir = getFilesDir().toString();
        } else {
            File extDir = null;
            File[] externalDirs = ContextCompat.getExternalFilesDirs(this, null);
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
    }

    private File findLocationFile(String fileName) {
        File primary = new File(a2dpDir, fileName);
        if (primary.exists()) return primary;

        File internal = new File(getFilesDir(), fileName);
        if (internal.exists()) return internal;

        File[] externalDirs = ContextCompat.getExternalFilesDirs(this, null);
        for (File extDir : externalDirs) {
            if (extDir != null) {
                File extFile = new File(extDir, fileName);
                if (extFile.exists()) return extFile;
            }
        }

        File legacy = new File(Environment.getExternalStorageDirectory() + "/DeviceTracker", fileName);
        if (legacy.exists()) return legacy;

        return null;
    }

    public void Locationbtn() {
        openStoredLocation("My_Last_Location", "My_Last_Location2");
    }

    private void openStoredLocation(String primaryFile, String fallbackFile) {
        String st = readInternalLocationUrl(primaryFile);
        if (st == null && fallbackFile != null) {
            st = readInternalLocationUrl(fallbackFile);
        }
        if (st == null || st.isEmpty()) {
            Toast.makeText(main.this, R.string.NoData, Toast.LENGTH_LONG).show();
            return;
        }
        if (st.startsWith("http://")) {
            st = "https://" + st.substring("http://".length());
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(st));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(main.this, "Unable to open location", Toast.LENGTH_LONG).show();
        }
    }

    private String readInternalLocationUrl(String fileName) {
        try (FileInputStream fs = openFileInput(fileName)) {
            byte[] buff = new byte[2048];
            int len = fs.read(buff);
            if (len > 0) {
                return new String(buff, 0, len).trim();
            }
        } catch (FileNotFoundException ignored) {
        } catch (IOException e) {
            Toast.makeText(main.this, "IO Exception", Toast.LENGTH_LONG).show();
        }
        return null;
    }

    private void getDevices() {
        BluetoothAdapter mBTA = BluetoothAdapter.getDefaultAdapter();
        if (mBTA == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(this, BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            check_permissions(PERMISSION_BLUETOOTH);
            return;
        }
        Set<BluetoothDevice> pairedDevices = mBTA.getBondedDevices();
        if (!pairedDevices.isEmpty()) {
            for (BluetoothDevice device : pairedDevices) {
                btDevice btd = new btDevice();
                btd.setBluetoothDevice(device, device.getName(), 15);
                try {
                    myDB.insert(btd);
                } catch (Exception e) {
                    Log.e(LOG_TAG, "Device insert failed: " + e.getMessage());
                }
            }
        }
        refreshList(loadFromDB());
    }

    private Vector<btDevice> loadFromDB() {
        try {
            return myDB.selectAlldb();
        } catch (Exception e) {
            return new Vector<>();
        }
    }

    private void refreshList(Vector<btDevice> devices) {
        vec = devices;
        if (vec == null || vec.isEmpty()) {
            lstring = new String[]{"No devices configured"};
        } else {
            lstring = new String[vec.size()];
            for (int i = 0; i < vec.size(); i++) {
                btDevice bt = vec.get(i);
                String displayName = bt.desc2;
                if (service.isConnected(bt.mac)) {
                    displayName = displayName + " **";
                }
                lstring[i] = displayName;
            }
        }
        ladapt = new ArrayAdapter<>(this, resourceID, lstring);
        lvl.setAdapter(ladapt);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == ENABLE_BLUETOOTH) {
            if (resultCode == RESULT_OK) {
                getDevices();
            }
        }
        if (requestCode == RELOAD) {
            refreshList(loadFromDB());
        }
        if (requestCode == EDITED_DATA) {
            refreshList(loadFromDB());
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected void onDestroy() {
        try {
            application.unregisterReceiver(mReceiver);
        } catch (Exception ignored) {}
        if (myDB != null && myDB.getDb() != null) {
            myDB.getDb().close();
        }
        super.onDestroy();
    }
}
