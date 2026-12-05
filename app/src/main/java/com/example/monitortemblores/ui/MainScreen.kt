package com.example.monitortemblores.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.monitortemblores.ui.components.BlePermissionRequester
import com.example.monitortemblores.ui.components.HistorialSection
import com.example.monitortemblores.ui.components.ScanDevicesDialog
import com.example.monitortemblores.ui.components.SpoonHeaderBrand
import com.example.monitortemblores.ui.components.StatusHeaderCard
import com.example.monitortemblores.ui.components.TremorAlertBanner
import com.example.monitortemblores.viewmodel.TremorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TremorViewModel = viewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val currentTremor by viewModel.currentTremor.collectAsState()
    val batteryLevel by viewModel.batteryLevel.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val historyList by viewModel.historyList.collectAsState()
    val filteredHistoryList by viewModel.filteredHistoryList.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val latestAlert by viewModel.latestAlert.collectAsState()
    val showScanDialog by viewModel.showScanDialog.collectAsState()

    BlePermissionRequester(
        onPermissionsGranted = {
            // Permissions granted
        }
    ) { requestPermissions, hasPermissions ->

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { SpoonHeaderBrand() },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // Connection, Live Sensor & Battery Status Header
                    StatusHeaderCard(
                        connectionState = connectionState,
                        currentTremor = currentTremor,
                        batteryLevel = batteryLevel,
                        onStartScan = {
                            if (hasPermissions) {
                                viewModel.startScan()
                            } else {
                                requestPermissions()
                            }
                        },
                        onDisconnect = { viewModel.disconnect() }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tremor Alert Banner (shows when a strong tremor > threshold is received)
                    TremorAlertBanner(
                        event = latestAlert,
                        onDismiss = { viewModel.dismissAlert() }
                    )

                    // "Historial" (History) Section with Filter Chips
                    HistorialSection(
                        historyList = historyList,
                        filteredHistoryList = filteredHistoryList,
                        selectedFilter = selectedFilter,
                        onSelectFilter = { filter -> viewModel.setFilter(filter) },
                        onClearHistory = { viewModel.clearHistory() },
                        onRemoveItem = { id -> viewModel.removeHistoryItem(id) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Scan Devices BLE Dialog
                if (showScanDialog) {
                    ScanDevicesDialog(
                        discoveredDevices = discoveredDevices,
                        isScanning = isScanning,
                        onStartScan = { viewModel.startScan() },
                        onSelectDevice = { address -> viewModel.connectToDevice(address) },
                        onDismiss = {
                            viewModel.stopScan()
                            viewModel.setShowScanDialog(false)
                        }
                    )
                }
            }
        }
    }
}
