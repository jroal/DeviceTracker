package bt.device.tracker;

import android.bluetooth.BluetoothDevice;

/**
 * Class used to store and manipulate Bluetooth device data
 */

public class btDevice {

    public String desc1; // Default device name as read via Bluetooth
    public String desc2; // Description as assigned by user
    public String mac; // mac address of the bluetooth device
    public String pname; // package name item to launch
    public boolean setV; // whether to adjust volume on this device or not
    public int defVol; // default volume to set to when connected
    public boolean getLoc; // this sets whether to capture location info for this device
    public String bdevice; // bluetooth device to auto connect when this device connects
    public boolean wifi; // whether to turn OFF wifi on connect
    public boolean enableTTS; // enable Text To Speech service
    public String appaction; // app action string
    public String appdata; // app data string
    public String apptype; // app type string
    public boolean apprestart; // app restart flag
    public boolean appkill; // kill app on disconnect flag
    public boolean enablegps; // enable GPS flag
    public boolean setpv; // whether to adjust phone volume
    public int phonev; // phone volume
    public int icon; // icon to show when connected
    public int smsdelay; // delay before reading SMS
    public int smsstream; // stream to use for TTS
    public int voldelay; // delay before setting volume
    public boolean volramp; // ramp volume
    public boolean autovol; // automatically store last used volume
    public boolean silent; // use silent mode while connected
    public boolean sleep; // enter sleep mode after app launch
    public boolean carmode; // enter car mode on connect

    public boolean isSetpv() {
        return setpv;
    }

    public long islSetpv() {
        return isSetpv() ? 1 : 0;
    }

    public void setSetpv(boolean setpv) {
        this.setpv = setpv;
    }

    public void setSetpv(int sV) {
        this.setpv = sV > 0;
    }

    public int getPhonev() {
        return phonev;
    }

    public void setPhonev(int phonev) {
        this.phonev = phonev;
    }

    public String getPname() {
        return pname;
    }

    public void setPname(String pname) {
        this.pname = pname;
    }

    public String getAppaction() {
        return appaction;
    }

    public void setAppaction(String appaction) {
        this.appaction = appaction;
    }

    public String getAppdata() {
        return appdata;
    }

    public void setAppdata(String appdata) {
        this.appdata = appdata;
    }

    public String getApptype() {
        return apptype;
    }

    public void setApptype(String apptype) {
        this.apptype = apptype;
    }

    public boolean isApprestart() {
        return apprestart;
    }

    public void setApprestart(boolean apprestart) {
        this.apprestart = apprestart;
    }

    public long lApprestart() {
        return apprestart ? 1 : 0;
    }

    public void setApprestart(int apprestart) {
        this.apprestart = apprestart > 0;
    }

    public boolean isAppkill() {
        return appkill;
    }

    public void setAppkill(boolean appkill) {
        this.appkill = appkill;
    }

    public long lAppkill() {
        return appkill ? 1 : 0;
    }

    public void setAppkill(int appkill) {
        this.appkill = appkill > 0;
    }

    public long lenablegps() {
        return enablegps ? 1 : 0;
    }

    public boolean isEnablegps() {
        return enablegps;
    }

    public void setEnablegps(boolean enablegps) {
        this.enablegps = enablegps;
    }

    public void setEnablegps(int enablegps1) {
        this.enablegps = enablegps1 > 0;
    }

    public boolean isEnableTTS() {
        return enableTTS;
    }

    public long islEnableTTS() {
        return enableTTS ? 1 : 0;
    }

    public void setEnableTTS(boolean enableTTS) {
        this.enableTTS = enableTTS;
    }

    public void setEnableTTS(int value) {
        this.enableTTS = value > 0;
    }

    public String getBdevice() {
        return bdevice;
    }

    public void setBdevice(String bdevice) {
        this.bdevice = bdevice;
    }

    public boolean isWifi() {
        return wifi;
    }

    public long islWifi() {
        return wifi ? 1 : 0;
    }

    public void setWifi(boolean wifi) {
        this.wifi = wifi;
    }

    public void setWifi(int swifi) {
        this.wifi = swifi > 0;
    }

    public boolean isGetLoc() {
        return getLoc;
    }

    public long islGetLoc() {
        return getLoc ? 1 : 0;
    }

    public void setGetLoc(boolean getLoc) {
        this.getLoc = getLoc;
    }

    public void setGetLoc(int g) {
        this.getLoc = g >= 1;
    }

    public btDevice() {
    }

    @Override
    public String toString() {
        if (desc2 == null)
            return desc1;
        else
            return desc2;
    }

    public String getDesc1() {
        return desc1;
    }

    public void setDesc1(String desc1) {
        this.desc1 = desc1;
    }

    public String getDesc2() {
        return desc2;
    }

