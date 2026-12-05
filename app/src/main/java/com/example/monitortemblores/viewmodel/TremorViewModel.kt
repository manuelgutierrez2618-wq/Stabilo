package com.example.monitortemblores.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitortemblores.ble.BleManager
import com.example.monitortemblores.model.BleConnectionState
import com.example.monitortemblores.model.DiscoveredBleDevice
import com.example.monitortemblores.model.TremorEvent
import com.example.monitortemblores.model.TremorFilter
import com.example.monitortemblores.model.TremorIntensity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class TremorViewModel(application: Application) : AndroidViewModel(application) {

    // Instancia única compartida de BleManager
    val bleManager = BleManager(application.applicationContext)

    // Delegación directa de estados de BleManager
    val connectionState: StateFlow<BleConnectionState> = bleManager.connectionState
    val currentTremor: StateFlow<Float> = bleManager.currentTremor
    val batteryLevel: StateFlow<Int> = bleManager.batteryLevel
    val historyList: StateFlow<List<TremorEvent>> = bleManager.historyList
    val latestAlert: StateFlow<TremorEvent?> = bleManager.latestAlert
    val discoveredDevices: StateFlow<List<DiscoveredBleDevice>> = bleManager.discoveredDevices
    val isScanning: StateFlow<Boolean> = bleManager.isScanning

    // Filtro por intensidad seleccionado
    private val _selectedFilter = MutableStateFlow<TremorFilter>(TremorFilter.TODOS)
    val selectedFilter: StateFlow<TremorFilter> = _selectedFilter.asStateFlow()

    // Lista del historial filtrada dinámicamente
    val filteredHistoryList: StateFlow<List<TremorEvent>> = combine(
        historyList,
        selectedFilter
    ) { list, filter ->
        when (filter) {
            TremorFilter.TODOS -> list
            TremorFilter.LEVE -> list.filter { it.intensity == TremorIntensity.LEVE }
            TremorFilter.MODERADO -> list.filter { it.intensity == TremorIntensity.MODERADO }
            TremorFilter.FUERTE -> list.filter { it.intensity == TremorIntensity.FUERTE }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Diálogo de escaneo
    private val _showScanDialog = MutableStateFlow(false)
    val showScanDialog: StateFlow<Boolean> = _showScanDialog.asStateFlow()

    fun setFilter(filter: TremorFilter) {
        _selectedFilter.value = filter
    }

    fun startScan() {
        bleManager.startScan()
        _showScanDialog.value = true
    }

    fun stopScan() {
        bleManager.stopScan()
    }

    fun connectToDevice(address: String) {
        bleManager.connectToDevice(address)
        _showScanDialog.value = false
    }

    fun disconnect() {
        bleManager.disconnect()
    }

    fun clearHistory() {
        bleManager.clearHistory()
    }

    fun removeHistoryItem(id: String) {
        bleManager.removeHistoryItem(id)
    }

    fun dismissAlert() {
        bleManager.dismissAlert()
    }

    fun setShowScanDialog(show: Boolean) {
        _showScanDialog.value = show
    }
}
