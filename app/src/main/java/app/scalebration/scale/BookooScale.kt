package app.scalebration.scale

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Connects to the first Bookoo scale in range. Everything runs on the main thread, including the
 * Bluetooth callbacks.
 */
@SuppressLint("MissingPermission") // start() checks the permissions; nothing happens before it.
class BookooScale(private val context: Context) : Scale {

    private val handler = Handler(Looper.getMainLooper())
    private val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter

    private val _state = MutableStateFlow(ScaleState())
    override val state: StateFlow<ScaleState> = _state.asStateFlow()

    private var isStarted = false
    private var isScanning = false
    private var gatt: BluetoothGatt? = null

    override fun start() {
        if (isStarted) return
        if (PERMISSIONS.any { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            _state.value = ScaleState(ScaleStatus.NO_PERMISSION)
            return
        }
        isStarted = true
        context.registerReceiver(bluetoothSwitch, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        search()
    }

    override fun stop() {
        if (!isStarted) return
        isStarted = false
        context.unregisterReceiver(bluetoothSwitch)
        disconnect()
        _state.value = ScaleState()
    }

    override fun tare() {
        if (_state.value.status != ScaleStatus.CONNECTED) return
        val gatt = gatt ?: return
        val command = gatt.characteristic(BookooProtocol.COMMAND) ?: return
        val isSent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(command, BookooProtocol.TARE, command.writeType) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            command.value = BookooProtocol.TARE
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(command)
        }
        if (!isSent) Log.w(TAG, "Tare command was not sent")
    }

    private val bluetoothSwitch = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON -> search()
                BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> {
                    disconnect()
                    _state.value = ScaleState(ScaleStatus.BLUETOOTH_OFF)
                }
            }
        }
    }

    private fun search() {
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner
        if (scanner == null) {
            _state.value = ScaleState(ScaleStatus.BLUETOOTH_OFF)
            return
        }
        if (isScanning || gatt != null) return
        _state.value = ScaleState(ScaleStatus.SEARCHING)
        isScanning = true
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        scanner.startScan(null, settings, scanCallback)
    }

    private fun stopScan() {
        if (!isScanning) return
        isScanning = false
        adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner?.stopScan(scanCallback)
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val name = result.scanRecord?.deviceName ?: result.device.name ?: return
            if (!isScanning || !name.startsWith(BookooProtocol.NAME_PREFIX, ignoreCase = true)) return
            stopScan()
            connect(result.device, isReconnect = false)
        }

        override fun onScanFailed(errorCode: Int) {
            Log.w(TAG, "Scan failed: $errorCode")
            isScanning = false
            // Android blocks apps that start more than five scans in 30 s.
            handler.postDelayed(::search, SCAN_RETRY_MS)
        }
    }

    /** With [isReconnect], Android waits without a time limit until the scale is back in range. */
    @Suppress("DEPRECATION") // The replacement does not exist on Android 12.
    private fun connect(device: BluetoothDevice, isReconnect: Boolean) {
        gatt = device.connectGatt(
            context,
            isReconnect,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE,
            BluetoothDevice.PHY_LE_1M_MASK,
            handler,
        )
    }

    private fun disconnect() {
        handler.removeCallbacksAndMessages(null)
        stopScan()
        gatt?.disconnect()
        gatt?.close()
        gatt = null
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (gatt != this@BookooScale.gatt) return
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.i(TAG, "Disconnected, status $status")
                reconnect(gatt)
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (gatt != this@BookooScale.gatt) return
            val weight = gatt.characteristic(BookooProtocol.WEIGHT)
            val switch = weight?.getDescriptor(NOTIFICATION_SWITCH)
            if (weight == null || switch == null) {
                Log.w(TAG, "Weight not offered, status $status")
                reconnect(gatt)
                return
            }
            gatt.setCharacteristicNotification(weight, true)
            val enable = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(switch, enable)
            } else {
                @Suppress("DEPRECATION")
                switch.value = enable
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(switch)
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (gatt != this@BookooScale.gatt) return
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _state.value = ScaleState(ScaleStatus.CONNECTED)
            } else {
                Log.w(TAG, "Could not subscribe to the weight, status $status")
                reconnect(gatt)
            }
        }

        // Android 13 and later
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) = onPacket(gatt, value)

        // Android 12
        @Deprecated("Deprecated in Java")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) =
            onPacket(gatt, characteristic.value)
    }

    private fun onPacket(gatt: BluetoothGatt, packet: ByteArray) {
        if (gatt != this.gatt) return
        val reading = BookooProtocol.parseReading(packet) ?: return
        _state.value = ScaleState(ScaleStatus.CONNECTED, reading.weightGrams, reading.flowGramsPerSecond)
    }

    private fun reconnect(lost: BluetoothGatt) {
        val device = lost.device
        disconnect()
        _state.value = ScaleState(ScaleStatus.SEARCHING)
        handler.postDelayed({ connect(device, isReconnect = true) }, RECONNECT_DELAY_MS)
    }

    private fun BluetoothGatt.characteristic(uuid: UUID): BluetoothGattCharacteristic? =
        getService(BookooProtocol.SERVICE)?.getCharacteristic(uuid)

    companion object {
        val PERMISSIONS = arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)

        private const val TAG = "BookooScale"
        private const val SCAN_RETRY_MS = 10_000L
        private const val RECONNECT_DELAY_MS = 1_000L

        /** Standard descriptor that turns notifications on. */
        private val NOTIFICATION_SWITCH: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
