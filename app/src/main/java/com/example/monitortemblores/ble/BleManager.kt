package com.example.monitortemblores.ble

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
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.monitortemblores.model.BleConnectionState
import com.example.monitortemblores.model.DiscoveredBleDevice
import com.example.monitortemblores.model.TremorEvent
import com.example.monitortemblores.model.TremorIntensity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

class BleManager(private val context: Context) {

    companion object {
        private const val TAG = "BleManager"

        // Búsqueda interna Bluetooth por UUIDs y Nombre
        val SERVICE_UUID: UUID = UUID.fromString("4fa86750-1fb5-459e-8fcc-c5c9c331914b")
        val CHARACTERISTIC_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")
        val CCCD_DESCRIPTOR_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        // Umbral fino de detección para temblores de mano (0.15 g)
        const val DETECTION_THRESHOLD = 0.15f

        // Ventana de acumulación de 10 segundos y tiempo de calma de 3 segundos
        const val SUMMARY_WINDOW_MS = 10000L
        const val CALM_TIMEOUT_MS = 3000L

        private const val PREFS_NAME = "tremor_sessions_prefs"
        private const val PREFS_KEY_HISTORY = "saved_history_json"
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Variables acumuladoras de la ventana de 10 segundos
    private var windowStartTime = 0L
    private var windowPeakTremor = 0.0f
    private var lastAboveThresholdTime = 0L

    // State flows expuestos para la interfaz
    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _currentTremor = MutableStateFlow<Float>(0.0f)
    val currentTremor: StateFlow<Float> = _currentTremor.asStateFlow()

    private val _batteryLevel = MutableStateFlow<Int>(100)
    val batteryLevel: StateFlow<Int> = _batteryLevel.asStateFlow()

    private val _historyList = MutableStateFlow<List<TremorEvent>>(emptyList())
    val historyList: StateFlow<List<TremorEvent>> = _historyList.asStateFlow()

    private val _latestAlert = MutableStateFlow<TremorEvent?>(null)
    val latestAlert: StateFlow<TremorEvent?> = _latestAlert.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredBleDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredBleDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private var scanRunnable: Runnable? = null

    init {
        // Cargar historial persistido al iniciar
        _historyList.value = loadHistoryFromPrefs()
    }

    private fun saveHistoryToPrefs(list: List<TremorEvent>) {
        try {
            val array = JSONArray()
            list.forEach { array.put(it.toJson()) }
            prefs.edit().putString(PREFS_KEY_HISTORY, array.toString()).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error al guardar historial en SharedPreferences: ${e.localizedMessage}")
        }
    }

    private fun loadHistoryFromPrefs(): List<TremorEvent> {
        val list = mutableListOf<TremorEvent>()
        try {
            val rawJson = prefs.getString(PREFS_KEY_HISTORY, null) ?: return emptyList()
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(TremorEvent.fromJson(obj))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al cargar historial de SharedPreferences: ${e.localizedMessage}")
        }
        return list
    }

    // Callback de escaneo Bluetooth
    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val scanRecord = result.scanRecord
            val rawName = device.name ?: scanRecord?.deviceName
            val displayName = if (!rawName.isNullOrBlank()) rawName else "Dispositivo sin nombre (${device.address})"

            val isTargetDevice = displayName.contains("MANU_ESP", ignoreCase = true) ||
                    (scanRecord?.serviceUuids?.any { it.uuid == SERVICE_UUID } == true)

            val newDevice = DiscoveredBleDevice(
                name = displayName,
                address = device.address,
                rssi = result.rssi,
                isEsp32 = isTargetDevice
            )

            val currentList = _discoveredDevices.value.toMutableList()
            val existingIndex = currentList.indexOfFirst { it.address == device.address }
            if (existingIndex >= 0) {
                currentList[existingIndex] = newDevice
            } else {
                currentList.add(newDevice)
            }
            _discoveredDevices.value = currentList.sortedByDescending { it.isEsp32 }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Bluetooth Scan failed with error code: $errorCode")
            _isScanning.value = false
            handler.post {
                Toast.makeText(context, "Error al iniciar escaneo de dispositivos: $errorCode", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkPermissionsBeforeScan(): Boolean {
        val missingPermissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add("Escaneo Inalámbrico")
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add("Conexión de Dispositivo")
            }
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            missingPermissions.add("Ubicación de Dispositivo")
        }

        if (missingPermissions.isNotEmpty()) {
            val message = "Faltan permisos: ${missingPermissions.joinToString(", ")}"
            Log.w(TAG, message)
            handler.post {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
            return false
        }
        return true
    }

    @SuppressLint("MissingPermission")
    fun startScan(timeoutMs: Long = 12000) {
        if (!checkPermissionsBeforeScan()) return

        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            Toast.makeText(context, "Bluetooth desactivado. Por favor enciéndelo.", Toast.LENGTH_SHORT).show()
            return
        }

        bluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner ?: return

        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        try {
            val scanSettings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()

            bluetoothLeScanner?.startScan(null, scanSettings, scanCallback)

            scanRunnable?.let { handler.removeCallbacks(it) }
            scanRunnable = Runnable { stopScan() }
            handler.postDelayed(scanRunnable!!, timeoutMs)
        } catch (e: Exception) {
            Log.e(TAG, "Exception in startScan: ${e.localizedMessage}")
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (_isScanning.value) {
            try {
                if (bluetoothLeScanner != null && bluetoothAdapter?.isEnabled == true) {
                    bluetoothLeScanner?.stopScan(scanCallback)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception in stopScan: ${e.localizedMessage}")
            }
            _isScanning.value = false
            scanRunnable?.let { handler.removeCallbacks(it) }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) return

        stopScan()
        _connectionState.value = BleConnectionState.Connecting

        try {
            val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(address)
            bluetoothGatt?.close()
            @Suppress("DEPRECATION")
            bluetoothGatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to device $address: ${e.localizedMessage}")
            _connectionState.value = BleConnectionState.Error("No se pudo conectar: ${e.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
            bluetoothGatt = null
        } catch (e: Exception) {
            Log.e(TAG, "Error during disconnect: ${e.localizedMessage}")
        }
        _connectionState.value = BleConnectionState.Disconnected
        _batteryLevel.value = 100
        _currentTremor.value = 0.0f
        // Reiniciar la ventana en curso sin guardarla
        windowStartTime = 0L
        windowPeakTremor = 0.0f
        lastAboveThresholdTime = 0L
    }

    fun clearHistory() {
        _historyList.value = emptyList()
        _latestAlert.value = null
        saveHistoryToPrefs(emptyList())
        windowStartTime = 0L
        windowPeakTremor = 0.0f
        lastAboveThresholdTime = 0L
    }

    fun removeHistoryItem(id: String) {
        _historyList.update { list ->
            val updated = list.filter { it.id != id }
            saveHistoryToPrefs(updated)
            updated
        }
    }

    fun dismissAlert() {
        _latestAlert.value = null
    }

    // Callbacks GATT
    private val gattCallback = object : BluetoothGattCallback() {

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val deviceAddress = gatt.device.address
            val friendlyName = "Estabilizador de Mano"

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.i(TAG, "GATT Connected to $friendlyName ($deviceAddress)")
                handler.post {
                    _connectionState.value = BleConnectionState.Connected(friendlyName, deviceAddress)
                }
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.i(TAG, "GATT Disconnected")
                gatt.close()
                handler.post {
                    _connectionState.value = BleConnectionState.Disconnected
                    _batteryLevel.value = 100
                    _currentTremor.value = 0.0f
                    // Reiniciar ventana activa sin guardar tramos incompletos
                    windowStartTime = 0L
                    windowPeakTremor = 0.0f
                    lastAboveThresholdTime = 0L
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "onServicesDiscovered failed with status: $status")
                return
            }

            val manuService = gatt.getService(SERVICE_UUID)
            if (manuService != null) {
                val manuChar = manuService.getCharacteristic(CHARACTERISTIC_UUID)
                if (manuChar != null) {
                    gatt.setCharacteristicNotification(manuChar, true)

                    val descriptor = manuChar.getDescriptor(CCCD_DESCRIPTOR_UUID)
                    if (descriptor != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(descriptor)
                        }
                        Log.i(TAG, "CCCD descriptor write initiated successfully for notifications")
                    } else {
                        Log.e(TAG, "CCCD Descriptor $CCCD_DESCRIPTOR_UUID not found!")
                    }
                } else {
                    Log.e(TAG, "Characteristic $CHARACTERISTIC_UUID not found")
                }
            } else {
                Log.e(TAG, "Service $SERVICE_UUID not found")
            }
        }

        @Deprecated("Deprecated in Java / API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            val rawString = characteristic.getStringValue(0)?.trim()
                ?: @Suppress("DEPRECATION") (characteristic.value?.let { String(it, StandardCharsets.UTF_8).trim() } ?: "")
            Log.i(TAG, "onCharacteristicChanged (Legacy): $rawString")
            processRawNotification(rawString)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            val rawString = String(value, StandardCharsets.UTF_8).trim()
            Log.i(TAG, "onCharacteristicChanged (API 33+): $rawString")
            processRawNotification(rawString)
        }
    }

    // Procesamiento de notificaciones con acumulador de ventana de 10 segundos
    private fun processRawNotification(raw: String) {
        if (raw.isBlank()) return

        handler.post {
            try {
                var temblorFloat = 0.0f
                var bateriaInt: Int? = null

                if (raw.contains(",")) {
                    val parts = raw.split(",")
                    temblorFloat = parts[0].trim().toFloatOrNull() ?: 0.0f
                    if (parts.size > 1) {
                        bateriaInt = parts[1].trim().toIntOrNull()
                    }
                } else {
                    temblorFloat = raw.toFloatOrNull() ?: 0.0f
                }

                // 1. Actualizar el valor instantáneo en vivo siempre
                _currentTremor.update { temblorFloat }

                // 2. Actualizar batería si está disponible
                if (bateriaInt != null) {
                    _batteryLevel.update { bateriaInt.coerceIn(0, 100) }
                }

                val now = System.currentTimeMillis()

                // 3. Acumulador de ventana para el historial
                if (temblorFloat >= DETECTION_THRESHOLD) {
                    lastAboveThresholdTime = now
                    if (windowStartTime == 0L) {
                        // Iniciar nueva ventana de 10 segundos
                        windowStartTime = now
                        windowPeakTremor = temblorFloat
                    } else {
                        // Acumular el pico máximo alcanzado durante la ventana
                        windowPeakTremor = maxOf(windowPeakTremor, temblorFloat)
                    }
                }

                // 4. Evaluar si la ventana activa debe cerrarse
                if (windowStartTime > 0L) {
                    val windowTimePassed = now - windowStartTime
                    val calmTimePassed = now - lastAboveThresholdTime

                    val shouldClose = (windowTimePassed >= SUMMARY_WINDOW_MS) ||
                            (temblorFloat < DETECTION_THRESHOLD && calmTimePassed >= CALM_TIMEOUT_MS)

                    if (shouldClose) {
                        val durationSec = ((lastAboveThresholdTime - windowStartTime) / 1000L)
                            .toInt()
                            .coerceAtLeast(1)

                        val roundedPeak = String.format(Locale.US, "%.2f", windowPeakTremor).toDouble()
                        val intensity = TremorIntensity.fromMagnitude(roundedPeak)

                        val event = TremorEvent(
                            magnitude = roundedPeak,
                            intensity = intensity,
                            peakAcceleration = roundedPeak,
                            durationSeconds = durationSec,
                            sensorId = "Estabilizador",
                            notes = "Episodio de temblor (${intensity.label})"
                        )

                        _historyList.update { current ->
                            val updatedList = listOf(event) + current
                            saveHistoryToPrefs(updatedList)
                            updatedList
                        }

                        if (intensity == TremorIntensity.FUERTE) {
                            _latestAlert.update { event }
                        }

                        // Reiniciar ventana
                        windowStartTime = 0L
                        windowPeakTremor = 0.0f
                        lastAboveThresholdTime = 0L

                        Log.d(TAG, "Ventana de 10s cerrada. Pico: $roundedPeak g, Duración: ${durationSec}s")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing notification '$raw': ${e.localizedMessage}")
            }
        }
    }
}
