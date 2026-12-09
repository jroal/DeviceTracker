package bt.device.tracker;

import android.Manifest;
import android.app.Activity;
import android.app.ProgressDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Vector;

public class ManageData extends Activity {

    private static final String DOWNLOADS_SUBDIR = "DeviceTracker";
    private static final int MY_PERMISSIONS = 4327;
    private static final int REQUEST_PICK_IMPORT_DB = 4328;

    private DeviceDB myDB;
    private MyApplication application;

    private Button exportDbToSdButton;
    private Button exportDbXmlToSdButton;
    private Button importDB;
    private Button exportLoc;
    private TextView output = null;
    private TextView path = null;
    private String pathstr;

    @Override
    public void finish() {
        Intent i = new Intent();
        this.setResult(Activity.RESULT_OK, i);
        super.finish();
    }

    @Override
    protected void onDestroy() {
        Intent i = new Intent();
        this.setResult(Activity.RESULT_OK, i);
        super.onDestroy();
    }

    @Override
    public void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.setContentView(R.layout.managedata);

        this.application = (MyApplication) this.getApplication();
        setupActionBar();

        this.output = findViewById(R.id.Output);
        this.path = findViewById(R.id.Path);
        Button pushNamesButton = this.findViewById(R.id.pushNamesButton);
        this.exportDbToSdButton = this.findViewById(R.id.exportdbtosdbutton);
        this.exportDbXmlToSdButton = this.findViewById(R.id.exportdbxmltosdbutton);
        this.importDB = this.findViewById(R.id.ImportDBButton);
        this.exportLoc = this.findViewById(R.id.ExportLoc);

        new SelectDataTask().execute();

        pushNamesButton.setOnClickListener(v -> {
            Vector<btDevice> vec = new Vector<>();
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();

            try {
                myDB = new DeviceDB(application);
                vec = myDB.selectAlldb();
            } catch (Exception e) {
                e.printStackTrace();
            }

            int count = 0;
            if (adapter != null) {
                for (btDevice bt : vec) {
                    if (bt.getMac() != null && bt.getMac().length() > 16) {
                        try {
                            BluetoothDevice bdevice = adapter.getRemoteDevice(bt.getMac());
                            Method m = bdevice.getClass().getMethod("setAlias", String.class);
                            m.invoke(bdevice, bt.getDesc2());
                            ++count;
                        } catch (Exception ignored) {}
                    }
                }
            }
            Toast.makeText(ManageData.this, getString(R.string.ListName) + " - " + count, Toast.LENGTH_LONG).show();
        });

        this.exportDbToSdButton.setOnClickListener(v -> {
            if (canUseDownloads()) {
                new ExportDatabaseFileTask().execute();
            } else {
                Toast.makeText(ManageData.this, R.string.needStorage, Toast.LENGTH_SHORT).show();
            }
        });

        this.exportDbXmlToSdButton.setOnClickListener(v -> {
            if (canUseDownloads()) {
                new ExportDataAsXmlTask().execute("devices", "DeviceTrackerDevices");
            } else {
                Toast.makeText(ManageData.this, R.string.needStorage, Toast.LENGTH_SHORT).show();
            }
        });

        this.importDB.setOnClickListener(v -> {
            if (canUseDownloads()) {
                new ImportDatabaseFileTask(null).execute();
            } else {
                Toast.makeText(ManageData.this, R.string.needStorage, Toast.LENGTH_SHORT).show();
            }
        });

        this.exportLoc.setOnClickListener(v -> {
            if (canUseDownloads()) {
                new ExportLocationTask().execute("My_Last_Location");
            } else {
                Toast.makeText(ManageData.this, R.string.needStorage, Toast.LENGTH_SHORT).show();
            }
        });

