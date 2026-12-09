package org.xiaoyekotlin.camptest;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanSettings;
import android.location.Location;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;

import java.util.List;

/** Hook 验证用最小目标 App：每 2 秒打印定位/网络环境，供 adb logcat 抓取。 */
public class TestActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView tv;
    private BluetoothLeScanner bleScanner;
    private int bleCount = 0;
    private String bleFirst = "-";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tv = new TextView(this);
        tv.setTextSize(14f);
        tv.setPadding(40, 120, 40, 40);
        setContentView(tv);
        tv.setText("Kewu Hook Test\nwaiting...");
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter != null) {
                bleScanner = adapter.getBluetoothLeScanner();
                if (bleScanner != null) {
                    bleScanner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), bleCallback);
                }
            }
        } catch (Throwable t) {
            Log.w("KewuHookTest", "ble start fail " + t);
        }
        handler.post(tick);
    }

    private final ScanCallback bleCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, android.bluetooth.le.ScanResult result) {
            bleCount++;
            if ("-".equals(bleFirst)) {
                bleFirst = result.getDevice().getAddress() + " rssi=" + result.getRssi();
            }
        }
    };

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            StringBuilder msg = new StringBuilder();
            try {
                LocationManager lm = getSystemService(LocationManager.class);
                Location loc = null;
                try { loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER); } catch (Throwable ignored) {}
                if (loc == null) {
                    try { loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER); } catch (Throwable ignored) {}
                }
                if (loc == null) {
                    msg.append("loc=null");
                } else {
                    boolean mock = false;
                    try { mock = loc.isFromMockProvider(); } catch (Throwable ignored) {}
                    msg.append(String.format(java.util.Locale.US,
                            "loc=%.6f,%.6f spd=%.2f brg=%.1f acc=%.1f mock=%s prov=%s",
                            loc.getLatitude(), loc.getLongitude(), loc.getSpeed(),
                            loc.getBearing(), loc.getAccuracy(), mock, loc.getProvider()));
                }

                WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                WifiInfo info = null;
                try { info = wm.getConnectionInfo(); } catch (Throwable ignored) {}
                msg.append("\nwifi=").append(info == null ? "null"
                        : info.getSSID() + "/" + info.getBSSID() + " rssi=" + info.getRssi() + " freq=" + info.getFrequency());
                List<ScanResult> scan = null;
                try { scan = wm.getScanResults(); } catch (Throwable ignored) {}
                msg.append("\nble=").append(bleCount).append(" first=").append(bleFirst);
                msg.append("\nscan=").append(scan == null ? -1 : scan.size());
                if (scan != null && !scan.isEmpty()) {
                    msg.append(" first=").append(scan.get(0).SSID).append("/").append(scan.get(0).BSSID);
                }
            } catch (Throwable t) {
                msg.append("ex=").append(t);
            }
            tv.setText(msg);
            for (String line : msg.toString().split("\n")) Log.i("KewuHookTest", line);
            handler.postDelayed(this, 2000);
        }
    };
}
