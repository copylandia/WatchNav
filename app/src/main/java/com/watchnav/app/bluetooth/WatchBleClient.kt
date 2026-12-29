package com.watchnav.app.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque
import java.util.UUID

@SuppressLint("MissingPermission")
object WatchBleClient {
    val serviceUuid = UUID.fromString("b89e0001-6e7d-4c50-9e9a-57415443484e")
    val navigationUuid = UUID.fromString("b89e0002-6e7d-4c50-9e9a-57415443484e")
    data class Device(val address: String, val name: String)
    // connected is null until the user asks for devices already connected to the phone.
    data class State(val scanning: Boolean = false, val devices: List<Device> = emptyList(),
        val connected: List<Device>? = null, val status: String = "Disconnected")
    private val mutableState = MutableStateFlow(State())
    val state = mutableState.asStateFlow()
    private val main = Handler(Looper.getMainLooper())
    private var scanner: BluetoothLeScanner? = null
    private var gatt: BluetoothGatt? = null
    private var characteristic: BluetoothGattCharacteristic? = null
    private val packets = ArrayDeque<ByteArray>()
    private var writing = false
    private var writeId = 0
    private var pending: String? = null
    private var latest: String? = null
    private var scanGeneration = 0
    fun permissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31)
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun permitted(context: Context) = permissions().all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }
    private fun status(message: String) { mutableState.value = mutableState.value.copy(status = message) }
    private fun adapter(context: Context) = context.getSystemService(BluetoothManager::class.java)?.adapter
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            main.post {
                if (!mutableState.value.scanning) return@post
                try {
                    val device = Device(result.device.address, result.device.name ?: "Unnamed BLE device")
                    val devices = mutableState.value.devices
                    if (devices.none { it.address == device.address })
                        mutableState.value = mutableState.value.copy(devices = devices + device)
                } catch (_: SecurityException) { status("Bluetooth permission revoked") }
            }
        }
        override fun onScanFailed(errorCode: Int) {
            main.post { stopScan(); status("Scan failed ($errorCode)") }
        }
    }
    fun scan(context: Context) {
        if (!permitted(context)) { status("Bluetooth permission required"); return }
        stopScan()
        try {
            val a = adapter(context)
            if (a == null || !a.isEnabled) { status("Enable Bluetooth to scan"); return }
            scanner = a.bluetoothLeScanner
            val s = scanner ?: run { status("BLE scanning unavailable"); return }
            mutableState.value = mutableState.value.copy(scanning = true, devices = emptyList(), status = "Scanning nearby devices")
            val generation = ++scanGeneration
            s.startScan(scanCallback)
            main.postDelayed({ if (generation == scanGeneration) stopScan() }, 15000)
        } catch (_: SecurityException) { stopScan(); status("Bluetooth permission revoked") }
        catch (_: IllegalStateException) { stopScan(); status("Bluetooth unavailable") }
    }
    // Lists BLE links held by any app on the phone, such as a watch companion app. These rarely advertise, so scans miss them.
    fun findConnected(context: Context) {
        mutableState.value = mutableState.value.copy(connected = null)
        if (!permitted(context)) { status("Bluetooth permission required"); return }
        try {
            val manager = context.getSystemService(BluetoothManager::class.java)
            if (manager?.adapter?.isEnabled != true) { status("Enable Bluetooth to see connected devices"); return }
            val connected = manager.getConnectedDevices(BluetoothProfile.GATT)
                .map { Device(it.address, it.name ?: "Unnamed BLE device") }.distinctBy { it.address }
            mutableState.value = mutableState.value.copy(connected = connected)
        } catch (_: SecurityException) { status("Bluetooth permission revoked") }
    }
    fun stopScan() {
        scanGeneration++
        try { scanner?.stopScan(scanCallback) } catch (_: SecurityException) { }
        scanner = null
        mutableState.value = mutableState.value.copy(scanning = false)
    }
    fun connect(context: Context, address: String) {
        if (!permitted(context)) { status("Bluetooth permission required"); return }
        stopScan()
        disconnect()
        try {
            val a = adapter(context) ?: run { status("Bluetooth unavailable"); return }
            if (!a.isEnabled) { status("Enable Bluetooth to connect"); return }
            status("Connecting")
            gatt = a.getRemoteDevice(address).connectGatt(context.applicationContext, false, callback, BluetoothDevice.TRANSPORT_LE)
            val connection = gatt
            if (connection == null) status("Connection could not start")
            main.postDelayed({
                if (gatt === connection && characteristic == null && connection != null)
                    fail("Connection timed out")
            }, 20000)
        } catch (_: SecurityException) { status("Bluetooth permission revoked") }
        catch (_: IllegalArgumentException) { status("Invalid device address") }
        catch (_: IllegalStateException) { status("Bluetooth unavailable") }
    }
    fun disconnect() {
        val old = gatt
        gatt = null
        characteristic = null
        packets.clear()
        writing = false
        pending = null
        try { old?.disconnect() } catch (_: SecurityException) { }
        old?.close()
        status("Disconnected")
    }
    private fun fail(message: String) { disconnect(); status(message) }
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, code: Int, newState: Int) {
            main.post {
                if (g !== gatt) return@post
                if (code != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED)
                    fail("Disconnected (GATT $code)")
                else if (newState == BluetoothProfile.STATE_CONNECTED) {
                    status("Discovering services")
                    try { if (!g.discoverServices()) fail("Service discovery failed") }
                    catch (_: SecurityException) { fail("Bluetooth permission revoked") }
                }
            }
        }
        override fun onServicesDiscovered(g: BluetoothGatt, code: Int) {
            main.post {
                if (g !== gatt) return@post
                val c = if (code == BluetoothGatt.GATT_SUCCESS) g.getService(serviceUuid)?.getCharacteristic(navigationUuid) else null
                if (c == null || c.properties and BluetoothGattCharacteristic.PROPERTY_WRITE == 0)
                    fail("WatchNav writable service not found")
                else {
                    characteristic = c
                    status("Connected to WatchNav service")
                    latest?.let { send(it) }
                }
            }
        }
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, code: Int) {
            main.post {
                if (g !== gatt || c.uuid != navigationUuid) return@post
                writing = false
                if (code != BluetoothGatt.GATT_SUCCESS) fail("Navigation write failed ($code)")
                else writeNext()
            }
        }
    }
    // Called on the main thread. Coalesce updates while a message is in flight.
    fun send(message: String?) {
        latest = message
        if (characteristic == null || message == null) return
        pending = message
        if (!writing && packets.isEmpty()) writeNext()
    }
    private fun writeNext() {
        val g = gatt ?: return
        val c = characteristic ?: return
        if (packets.isEmpty()) {
            val message = pending ?: return
            pending = null
            val frames = try { NavigationFrames.encode(message) }
            catch (_: IllegalArgumentException) { status("Navigation message too long"); return }
            packets.addAll(frames)
        }
        val packet = packets.removeFirst()
        try {
            writing = true
            val started = if (Build.VERSION.SDK_INT >= 33)
                g.writeCharacteristic(c, packet, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothStatusCodes.SUCCESS
            else {
                @Suppress("DEPRECATION")
                c.value = packet
                @Suppress("DEPRECATION")
                g.writeCharacteristic(c)
            }
            if (!started) { fail("Navigation write could not start"); return }
            val id = ++writeId
            main.postDelayed({ if (g === gatt && writing && id == writeId) fail("Navigation write timed out") }, 10000)
        } catch (_: SecurityException) { fail("Bluetooth permission revoked") }
        catch (_: IllegalStateException) { fail("Navigation write failed") }
    }
}
