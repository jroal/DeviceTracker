package bt.device.tracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.CheckBoxPreference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceManager;

import androidx.core.content.ContextCompat;

import java.io.File;

public class Preferences extends PreferenceActivity {
	private MyApplication application;
	public static final String PREFS_NAME = "btVol";

	@Override
	public void onContentChanged() {
		stopService(new Intent(Preferences.this, service.class));
		super.onContentChanged();
	}

	@Override
	protected void onDestroy() {
		SharedPreferences settings = getSharedPreferences(PREFS_NAME, 0);
		SharedPreferences.Editor editor = settings.edit();
		editor.apply();

		this.application = (MyApplication) this.getApplication();

		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			startService(new Intent(application, service.class));
		} else {
			startForegroundService(new Intent(application, service.class));
		}

		final String IRun = "bt.device.tracker.preferences.UPDATED";
		Intent i = new Intent();
		i.setAction(IRun);
		this.application.sendBroadcast(i);

		super.onDestroy();
	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		addPreferencesFromResource(R.xml.preferences);
		setupActionBar();
		this.application = (MyApplication) this.getApplication();
		updateExternalStoragePreference();
	}

	@Override
	protected void onResume() {
		super.onResume();
		updateExternalStoragePreference();
	}

	private void updateExternalStoragePreference() {
		CheckBoxPreference useLocalStoragePref = (CheckBoxPreference) findPreference("useLocalStorage");
		if (useLocalStoragePref == null) return;

		boolean hasExternal = hasRemovableExternalStorage();
		if (hasExternal) {
			useLocalStoragePref.setEnabled(true);
		} else {
			useLocalStoragePref.setChecked(true);
			useLocalStoragePref.setEnabled(false);
			PreferenceManager.getDefaultSharedPreferences(this)
					.edit()
					.putBoolean("useLocalStorage", true)
					.apply();
		}
	}

	private boolean hasRemovableExternalStorage() {
		File[] externalDirs = ContextCompat.getExternalFilesDirs(this, null);
		for (int i = 1; i < externalDirs.length; i++) {
			File dir = externalDirs[i];
			if (dir != null && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))) {
				return true;
			}
		}
		return Environment.isExternalStorageRemovable()
				&& Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());
	}

	private void setupActionBar() {
		if (getActionBar() != null) {
			getActionBar().setDisplayHomeAsUpEnabled(true);
		}
	}
}
