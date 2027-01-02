package com.fuelpulse.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fuelpulse.app.model.FillUpEntry
import com.fuelpulse.app.tracking.RideTrackerBus
import com.fuelpulse.app.ui.screens.AddFillUpSheet
import com.fuelpulse.app.ui.screens.DashboardScreen
import com.fuelpulse.app.ui.screens.GarageScreen
import com.fuelpulse.app.ui.screens.HistoryScreen
import com.fuelpulse.app.ui.screens.RideTrackerScreen
import com.fuelpulse.app.ui.screens.ServiceScreen
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.AsphaltSurface
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary

private enum class FuelTab(val label: String) {
    DASHBOARD("Home"),
    FUEL_LOG("Fuel"),
    SERVICE("Service"),
    RIDE("Ride"),
    GARAGE("Garage")
}

@Composable
fun FuelPulseApp(vm: FuelViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val liveRide by RideTrackerBus.state.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(FuelTab.DASHBOARD) }
    var historyInitialSection by remember { mutableStateOf(com.fuelpulse.app.ui.screens.FuelHistorySection.LOGS) }
    var historySectionKey by remember { mutableStateOf(0) }
    var showFillSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FillUpEntry?>(null) }
    var showBgLocationDialog by remember { mutableStateOf(false) }
    var pendingManualStart by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.sendTestWarning()
    }

    val startTrackingWithOptionalBgPrompt = { manual: Boolean ->
        if (manual) vm.startManualRide() else vm.setAutoTrackingEnabled(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasBg = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasBg && !manual) {
                showBgLocationDialog = true
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            startTrackingWithOptionalBgPrompt(pendingManualStart)
        }
    }

    val requestLocationAndStart = { manual: Boolean ->
        pendingManualStart = manual
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine) {
            startTrackingWithOptionalBgPrompt(manual)
        } else {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            locationLauncher.launch(perms)
        }
    }

    val triggerTestNotification = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.sendTestWarning()
        }
    }

    val exportCsv = {
        val csv = vm.buildCsvReport()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "FuelPulse Log - ${state.analytics.vehicle.name}")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Export Fuel Log (CSV)"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBg)
    ) {
        if (state.vehicles.isEmpty()) {
            CircularProgressIndicator(
                color = FuelAmber,
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        val bottomPad = PaddingValues(bottom = 96.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (tab) {
                FuelTab.DASHBOARD -> {
                    val liveOdoKm = if (liveRide.isRidingDetected) {
                        val pendingKm = (liveRide.currentTripKm - liveRide.flushedTripKm).coerceAtLeast(0.0)
                        state.analytics.currentOdometerKm + pendingKm
                    } else {
                        state.analytics.currentOdometerKm
                    }
                    DashboardScreen(
                        vehicles = state.vehicles,
                        activeVehicleId = state.activeVehicleId,
                        analytics = state.analytics,
                        liveOdometerKm = liveOdoKm,
                        liveRiding = liveRide.isRidingDetected,
                        liveTripKm = liveRide.currentTripKm,
                        hinglish = state.hinglish,
                        hasSampleData = state.hasSampleData,
                        onSelectVehicle = vm::selectVehicle,
                        onAddFillUpClick = {
                            editingEntry = null
                            showFillSheet = true
                        },
                        onOpenServiceTab = { tab = FuelTab.SERVICE },
                        onUpdateOdometer = vm::updateCurrentOdometer,
                        onUpdateMileage = vm::updateManualMileage,
                        onOpenMonthlySpend = {
                            historyInitialSection = com.fuelpulse.app.ui.screens.FuelHistorySection.MONTHLY
                            historySectionKey++
                            tab = FuelTab.FUEL_LOG
                        },
                        onResetDemoData = vm::resetDemoData,
                        onTestWarning = triggerTestNotification,
                        bottomPadding = bottomPad
                    )
                }

                FuelTab.FUEL_LOG -> HistoryScreen(
                    vehicleName = state.analytics.vehicle.name,
                    items = state.analytics.historyWithMileage,
                    hinglish = state.hinglish,
                    initialSection = historyInitialSection,
                    sectionTriggerKey = historySectionKey,
                    onEditEntry = { entry ->
                        editingEntry = entry
                        showFillSheet = true
                    },
                    onDeleteEntry = vm::deleteEntry,
                    onExportCsv = exportCsv,
                    onClearAll = vm::clearHistoryForActiveVehicle,
                    bottomPadding = bottomPad
                )

                FuelTab.SERVICE -> ServiceScreen(
                    analytics = state.analytics,
                    serviceLogs = state.serviceLogsForActiveVehicle,
                    hinglish = state.hinglish,
                    onAddService = vm::addServiceLog,
                    onUpdateService = vm::updateServiceLog,
                    onDeleteService = vm::deleteServiceLog,
                    bottomPadding = bottomPad
                )

                FuelTab.RIDE -> {
                    val liveOdoKm = if (liveRide.isRidingDetected) {
                        val pendingKm = (liveRide.currentTripKm - liveRide.flushedTripKm).coerceAtLeast(0.0)
                        state.analytics.currentOdometerKm + pendingKm
                    } else {
                        state.analytics.currentOdometerKm
                    }
                    RideTrackerScreen(
                        vehicleName = state.analytics.vehicle.name,
                        currentOdometerKm = liveOdoKm,
                        dailyKmUsed = state.analytics.dailyKmUsed,
                        dailyKmFromGps = state.analytics.dailyKmFromGps,
                        todayTrackedKm = state.analytics.todayTrackedKm,
                        autoTrackingEnabled = state.autoTrackingEnabled,
                        liveState = liveRide,
                        trips = state.tripsForActiveVehicle,
                        hinglish = state.hinglish,
                        onToggleAutoTracking = { enable ->
                            if (enable) requestLocationAndStart(false) else vm.setAutoTrackingEnabled(false)
                        },
                        onStartManualRide = { requestLocationAndStart(true) },
                        onSaveTripNow = vm::saveActiveRideNow,
                        onDiscardTrip = vm::discardActiveRide,
                        onDeleteTrip = vm::deleteTrip,
                        bottomPadding = bottomPad
                    )
                }

                FuelTab.GARAGE -> GarageScreen(
                    vehicles = state.vehicles,
                    activeVehicleId = state.activeVehicleId,
                    remindersEnabled = state.remindersEnabled,
                    hinglish = state.hinglish,
                    hasSampleData = state.hasSampleData,
                    onSelectVehicle = vm::selectVehicle,
                    onAddVehicle = { name, type, tank, warnKm, daily, price, sk, sm, avgKmpl ->
                        vm.addVehicle(name, type, tank, warnKm, daily, price, sk, sm, avgKmpl)
                    },
                    onUpdateVehicle = vm::updateVehicle,
                    onDeleteVehicle = vm::deleteVehicle,
                    onToggleReminders = vm::setRemindersEnabled,
                    onToggleHinglish = vm::setHinglish,
                    onResetDemoData = vm::resetDemoData,
                    onTestWarning = triggerTestNotification,
                    bottomPadding = bottomPad
                )
            }
        }

        NavigationBar(
            containerColor = AsphaltSurface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        ) {
            val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = FuelAmber,
                selectedTextColor = FuelAmber,
                indicatorColor = FuelAmber.copy(alpha = 0.14f),
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary
            )
            NavigationBarItem(
                selected = tab == FuelTab.DASHBOARD,
                onClick = { tab = FuelTab.DASHBOARD },
                icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Home") },
                label = { Text(FuelTab.DASHBOARD.label) },
                colors = navColors
            )
            NavigationBarItem(
                selected = tab == FuelTab.FUEL_LOG,
                onClick = { tab = FuelTab.FUEL_LOG },
                icon = { Icon(Icons.Rounded.LocalGasStation, contentDescription = "Fuel") },
                label = { Text(FuelTab.FUEL_LOG.label) },
                colors = navColors
            )
            NavigationBarItem(
                selected = tab == FuelTab.SERVICE,
                onClick = { tab = FuelTab.SERVICE },
                icon = { Icon(Icons.Rounded.Build, contentDescription = "Service") },
                label = { Text(FuelTab.SERVICE.label) },
                colors = navColors
            )
            NavigationBarItem(
                selected = tab == FuelTab.RIDE,
                onClick = { tab = FuelTab.RIDE },
                icon = { Icon(Icons.Rounded.GpsFixed, contentDescription = "Ride") },
                label = { Text(FuelTab.RIDE.label) },
                colors = navColors
            )
            NavigationBarItem(
                selected = tab == FuelTab.GARAGE,
                onClick = { tab = FuelTab.GARAGE },
                icon = { Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = "Garage") },
                label = { Text(FuelTab.GARAGE.label) },
                colors = navColors
            )
        }

        if (showFillSheet) {
            AddFillUpSheet(
                analytics = state.analytics,
                editingEntry = editingEntry,
                hinglish = state.hinglish,
                onDismiss = {
                    showFillSheet = false
                    editingEntry = null
                },
                onSave = { ts, odo, liters, totalPrice, full, note ->
                    val target = editingEntry
                    if (target != null) {
                        vm.updateFillUp(target.id, ts, odo, liters, totalPrice, full, note)
                    } else {
                        vm.addFillUp(ts, odo, liters, totalPrice, full, note)
                    }
                    showFillSheet = false
                    editingEntry = null
                }
            )
        }

        if (showBgLocationDialog) {
            AlertDialog(
                onDismissRequest = { showBgLocationDialog = false },
                containerColor = AsphaltCardHigh,
                title = {
                    Text(
                        text = if (state.hinglish) "Screen Off par bhi Auto Track?" else "Track With Screen Off?",
                        color = TextPrimary
                    )
                },
                text = {
                    Text(
                        text = if (state.hinglish) {
                            "Agar aap chahte ho ki phone jeb mein/screen off ho tab bhi ride apne aap detect ho, toh Settings → Permissions → Location mein 'Allow all the time' select karo."
                        } else {
                            "To automatically detect rides while your phone is locked in your pocket, select 'Allow all the time' under App Settings → Permissions → Location."
                        },
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBgLocationDialog = false
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                    ) { Text("Open Settings") }
                },
                dismissButton = {
                    TextButton(onClick = { showBgLocationDialog = false }) {
                        Text(if (state.hinglish) "Later" else "Not now", color = TextSecondary)
                    }
                }
            )
        }
    }
}
