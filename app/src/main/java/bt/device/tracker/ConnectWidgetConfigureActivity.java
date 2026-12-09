package bt.device.tracker;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.RemoteViews;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.lang.reflect.Method;
import java.util.Set;

public class ConnectWidgetConfigureActivity extends Activity {

    private static final String PREFS_NAME = "bt.device.tracker.ConnectWidget";
    private static final String PREF_PREFIX_KEY = "appwidget_";
    int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private static final String LOG_TAG = "Connect Widget Config";
    EditText mAppWidgetText;
    public final static String temp[][] = new String[50][2];
    String dname;
    public Context application;

    View.OnClickListener mOnClickListener = v -> {
        final Context context = ConnectWidgetConfigureActivity.this;

        String widgetText = mAppWidgetText.getText().toString();
        saveTitlePref(context, mAppWidgetId, widgetText);
        Log.i(LOG_TAG, "Button clicked");

        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        ConnectWidget.updateAppWidget(context, appWidgetManager, mAppWidgetId);

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    };

    public ConnectWidgetConfigureActivity() {
        super();
    }

    static void saveTitlePref(Context context, int appWidgetId, String text) {
        SharedPreferences.Editor prefs = context.getSharedPreferences(PREFS_NAME, 0).edit();
        prefs.putString(PREF_PREFIX_KEY + appWidgetId, text);
        prefs.apply();
    }

    static String loadTitlePref(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, 0);
        String titleValue = prefs.getString(PREF_PREFIX_KEY + appWidgetId, null);
        if (titleValue != null) {
            return titleValue;
        } else {
            return context.getString(R.string.appwidget_text);
        }
    }

    static void deleteTitlePref(Context context, int appWidgetId) {
        SharedPreferences.Editor prefs = context.getSharedPreferences(PREFS_NAME, 0).edit();
        prefs.remove(PREF_PREFIX_KEY + appWidgetId);
        prefs.apply();
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        application = getApplication();
        setResult(RESULT_CANCELED);

        setContentView(R.layout.connect_widget_configure);
        mAppWidgetText = findViewById(R.id.appwidget_text);
        findViewById(R.id.add_button).setOnClickListener(mOnClickListener);

        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        if (extras != null) {
            mAppWidgetId = extras.getInt(
                    AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        mAppWidgetText.setText(loadTitlePref(ConnectWidgetConfigureActivity.this, mAppWidgetId));
        config(mAppWidgetId);
    }

    public void config(final int id) {
        BluetoothAdapter mBTA = BluetoothAdapter.getDefaultAdapter();
        if (mBTA == null) {
            Toast.makeText(this, R.string.NobtSupport, Toast.LENGTH_LONG).show();
            return;
        }
        if (!mBTA.isEnabled()) {
            Toast.makeText(application, R.string.btNotOn, Toast.LENGTH_LONG).show();
            this.finish();
            return;
        }
        createList();
    }

    void createList() {
        int i = 0;
        BluetoothAdapter mBTA = BluetoothAdapter.getDefaultAdapter();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, R.string.askBluetooth, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (mBTA != null) {
            try {
                Set<BluetoothDevice> pairedDevices = mBTA.getBondedDevices();
                if (!pairedDevices.isEmpty()) {
                    for (BluetoothDevice device : pairedDevices) {
                        String name = device.getName();

                        try {
                            Method m = device.getClass().getMethod("getAliasName");
                            Object res = m.invoke(device);
                            if (res != null)
                                name = res.toString();
                        } catch (Exception ignored) {}

                        if (name == null)
                            name = device.getName();
                        temp[i][0] = name;
                        temp[i][1] = device.getAddress();
                        if (i > 48)
                            break;
                        i++;
                    }
                }
            } catch (SecurityException e) {
                Toast.makeText(this, R.string.askBluetooth, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }

        String[] lstring = new String[i];
        for (int j = 0; j < i; j++) {
            lstring[j] = temp[j][0] + " - " + temp[j][1];
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.BuilderTitle);
        builder.setItems(lstring, (dialog, item) -> {
            SharedPreferences preferences = getSharedPreferences(PREFS_NAME, 0);
            SharedPreferences.Editor editor = preferences.edit();
            String ws = String.valueOf(mAppWidgetId);
            editor.putString(PREF_PREFIX_KEY + ws, temp[item][1]);
            dname = temp[item][0];
            editor.putString(PREF_PREFIX_KEY + ws + "_name", dname);
            editor.apply();

            done();
        });
        builder.show();
    }

    void done() {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(application);

        Intent intent = new Intent(application, Connector.class);
        intent.putExtra(PREF_PREFIX_KEY + "ID", mAppWidgetId);
        PendingIntent pendingIntent = PendingIntent.getService(application,
                mAppWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        RemoteViews views = new RemoteViews(application.getPackageName(), R.layout.connect_widget);
        views.setOnClickPendingIntent(R.id.WidgetButton, pendingIntent);
        views.setTextViewText(R.id.WidgetButton, dname);
        appWidgetManager.updateAppWidget(mAppWidgetId, views);

        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
        setResult(RESULT_OK, resultValue);
        Log.i(LOG_TAG, "app widget manager configured " + dname);
        finish();
    }
}