    public void setDesc2(String desc2) {
        this.desc2 = FileNameCleaner.cleanFileName(desc2);
    }

    public String getMac() {
        return mac;
    }

    public void setMac(String mac) {
        this.mac = mac;
    }

    public boolean isSetV() {
        return setV;
    }

    public long islSetV() {
        return isSetV() ? 1 : 0;
    }

    public void setSetV(boolean setV) {
        this.setV = setV;
    }

    public void setSetV(int sV) {
        this.setV = sV > 0;
    }

    public int getDefVol() {
        return defVol;
    }

    public void setDefVol(int defVol) {
        this.defVol = defVol;
    }

    public int getIcon() {
        return icon;
    }

    public void setIcon(int icon) {
        this.icon = icon;
    }

    public int getSmsdelay() {
        return smsdelay;
    }

    public void setSmsdelay(int smsdelay) {
        this.smsdelay = smsdelay;
    }

    public int getSmsstream() {
        return smsstream;
    }

    public void setSmsstream(int smsstream) {
        this.smsstream = smsstream;
    }

    public int getVoldelay() {
        return voldelay;
    }

    public void setVoldelay(int voldelay) {
        this.voldelay = voldelay;
    }

    public boolean isVolramp() {
        return volramp;
    }

    public void setVolramp(boolean volramp) {
        this.volramp = volramp;
    }

    public long lVolramp() {
        return isVolramp() ? 1 : 0;
    }

    public void setVolramp(int ramp) {
        volramp = ramp > 0;
    }

    public boolean isAutovol() {
        return autovol;
    }

    public void setAutovol(boolean autovol) {
        this.autovol = autovol;
    }

    public void setAutovol(int autovol) {
        this.autovol = autovol > 0;
    }

    public long lautovol() {
        return autovol ? 1 : 0;
    }

    public boolean isSilent() {
        return silent;
    }

    public void setSilent(boolean silent) {
        this.silent = silent;
    }

    public void setSilent(int silent) {
        this.silent = silent > 0;
    }

    public long lsilent() {
        return silent ? 1 : 0;
    }

    public void setBluetoothDevice(BluetoothDevice btd, String name, int vol) {
        String deviceName;
        try {
            deviceName = btd.getName();
        } catch (SecurityException e) {
            deviceName = null;
        }
        if (deviceName == null || deviceName.trim().isEmpty()) {
            deviceName = btd.getAddress();
        }
        String displayName = (name != null && !name.trim().isEmpty()) ? name : deviceName;
        this.desc1 = deviceName;
        this.desc2 = FileNameCleaner.cleanFileName(displayName);
        this.mac = btd.getAddress();
        this.setV = true;
        this.defVol = vol;
        this.getLoc = true;
        this.pname = "";
        this.bdevice = "";
        this.wifi = false;
        this.appaction = "";
        this.appdata = "";
        this.apptype = "";
        this.apprestart = false;
        this.appkill = true;
        this.enableTTS = false;
        this.phonev = 10;
        this.setpv = false;
        this.setIcon(R.drawable.car2);
        this.autovol = false;
        this.smsdelay = 6;
        this.volramp = false;
        this.voldelay = 6;
        this.silent = false;
        this.carmode = false;
        this.sleep = false;
    }

    public void setBluetoothDevice(String s1, String s2, String mac, int vol) {
        this.desc1 = s1;
        this.desc2 = FileNameCleaner.cleanFileName(s2);
        this.mac = mac;
        this.setV = true;
        this.defVol = vol;
        this.getLoc = true;
        this.pname = "";
        this.bdevice = "";
        this.wifi = false;
        this.appaction = "";
        this.appdata = "";
        this.apptype = "";
        this.apprestart = false;
        this.appkill = true;
        this.enableTTS = false;
        this.phonev = 10;
        this.setpv = false;
        this.setIcon(R.drawable.car2);
        this.autovol = false;
        this.smsdelay = 6;
        this.volramp = false;
        this.voldelay = 6;
        this.silent = false;
        this.carmode = false;
        this.sleep = false;
    }

    public boolean hasIntent() {
        return this.pname != null || this.appaction != null;
    }

    public boolean isSleep() {
        return sleep;
    }

    public long lsleep() {
        return sleep ? 1 : 0;
    }

    public void setSleep(boolean sleep) {
        this.sleep = sleep;
    }

    public void setSleep(int sleep1) {
        this.sleep = sleep1 > 0;
    }

    public boolean isCarmode() {
        return carmode;
    }

    public long lcarmode() {
        return carmode ? 1 : 0;
    }

    public void setCarmode(boolean carmode) {
        this.carmode = carmode;
    }

    public void setCarmode(int cm) {
        this.carmode = cm > 0;
    }
}
