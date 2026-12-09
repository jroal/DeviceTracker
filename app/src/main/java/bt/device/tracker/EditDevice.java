package bt.device.tracker;

import java.util.List;
import java.util.Objects;
import java.util.Vector;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.SeekBar.OnSeekBarChangeListener;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;

public class EditDevice extends Activity {

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        Save();
        closedb();
        EditDevice.this.finish();
        super.onBackPressed();
    }

    @Override
    public void onCreateNavigateUpTaskStack(TaskStackBuilder builder) {
        Save();
        closedb();
        EditDevice.this.finish();
        super.onCreateNavigateUpTaskStack(builder);
    }

    @Override
    public boolean onNavigateUp() {
        Save();
        closedb();
        EditDevice.this.finish();
        return super.onNavigateUp();
    }

    private Button sb;
    private EditText fdesc2;
    private CheckBox fgloc;
    private EditText fapp;
    private EditText fbt;
    private CheckBox fwifi;
    private CheckBox fapprestart;
    private CheckBox fappkill;
    private CheckBox fenableTTS;
    private CheckBox fsetpv;
    private SeekBar fphonev;
    private SeekBar fsmsdelaybar;
    private TextView fsmsdelaybox, ttsdelay, tvstream, tvincallVol;
    private CheckBox fsilent;
    private CheckBox fsleepBox;
    private CheckBox fcarmodeBox;
    private RadioGroup streamgroup, icongroup;
    private LinearLayout l1;

    private SharedPreferences preferences;
    private boolean TTsEnabled;

    public String btd;
    private btDevice device;
    private MyApplication application;
    private DeviceDB myDB;
    private String pname;
    private String appaction;
    private String appdata;
    private String apptype;
    private boolean apprestart;
    private boolean appkill;

    private static final int MUSIC_STREAM = 0;
    private static final int IN_CALL_STREAM = 1;
    private static final int ALARM_STREAM = 2;
    private static final String EXTRA_BTD = "btd";

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("QueryAllPackages")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.setContentView(R.layout.edit_item);

        setupActionBar();

        this.application = (MyApplication) this.getApplication();
        this.myDB = new DeviceDB(application);
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        this.sb = this.findViewById(R.id.EditDevSavebutton);
        Button cb = this.findViewById(R.id.EditDevCancelbutton);
        Button startapp = this.findViewById(R.id.chooseAppButton);
        Button connbt = this.findViewById(R.id.chooseBTbutton);
        this.fdesc2 = this.findViewById(R.id.editDesc2);
        this.fgloc = this.findViewById(R.id.checkCaptLoc);
        this.fapp = this.findViewById(R.id.editApp);
        this.fapprestart = this.findViewById(R.id.appRestartCheckbox);
        this.fappkill = this.findViewById(R.id.appKillCheckbox);
        this.fbt = this.findViewById(R.id.editBtConnect);
        this.fwifi = this.findViewById(R.id.checkwifi);

        this.fenableTTS = this.findViewById(R.id.enableTTSBox);
        this.fsetpv = this.findViewById(R.id.checkSetpv);
        this.fsilent = this.findViewById(R.id.silentBox);
        this.fphonev = this.findViewById(R.id.seekPhoneVol);
        this.fsmsdelaybar = this.findViewById(R.id.SMSdelayseekBar);
        this.fsmsdelaybox = this.findViewById(R.id.SMSdelaytextView);
        TextView tv2 = this.findViewById(R.id.textView2);
        this.icongroup = this.findViewById(R.id.radioGroupIcon);
        RadioButton iconradio0 = this.findViewById(R.id.iconradio0);
        RadioButton iconradio1 = this.findViewById(R.id.iconradio1);
        RadioButton iconradio2 = this.findViewById(R.id.iconradio2);
        RadioButton iconradio3 = this.findViewById(R.id.iconradio3);
        RadioButton iconradio4 = this.findViewById(R.id.iconradio4);
        this.streamgroup = this.findViewById(R.id.radioGroupStream);
        RadioButton streamradio0 = this.findViewById(R.id.streamradio0);
        RadioButton streamradio1 = this.findViewById(R.id.streamradio1);
        RadioButton streamradio2 = this.findViewById(R.id.streamradio2);
        this.l1 = this.findViewById(R.id.LinearLayout1);
        this.ttsdelay = this.findViewById(R.id.textViewTTSDelay);
        this.tvstream = this.findViewById(R.id.textViewStream);
        this.tvincallVol = this.findViewById(R.id.textViewInCallVol);
        this.fsleepBox = this.findViewById(R.id.checkBoxSleep);
        this.fcarmodeBox = this.findViewById(R.id.checkBoxLaunchCar);

        preferences = PreferenceManager.getDefaultSharedPreferences(application);
        TTsEnabled = preferences.getBoolean("enableTTS", false);

        btd = getIntent().getStringExtra("btd");

        if (btd == null && savedInstanceState != null) {
            btd = savedInstanceState.getString(EXTRA_BTD);
        }

        if (btd == null) {
            finish();
            return;
        }

        device = myDB.getBTD(btd);

        fdesc2.setText(device.desc2);
        fgloc.setChecked(device.isGetLoc());

        if (am != null) {
            fphonev.setMax(am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL));
        }
        fapp.setText(device.getPname());
        fbt.setText(device.getBdevice());
        fwifi.setChecked(device.isWifi());

        if (device == null)
            connbt.setEnabled(false);
        pname = device.getPname();
        appaction = device.getAppaction();
        appdata = device.getAppdata();
        apptype = device.getApptype();
        apprestart = device.isApprestart();
        appkill = device.isAppkill();

        fapprestart.setChecked(apprestart);
        fappkill.setChecked(appkill);

        fenableTTS.setChecked(device.isEnableTTS());
        fsetpv.setChecked(device.isSetpv());
        fphonev.setProgress(device.getPhonev());
        fsmsdelaybar.setMax(20);
        fsmsdelaybar.setOnSeekBarChangeListener(smsdelaySeekBarProgress);
        fsmsdelaybox.setText(String.format(java.util.Locale.getDefault(), "%ds", device.smsdelay));
        fsmsdelaybar.setProgress(device.getSmsdelay());
        fsilent.setChecked(device.isSilent());
        fsleepBox.setChecked(device.isSleep());
        fcarmodeBox.setChecked(device.isCarmode());

        int icon = device.getIcon();
        if (icon == R.drawable.car2) {
            iconradio0.setChecked(true);
        } else if (icon == R.drawable.headset) {
            iconradio1.setChecked(true);
        } else if (icon == R.drawable.jack) {
            iconradio2.setChecked(true);
        } else if (icon == R.drawable.usb) {
            iconradio3.setChecked(true);
        } else if (icon == R.drawable.icon5) {
            iconradio4.setChecked(true);
        } else {
            device.setIcon(R.drawable.car2);
            iconradio0.setChecked(true);
        }

        switch (device.getSmsstream()) {
            case IN_CALL_STREAM:
                streamradio1.setChecked(true);
                break;
            case ALARM_STREAM:
                streamradio2.setChecked(true);
                break;
            case MUSIC_STREAM:
            default:
                streamradio0.setChecked(true);
                break;
        }

        setTTSVisibility();
        fenableTTS.setOnCheckedChangeListener((arg0, arg1) -> setTTSVisibility());

        setInCallVisibility();
        fsetpv.setOnCheckedChangeListener((arg0, arg1) -> setInCallVisibility());

        setAppVisibility();
        if (tv2 != null) tv2.requestFocus();
        vUpdateApp();

        sb.setOnClickListener(v -> {
            Save();
            closedb();
            EditDevice.this.finish();
        });

        cb.setOnClickListener(arg0 -> {
            closedb();
            EditDevice.this.finish();
        });

        connbt.setOnClickListener(v -> {
            if (!myDB.getDb().isOpen()
                    && !myDB.getDb().isDbLockedByCurrentThread())
                myDB = new DeviceDB(application);
            final Vector<btDevice> vec = myDB.selectAlldb();
            int j = vec.size();
            for (int i = 0; i < j; i++) {
                if ((vec.get(i).mac.length() < 17)) {
                    vec.remove(i);
                    j--;
                    i--;
                }
            }

            vec.trimToSize();
            final String[] lstring = new String[vec.size() + 1];
            for (int i = 0; i < vec.size(); i++) {
                lstring[i] = vec.get(i).desc2;
            }
            lstring[vec.size()] = "none";

            AlertDialog.Builder builder = new AlertDialog.Builder(EditDevice.this);
            builder.setTitle("Bluetooth Device");
            builder.setItems(lstring,
                    (dialog, item) -> {
                        if (item < vec.size())
                            fbt.setText(vec.get(item).mac);
                        else
                            fbt.setText("");
                    });
            AlertDialog alert = builder.create();
            alert.show();
        });
    }

    private void setupActionBar() {
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setTTSVisibility() {
        if (fenableTTS.isChecked()) {
            l1.setVisibility(LinearLayout.VISIBLE);
            ttsdelay.setVisibility(TextView.VISIBLE);
            tvstream.setVisibility(TextView.VISIBLE);
            streamgroup.setVisibility(RadioGroup.VISIBLE);
        } else {
            l1.setVisibility(LinearLayout.GONE);
            ttsdelay.setVisibility(TextView.GONE);
            tvstream.setVisibility(TextView.GONE);
            streamgroup.setVisibility(RadioGroup.GONE);
        }
    }

    private void setInCallVisibility() {
        if (fsetpv.isChecked()) {
            tvincallVol.setVisibility(TextView.VISIBLE);
            fphonev.setVisibility(SeekBar.VISIBLE);
        } else {
            tvincallVol.setVisibility(TextView.GONE);
            fphonev.setVisibility(SeekBar.GONE);
        }
    }

    private void setAppVisibility() {
        if (fapp.getText().length() > 0) {
            fapp.setVisibility(EditText.VISIBLE);
            fapprestart.setVisibility(CheckBox.VISIBLE);
            fappkill.setVisibility(CheckBox.VISIBLE);
            fsleepBox.setVisibility(CheckBox.GONE);
        } else {
            fapp.setVisibility(EditText.GONE);
            fapprestart.setVisibility(CheckBox.GONE);
            fappkill.setVisibility(CheckBox.GONE);
            fsleepBox.setVisibility(CheckBox.GONE);
        }
    }

    private final OnSeekBarChangeListener smsdelaySeekBarProgress = new OnSeekBarChangeListener() {
        @Override
        public void onProgressChanged(SeekBar arg0, int progress, boolean arg2) {
            fsmsdelaybox.setText(String.format(java.util.Locale.getDefault(), "%ds", progress));
        }
        @Override
        public void onStartTrackingTouch(SeekBar arg0) {}
        @Override
        public void onStopTrackingTouch(SeekBar arg0) {}
    };

    @SuppressLint("SetTextI18n")
    private void Save() {
        if (fdesc2.length() < 1)
            device.setDesc2(device.desc1);
        else
            device.setDesc2(fdesc2.getText().toString());

        device.setGetLoc(fgloc.isChecked());
        device.setPname(pname);
        device.setBdevice(fbt.getText().toString());
        device.setWifi(fwifi.isChecked());
        device.setAppaction(appaction);
        device.setAppdata(appdata);
        device.setApptype(apptype);
        apprestart = fapprestart.isChecked();
        device.setApprestart(apprestart);
        appkill = fappkill.isChecked();
        device.setAppkill(appkill);
        boolean enabletts = fenableTTS.isChecked();
        device.setEnableTTS(enabletts);
        device.setSetpv(fsetpv.isChecked());
        device.setPhonev(fphonev.getProgress());
        device.setSmsdelay(fsmsdelaybar.getProgress());
        device.setSilent(fsilent.isChecked());
        device.setSleep(fsleepBox.isChecked());
        device.setCarmode(fcarmodeBox.isChecked());

        int checkedIconId = icongroup.getCheckedRadioButtonId();
        if (checkedIconId == R.id.iconradio0) {
            device.setIcon(R.drawable.car2);
        } else if (checkedIconId == R.id.iconradio1) {
            device.setIcon(R.drawable.headset);
        } else if (checkedIconId == R.id.iconradio2) {
            device.setIcon(R.drawable.jack);
        } else if (checkedIconId == R.id.iconradio3) {
            device.setIcon(R.drawable.usb);
        } else if (checkedIconId == R.id.iconradio4) {
            device.setIcon(R.drawable.icon5);
        } else {
            device.setIcon(R.drawable.car2);
        }

        int checkedStreamId = streamgroup.getCheckedRadioButtonId();
        if (checkedStreamId == R.id.streamradio0) {
            device.setSmsstream(MUSIC_STREAM);
        } else if (checkedStreamId == R.id.streamradio1) {
            device.setSmsstream(IN_CALL_STREAM);
        } else if (checkedStreamId == R.id.streamradio2) {
            device.setSmsstream(ALARM_STREAM);
        }

        sb.setText("Saving");
        try {
            myDB.update(device);
            final String Ireload = "bt.device.tracker.main.RELOAD_LIST";
            Intent itent = new Intent();
            itent.setAction(Ireload);
            itent.putExtra("device", "");
            application.sendBroadcast(itent);
        } catch (Exception e) {
            Log.e("EditDevice", "Error saving device", e);
        }
    }

    private void closedb() {
        if (myDB != null && myDB.getDb() != null) {
            myDB.getDb().close();
        }
    }

    @SuppressLint("SetTextI18n")
    private void vUpdateApp() {
        device.setAppaction(appaction);
        device.setAppdata(appdata);
        device.setApptype(apptype);
        device.setPname(pname);

        if (device.hasIntent()) {
            if (pname != null && pname.length() > 3) {
                fapp.setText(pname);
            } else if (appdata != null) {
                fapp.setText(appdata);
            } else if (appaction != null) {
                fapp.setText(appaction);
            } else {
                fapp.setText("Custom");
            }
        } else {
            fapp.setText("");
        }
        setAppVisibility();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(EXTRA_BTD, btd);
    }
}
