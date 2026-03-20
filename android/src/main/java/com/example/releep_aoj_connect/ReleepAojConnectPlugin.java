package com.example.releep_aoj_connect;

import androidx.annotation.NonNull;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;
import io.flutter.plugin.common.MethodChannel.MethodCallHandler;
import io.flutter.plugin.common.MethodChannel.Result;
import io.flutter.plugin.common.EventChannel;

import android.app.Application;
import androidx.lifecycle.Observer;

import com.jeremyliao.liveeventbus.LiveEventBus;
import com.lepu.blepro.ext.BleServiceHelper_Java;
import com.lepu.blepro.event.InterfaceEvent;
import com.lepu.blepro.event.EventMsgConst;
import com.lepu.blepro.ext.aoj20a.TempResult;
import com.lepu.blepro.ext.aoj20a.ErrorResult;
import com.lepu.blepro.ext.aoj20a.DeviceInfo;
import com.lepu.blepro.objs.Bluetooth;

public class ReleepAojConnectPlugin implements FlutterPlugin, MethodCallHandler {
    private MethodChannel methodChannel;
    private EventChannel eventChannel;
    private EventChannel.EventSink eventSink;
    private boolean isObserving = false;
    private Application appContext;
    private java.util.HashMap<String, Bluetooth> scannedDevices = new java.util.HashMap<>();

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding flutterPluginBinding) {
        try {
            appContext = (Application) flutterPluginBinding.getApplicationContext();
            BleServiceHelper_Java.getInstance().initService(appContext);
        } catch (Exception e) {
            e.printStackTrace();
        }

        methodChannel = new MethodChannel(flutterPluginBinding.getBinaryMessenger(), "releep_aoj_connect");
        methodChannel.setMethodCallHandler(this);

        eventChannel = new EventChannel(flutterPluginBinding.getBinaryMessenger(), "releep_aoj_connect_events");
        eventChannel.setStreamHandler(new EventChannel.StreamHandler() {
            @Override
            public void onListen(Object arguments, EventChannel.EventSink events) {
                eventSink = events;
                if (!isObserving) {
                    setupLiveEventBus();
                    isObserving = true;
                }
            }

            @Override
            public void onCancel(Object arguments) {
                eventSink = null;
            }
        });
    }

    @Override
    public void onMethodCall(@NonNull MethodCall call, @NonNull Result result) {
        if (call.method.equals("connect")) {
            String mac = call.argument("mac");
            BleServiceHelper_Java.getInstance().stopScan();
            BleServiceHelper_Java.getInstance().setInterfaces(Bluetooth.MODEL_AOJ20A, true);
            
            Bluetooth lepuDevice = scannedDevices.get(mac);
            if (lepuDevice != null && lepuDevice.getDevice() != null) {
                BleServiceHelper_Java.getInstance().connect(appContext, Bluetooth.MODEL_AOJ20A, lepuDevice.getDevice(), false, false, lepuDevice);
            } else {
                android.bluetooth.BluetoothAdapter adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
                if (adapter != null && mac != null) {
                    try {
                        android.bluetooth.BluetoothDevice device = adapter.getRemoteDevice(mac);
                        BleServiceHelper_Java.getInstance().connect(appContext, Bluetooth.MODEL_AOJ20A, device, false, false, null);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
            result.success(true);
        } else if (call.method.equals("startScan")) {
            scannedDevices.clear();
            BleServiceHelper_Java.getInstance().startScan(Bluetooth.MODEL_AOJ20A, false);
            result.success(true);
        } else if (call.method.equals("stopScan")) {
            BleServiceHelper_Java.getInstance().stopScan();
            result.success(true);
        } else if (call.method.equals("disconnect")) {
            BleServiceHelper_Java.getInstance().disconnect(Bluetooth.MODEL_AOJ20A, false);
            result.success(true);
        } else if (call.method.equals("getFileList")) {
            BleServiceHelper_Java.getInstance().aoj20aGetFileList(Bluetooth.MODEL_AOJ20A);
            result.success(true);
        } else if (call.method.equals("getInfo")) {
            BleServiceHelper_Java.getInstance().aoj20aGetInfo(Bluetooth.MODEL_AOJ20A);
            result.success(true);
        } else {
            result.notImplemented();
        }
    }

    private void setupLiveEventBus() {
        // --- Scan: device found ---
        LiveEventBus.get(EventMsgConst.Discovery.EventDeviceFound, Bluetooth.class)
            .observeForever(device -> {
                if (device != null) {
                    String mac = device.getMacAddr() != null ? device.getMacAddr() : "";
                    if (!mac.isEmpty()) {
                        scannedDevices.put(mac, device);
                    }
                    if (eventSink != null) {
                        String name = device.getName() != null ? device.getName() : "";
                        int rssi = device.getRssi();
                        int model = device.getModel();
                        eventSink.success("SCAN_FOUND|" + name + "|" + mac + "|" + rssi + "|" + model);
                    }
                }
            });

        // --- Temperature real-time data ---
        LiveEventBus.get(InterfaceEvent.AOJ20a.EventAOJ20aTempRtData, InterfaceEvent.class)
            .observeForever(event -> {
                if (eventSink != null && event.getData() instanceof TempResult) {
                    TempResult data = (TempResult) event.getData();
                    // RT_TEMP|temp|mode|modeMess
                    eventSink.success("RT_TEMP|" + data.getTemp() + "|" + data.getMode() + "|" + data.getModeMess());
                }
            });

        // --- Temperature offline list data ---
        LiveEventBus.get(InterfaceEvent.AOJ20a.EventAOJ20aTempList, InterfaceEvent.class)
            .observeForever(event -> {
                if (eventSink != null && event.getData() instanceof java.util.List) {
                    java.util.List<?> list = (java.util.List<?>) event.getData();
                    if (!list.isEmpty() && list.get(list.size() - 1) instanceof TempResult) {
                        // Get the latest temperature from the list
                        TempResult latest = (TempResult) list.get(list.size() - 1);
                        // RT_TEMP|temp|mode|modeMess
                        eventSink.success("RT_TEMP|" + latest.getTemp() + "|" + latest.getMode() + "|" + latest.getModeMess());
                    }
                }
            });

        // --- BLE Connection State ---
        LiveEventBus.get(EventMsgConst.Ble.EventBleDeviceReady, String.class)
            .observeForever(mac -> {
                if (eventSink != null) {
                    eventSink.success("BLE_READY|" + mac);
                }
            });

        // --- AOJ-20A Specific Readiness (Time set) ---
        LiveEventBus.get(InterfaceEvent.AOJ20a.EventAOJ20aSetTime, InterfaceEvent.class)
            .observeForever(event -> {
                if (eventSink != null) {
                    eventSink.success("AOJ_READY|" + event.getModel());
                }
            });

        // --- AOJ-20A Device Info (Battery etc) ---
        LiveEventBus.get(InterfaceEvent.AOJ20a.EventAOJ20aDeviceData, InterfaceEvent.class)
            .observeForever(event -> {
                if (eventSink != null && event.getData() instanceof DeviceInfo) {
                    DeviceInfo data = (DeviceInfo) event.getData();
                    // DEV_INFO|battery|mode|modeMess
                    eventSink.success("DEV_INFO|" + data.getBattery() + "|" + data.getMode() + "|" + data.getModeMess());
                }
            });
            
        LiveEventBus.get(EventMsgConst.Ble.EventBleDeviceDisconnectReason, Object.class)
            .observeForever(reason -> {
                if (eventSink != null) {
                    eventSink.success("BLE_DISCONNECTED|" + reason.toString());
                }
            });

        // --- Temperature error ---
        LiveEventBus.get(InterfaceEvent.AOJ20a.EventAOJ20aTempErrorMsg, InterfaceEvent.class)
            .observeForever(event -> {
                if (eventSink != null && event.getData() instanceof ErrorResult) {
                    ErrorResult data = (ErrorResult) event.getData();
                    eventSink.error("ERR_TEMP", "Error measuring temp", null);
                }
            });
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        methodChannel.setMethodCallHandler(null);
        eventChannel.setStreamHandler(null);
    }
}
