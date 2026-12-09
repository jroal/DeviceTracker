package bt.device.tracker;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.widget.RemoteViews;

public class ConnectWidget extends AppWidgetProvider {
    private static final String LOG_TAG = "Connect_widget";
    private static final String PREFS_NAME = "bt.device.tracker.ConnectWidget";
    private static final String PREF_PREFIX_KEY = "appwidget_";

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager,
                                int appWidgetId) {
        CharSequence widgetText = ConnectWidgetConfigureActivity.loadTitlePref(context, appWidgetId);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.connect_widget);
        views.setTextViewText(R.id.appwidget_text, widgetText);
        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, 0);

        for (int appWidgetId : appWidgetIds) {
            Intent intent = new Intent(context, Connector.class);
            intent.putExtra(PREF_PREFIX_KEY + "ID", appWidgetId);
            PendingIntent pendingIntent;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                pendingIntent = PendingIntent.getService(context,
                        appWidgetId, intent, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                pendingIntent = PendingIntent.getForegroundService(context,
                        appWidgetId, intent, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }

            Log.i(LOG_TAG, "Widget ID = " + appWidgetId);
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.connect_widget);
            views.setOnClickPendingIntent(R.id.WidgetButton, pendingIntent);
            String WidgetId = String.valueOf(appWidgetId);
            String dname = preferences.getString(PREF_PREFIX_KEY + WidgetId + "_name", "Connect " + appWidgetId);
            views.setTextViewText(R.id.WidgetButton, dname);
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            ConnectWidgetConfigureActivity.deleteTitlePref(context, appWidgetId);
        }
    }
}