        updateStorageFeatureState();
    }

    private void updateStorageFeatureState() {
        boolean available = canUseDownloads();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (available && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        MY_PERMISSIONS);
            }
        }
        if (!available) {
            Toast.makeText(this, R.string.needStorage, Toast.LENGTH_LONG).show();
        }
        setStorageButtonsEnabled(available);
    }

    private void setStorageButtonsEnabled(boolean enabled) {
        if (exportDbToSdButton != null) exportDbToSdButton.setEnabled(enabled);
        if (exportDbXmlToSdButton != null) exportDbXmlToSdButton.setEnabled(enabled);
        if (importDB != null) importDB.setEnabled(enabled);
        if (exportLoc != null) exportLoc.setEnabled(enabled);
    }

    private boolean canUseDownloads() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return true;
        }
        return Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED);
    }

    private void setupActionBar() {
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == MY_PERMISSIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (!granted) {
                Toast.makeText(application, R.string.needStorage, Toast.LENGTH_LONG).show();
            }
            setStorageButtonsEnabled(granted);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_IMPORT_DB && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                new ImportDatabaseFileTask(uri).execute();
            }
        }
    }

    private void launchDownloadsFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri downloadsUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:Download");
            intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, downloadsUri);
        }
        try {
            startActivityForResult(intent, REQUEST_PICK_IMPORT_DB);
        } catch (Exception e) {
            Log.e(MyApplication.APP_NAME, "Failed to open file picker: " + e.getMessage(), e);
            Toast.makeText(this, "Unable to open Downloads picker", Toast.LENGTH_LONG).show();
        }
    }

    private interface StreamWriter {
        void write(OutputStream out) throws IOException;
    }

    private String writeToDownloads(String fileName, String mimeType, StreamWriter writer) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = getContentResolver();
            String relativePath = Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOADS_SUBDIR;

            Uri existingUri = findMediaStoreDownload(fileName, relativePath);
            if (existingUri != null) {
                try {
                    resolver.delete(existingUri, null, null);
                } catch (Exception ignored) {}
            }

            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            if (mimeType != null) {
                values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            }
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);

            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Failed to create file in Downloads/" + DOWNLOADS_SUBDIR);
            }

            try (OutputStream out = resolver.openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new IOException("Failed to open output stream for " + fileName);
                }
                writer.write(out);
            } catch (IOException e) {
                resolver.delete(uri, null, null);
                throw e;
            }

            ContentValues doneValues = new ContentValues();
            doneValues.put(MediaStore.MediaColumns.IS_PENDING, 0);
            resolver.update(uri, doneValues, null, null);
            return relativePath + "/" + fileName;
        } else {
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File exportDir = new File(downloadsDir, DOWNLOADS_SUBDIR);
            if (!exportDir.exists() && !exportDir.mkdirs()) {
                throw new IOException("Failed to create directory: " + exportDir.getAbsolutePath());
            }
            File outFile = new File(exportDir, fileName);
            try (OutputStream out = new FileOutputStream(outFile)) {
                writer.write(out);
            }
            return outFile.getAbsolutePath();
        }
    }

    private Uri findMediaStoreDownload(String fileName, String relativePathPrefix) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null;
        ContentResolver resolver = getContentResolver();
        String[] projection = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.RELATIVE_PATH};
        String selection;
        String[] selectionArgs;
        if (relativePathPrefix != null) {
            selection = MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
            selectionArgs = new String[]{fileName, relativePathPrefix + "%"};
        } else {
            selection = MediaStore.MediaColumns.DISPLAY_NAME + "=?";
            selectionArgs = new String[]{fileName};
        }
        try (Cursor cursor = resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
            if (cursor != null && cursor.moveToFirst()) {
                long id = cursor.getLong(0);
                return ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id);
            }
        } catch (Exception e) {
            Log.w(MyApplication.APP_NAME, "MediaStore query failed: " + e.getMessage());
        }
        return null;
    }

    private void copyStream(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        out.flush();
    }

    private class ExportDatabaseFileTask extends AsyncTask<String, Void, Boolean> {
        private final ProgressDialog dialog = new ProgressDialog(ManageData.this);

        protected void onPreExecute() {
            this.dialog.setMessage("Exporting database...");
            this.dialog.show();
        }

        protected Boolean doInBackground(final String... args) {
            File dbFile = new File(application.getDeviceDB().getDb().getPath());
            try {
                pathstr = writeToDownloads(dbFile.getName(), "application/vnd.sqlite3", out -> {
                    try (InputStream in = new FileInputStream(dbFile)) {
                        copyStream(in, out);
                    }
                });
                return true;
            } catch (IOException e) {
                Log.e(MyApplication.APP_NAME, e.getMessage(), e);
                return false;
            }
        }

        protected void onPostExecute(final Boolean success) {
            if (this.dialog.isShowing()) {
                this.dialog.dismiss();
            }
            if (success) {
                Toast.makeText(ManageData.this, "Export successful!", Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Exported to: " + pathstr);
            } else {
                Toast.makeText(ManageData.this, "Export failed", Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Export Failed");
            }
        }
    }

    private class ExportDataAsXmlTask extends AsyncTask<String, Void, String> {
        private final ProgressDialog dialog = new ProgressDialog(ManageData.this);

        protected void onPreExecute() {
            this.dialog.setMessage("Exporting database as XML...");
            this.dialog.show();
        }

        protected String doInBackground(final String... args) {
            DataXmlExporter dm = new DataXmlExporter(
                    ManageData.this.application.getDeviceDB().getDb());
            try {
                String dbName = args[0];
                String exportFileName = args[1] + ".xml";
                pathstr = writeToDownloads(exportFileName, "application/xml", out -> dm.export(dbName, out));
            } catch (IOException e) {
                Log.e(MyApplication.APP_NAME, e.getMessage(), e);
                return e.getMessage();
            }
            return null;
        }

        protected void onPostExecute(final String errMsg) {
            if (this.dialog.isShowing()) {
                this.dialog.dismiss();
            }
            if (errMsg == null) {
                Toast.makeText(ManageData.this, "Export successful!", Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Exported to: " + pathstr);
            } else {
                Toast.makeText(ManageData.this, "Export failed - " + errMsg, Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Export Failed");
            }
        }
    }

    private class SelectDataTask extends AsyncTask<String, Void, String> {
        private final ProgressDialog dialog = new ProgressDialog(ManageData.this);

        protected void onPreExecute() {
            this.dialog.setMessage("Selecting data...");
            this.dialog.show();
        }

        protected String doInBackground(final String... args) {
            List<String> names = ManageData.this.application.getDeviceDB().selectAll();
            StringBuilder sb = new StringBuilder();
            if (names != null) {
                for (String name : names) {
                    sb.append(name).append("\n");
                }
            }
            return sb.toString();
        }

        protected void onPostExecute(final String result) {
            if (this.dialog.isShowing()) {
                this.dialog.dismiss();
            }
            ManageData.this.output.setText(result);
        }
    }

    private class ImportDatabaseFileTask extends AsyncTask<Void, Void, Integer> {
        private static final int RESULT_SUCCESS = 1;
        private static final int RESULT_NEED_PICKER = 2;
        private static final int RESULT_FAILED = 0;

        private final Uri sourceUri;
        private final ProgressDialog dialog = new ProgressDialog(ManageData.this);

        ImportDatabaseFileTask(Uri sourceUri) {
            this.sourceUri = sourceUri;
        }

        protected void onPreExecute() {
            this.dialog.setMessage("Importing database...");
            this.dialog.show();
        }

        protected Integer doInBackground(final Void... args) {
            File dbFile = new File(application.getDeviceDB().getDb().getPath());
            String dbName = dbFile.getName();

            Uri importUri = this.sourceUri;
            File importFile = null;

            if (importUri == null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    importUri = findMediaStoreDownload(dbName, Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOADS_SUBDIR);
                    if (importUri == null) {
                        importUri = findMediaStoreDownload(dbName, null);
                    }
                    if (importUri == null) {
                        return RESULT_NEED_PICKER;
                    }
                    pathstr = Environment.DIRECTORY_DOWNLOADS + "/" + DOWNLOADS_SUBDIR + "/" + dbName;
                } else {
                    File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    File subFile = new File(new File(downloadsDir, DOWNLOADS_SUBDIR), dbName);
                    File rootFile = new File(downloadsDir, dbName);
                    if (subFile.exists()) {
                        importFile = subFile;
                        pathstr = subFile.getAbsolutePath();
                    } else if (rootFile.exists()) {
                        importFile = rootFile;
                        pathstr = rootFile.getAbsolutePath();
                    } else {
                        return RESULT_NEED_PICKER;
                    }
                }
            } else {
                pathstr = importUri.getLastPathSegment();
            }

            try {
                if (application.getDeviceDB().getDb() != null && application.getDeviceDB().getDb().isOpen()) {
                    application.getDeviceDB().getDb().close();
                }
                File walFile = new File(dbFile.getPath() + "-wal");
                File shmFile = new File(dbFile.getPath() + "-shm");
                if (walFile.exists()) walFile.delete();
                if (shmFile.exists()) shmFile.delete();

                try (InputStream in = (importUri != null)
                        ? getContentResolver().openInputStream(importUri)
                        : new FileInputStream(importFile);
                     OutputStream out = new FileOutputStream(dbFile)) {
                    if (in == null) {
                        return RESULT_FAILED;
                    }
                    copyStream(in, out);
                }

                // Reopen DB cleanly via MyApplication
                application.getDeviceDB();
                return RESULT_SUCCESS;
            } catch (IOException e) {
                Log.e(MyApplication.APP_NAME, e.getMessage(), e);
                return RESULT_FAILED;
            }
        }

        protected void onPostExecute(final Integer result) {
            if (this.dialog.isShowing()) {
                this.dialog.dismiss();
            }
            if (result == RESULT_NEED_PICKER) {
                Toast.makeText(ManageData.this, "Select database file from Downloads", Toast.LENGTH_SHORT).show();
                launchDownloadsFilePicker();
            } else if (result == RESULT_SUCCESS) {
                ManageData.this.path.setText("Imported from: " + pathstr);
                final String Ireload = "bt.device.tracker.main.RELOAD_LIST";
                Intent itent = new Intent();
                itent.setAction(Ireload);
                itent.putExtra("device", "");
                itent.setPackage(getPackageName());
                application.sendBroadcast(itent);
                Toast.makeText(ManageData.this, R.string.ImportCompletedText, Toast.LENGTH_SHORT).show();
                new SelectDataTask().execute();
            } else {
                Toast.makeText(ManageData.this, "Import failed", Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Import Failed");
            }
        }
    }

    private class ExportLocationTask extends AsyncTask<String, Void, Boolean> {
        private final ProgressDialog dialog = new ProgressDialog(ManageData.this);

        protected void onPreExecute() {
            this.dialog.setMessage("Exporting location data...");
            this.dialog.show();
        }

        protected Boolean doInBackground(final String... args) {
            File locFile = application.getFileStreamPath(args[0]);
            if (!locFile.exists()) {
                File fallback = application.getFileStreamPath("My_Last_Location2");
                if (fallback.exists()) {
                    locFile = fallback;
                }
            }
            if (!locFile.exists()) {
                return false;
            }
            final File sourceFile = locFile;
            try {
                pathstr = writeToDownloads(args[0] + ".txt", "text/plain", out -> {
                    try (InputStream in = new FileInputStream(sourceFile)) {
                        copyStream(in, out);
                    }
                });
                return true;
            } catch (IOException e) {
                Log.e(MyApplication.APP_NAME, e.getMessage(), e);
                return false;
            }
        }

        protected void onPostExecute(final Boolean success) {
            if (this.dialog.isShowing()) {
                this.dialog.dismiss();
            }
            if (success) {
                ManageData.this.path.setText("Exported to: " + pathstr);
                Toast.makeText(ManageData.this, "Location data exported", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(ManageData.this, "Export failed", Toast.LENGTH_SHORT).show();
                ManageData.this.path.setText("Export Failed");
            }
        }
    }
}
