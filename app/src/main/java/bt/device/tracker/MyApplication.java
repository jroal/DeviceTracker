package bt.device.tracker;

import android.app.Application;

public class MyApplication extends Application {

    public static final String APP_NAME = "Device Tracker";
    private DeviceDB deviceDB;

    @Override
    public void onCreate() {
        super.onCreate();
        this.deviceDB = new DeviceDB(this);
    }

    @Override
    public void onTerminate() {
        if (this.deviceDB != null && this.deviceDB.getDb() != null && this.deviceDB.getDb().isOpen()) {
            this.deviceDB.getDb().close();
        }
        super.onTerminate();
    }

    public DeviceDB getDeviceDB() {
        if (this.deviceDB == null || this.deviceDB.getDb() == null || !this.deviceDB.getDb().isOpen()) {
            this.deviceDB = new DeviceDB(this);
        }
        return this.deviceDB;
    }
}
