package com.tabremote.hid

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

@SuppressLint("MissingPermission")
class BluetoothHidController(
    private val context: Context,
    private val onStatusChanged: (connectedDevice: BluetoothDevice?, statusText: String, isConnected: Boolean) -> Unit,
    private val onHidUnsupported: () -> Unit = {}
) {
    private val prefs = context.getSharedPreferences("tab_remote_prefs", Context.MODE_PRIVATE)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var hidDevice: BluetoothHidDevice? = null
    private var hostDevice: BluetoothDevice? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private var isStarted = false
    private var wasRegisteredOnce = false

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            mainHandler.post {
                if (registered) {
                    wasRegisteredOnce = true
                    onStatusChanged(pluggedDevice, "대기 중: 태블릿 블루투스에서 이 폰을 연결하세요", false)
                    if (pluggedDevice != null) {
                        connectToHost(pluggedDevice)
                    } else {
                        tryAutoReconnectLastHost()
                    }
                } else {
                    onStatusChanged(null, "HID 프로필 비활성 (기기 호환성 확인 필요)", false)
                    if (!wasRegisteredOnce) {
                        onHidUnsupported()
                    }
                }
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            mainHandler.post {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        hostDevice = device
                        prefs.edit().putString("last_host_mac", device.address).apply()
                        onStatusChanged(device, "연결됨: ${device.name ?: device.address}", true)
                    }
                    BluetoothProfile.STATE_CONNECTING -> {
                        onStatusChanged(null, "연결 시도 중: ${device.name ?: device.address}...", false)
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        if (hostDevice?.address == device.address) hostDevice = null
                        onStatusChanged(null, "연결 끊김 — 기기 연결을 눌러 재연결하세요", false)
                    }
                }
            }
        }
    }

    fun start() {
        if (isStarted && hidDevice != null) return
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            onStatusChanged(null, "블루투스가 꺼져 있습니다. 먼저 켜주세요.", false)
            return
        }
        isStarted = true

        val supported = adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = proxy as BluetoothHidDevice
                    val sdp = BluetoothHidDeviceAppSdpSettings(
                        "TabRemote Pro",
                        "Tablet & OTT Wireless Remote",
                        "TabRemote",
                        BluetoothHidDevice.SUBCLASS1_COMBO,
                        HidDescriptor.DESCRIPTOR
                    )
                    val qosOut = BluetoothHidDeviceAppQosSettings(
                        BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                        800, 9, 0, 11250, BluetoothHidDeviceAppQosSettings.MAX
                    )
                    val ok = hidDevice?.registerApp(sdp, null, qosOut, executor, callback) ?: false
                    if (!ok) {
                        mainHandler.post {
                            onStatusChanged(null, "이 기기 펌웨어는 HID 장치를 지원하지 않습니다.", false)
                            onHidUnsupported()
                        }
                    }
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = null
                    hostDevice = null
                    isStarted = false
                }
            }
        }, BluetoothProfile.HID_DEVICE)

        if (!supported) {
            isStarted = false
            onStatusChanged(null, "블루투스 HID 프로필을 사용할 수 없는 기기입니다.", false)
            onHidUnsupported()
        }
    }

    fun stop() {
        isStarted = false
        try {
            hidDevice?.unregisterApp()
            bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
        } catch (_: Exception) {
        }
        hidDevice = null
        hostDevice = null
    }

    private fun tryAutoReconnectLastHost() {
        val lastMac = prefs.getString("last_host_mac", null) ?: return
        val target = getPairedDevices().firstOrNull { it.address == lastMac } ?: return
        connectToHost(target)
    }

    fun getPairedDevices(): List<BluetoothDevice> {
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    fun connectToHost(device: BluetoothDevice) {
        hidDevice?.connect(device)
    }

    fun isConnected(): Boolean = hostDevice != null

    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0, buttons: Int = 0) {
        val host = hostDevice ?: return
        val report = byteArrayOf(
            buttons.toByte(),
            dx.coerceIn(-127, 127).toByte(),
            dy.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte()
        )
        hidDevice?.sendReport(host, HidDescriptor.ID_MOUSE.toInt(), report)
    }

    fun sendMouseClick(buttonMask: Int = 1) {
        sendMouseMove(0, 0, 0, buttonMask)
        mainHandler.postDelayed({ sendMouseMove(0, 0, 0, 0) }, 30)
    }

    fun sendKeyPress(keyCode: Byte, modifier: Byte = 0) {
        val host = hostDevice ?: return
        val downReport = byteArrayOf(modifier, 0, keyCode, 0, 0, 0, 0, 0)
        val upReport = ByteArray(8)
        hidDevice?.sendReport(host, HidDescriptor.ID_KEYBOARD.toInt(), downReport)
        mainHandler.postDelayed({
            hidDevice?.sendReport(host, HidDescriptor.ID_KEYBOARD.toInt(), upReport)
        }, 25)
    }

    fun sendMediaCommand(usage: Int) {
        val host = hostDevice ?: return
        val low = (usage and 0xFF).toByte()
        val high = ((usage shr 8) and 0xFF).toByte()
        hidDevice?.sendReport(host, HidDescriptor.ID_CONSUMER.toInt(), byteArrayOf(low, high))
        mainHandler.postDelayed({
            hidDevice?.sendReport(host, HidDescriptor.ID_CONSUMER.toInt(), byteArrayOf(0, 0))
        }, 35)
    }

    fun sendTextString(text: String, toggleHangulFirst: Boolean = false, submitEnter: Boolean = false, onDone: () -> Unit = {}) {
        val host = hostDevice ?: return
        executor.execute {
            try {
                if (toggleHangulFirst) {
                    sendSyncKey(host, HidDescriptor.KEY_SPACE, HidDescriptor.MOD_LEFT_SHIFT)
                    Thread.sleep(90)
                }

                for (ch in text) {
                    if (HangulQwertyConverter.isHangul(ch)) {
                        val strokes = HangulQwertyConverter.toQwertyStrokes(ch) ?: continue
                        for (s in strokes) {
                            HidDescriptor.charToHidKey(s)?.let { (code, mod) ->
                                sendSyncKey(host, code, mod)
                            }
                        }
                    } else {
                        HidDescriptor.charToHidKey(ch)?.let { (code, mod) ->
                            sendSyncKey(host, code, mod)
                        }
                    }
                }

                if (submitEnter) {
                    Thread.sleep(40)
                    sendSyncKey(host, HidDescriptor.KEY_ENTER, 0)
                }
            } finally {
                mainHandler.post { onDone() }
            }
        }
    }

    private fun sendSyncKey(host: BluetoothDevice, keyCode: Byte, modifier: Byte) {
        hidDevice?.sendReport(host, HidDescriptor.ID_KEYBOARD.toInt(), byteArrayOf(modifier, 0, keyCode, 0, 0, 0, 0, 0))
        Thread.sleep(18)
        hidDevice?.sendReport(host, HidDescriptor.ID_KEYBOARD.toInt(), ByteArray(8))
        Thread.sleep(18)
    }
}
