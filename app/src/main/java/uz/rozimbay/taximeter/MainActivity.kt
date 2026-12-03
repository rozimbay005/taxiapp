package uz.rozimbay.taximeter

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import uz.rozimbay.taximeter.model.AppTab
import uz.rozimbay.taximeter.notifications.OrderNotifier
import uz.rozimbay.taximeter.service.TaximeterForegroundService
import uz.rozimbay.taximeter.state.LocationGuard
import uz.rozimbay.taximeter.state.NotificationGuard
import uz.rozimbay.taximeter.state.TaximeterViewModel
import uz.rozimbay.taximeter.ui.ActiveTripScreen
import uz.rozimbay.taximeter.ui.LoginScreen
import uz.rozimbay.taximeter.ui.OrdersScreen
import uz.rozimbay.taximeter.ui.ProfileScreen
import uz.rozimbay.taximeter.ui.ReceiptDialog
import uz.rozimbay.taximeter.ui.TaxiPalette

class MainActivity : ComponentActivity() {

    private val viewModel: TaximeterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TaximeterAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun TaximeterAppRoot(viewModel: TaximeterViewModel) {
    val context = LocalContext.current
    val activity = context as? MainActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val liveServiceState by TaximeterForegroundService.liveState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var hasLocationPerm by remember {
        mutableStateOf(LocationGuard.hasForegroundLocationPermission(context))
    }
    var hasNotificationPerm by remember {
        mutableStateOf(NotificationGuard.hasNotificationPermission(context))
    }
    var gpsEnabled by remember {
        mutableStateOf(LocationGuard.isGpsEnabled(context))
    }

    val backgroundPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val gpsResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        gpsEnabled = LocationGuard.isGpsEnabled(context)
    }

    val initialPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val locGranted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) ||
            LocationGuard.hasForegroundLocationPermission(context)

        hasLocationPerm = locGranted
        hasNotificationPerm = NotificationGuard.hasNotificationPermission(context)
        gpsEnabled = LocationGuard.isGpsEnabled(context)

        if (hasNotificationPerm) {
            OrderNotifier.ensureChannel(context)
        }

        if (locGranted && !gpsEnabled && activity != null) {
            LocationGuard.promptEnableGps(
                activity = activity,
                resolutionLauncher = { senderReq ->
                    gpsResolutionLauncher.launch(senderReq)
                },
                onFallbackSettings = {}
            )
        }

        if (locGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !LocationGuard.hasBackgroundLocationPermission(context)
        ) {
            backgroundPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }

    LaunchedEffect(Unit) {
        val permsToRequest = buildList {
            if (!LocationGuard.hasForegroundLocationPermission(context)) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationGuard.hasNotificationPermission(context)
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (permsToRequest.isNotEmpty()) {
            initialPermissionsLauncher.launch(permsToRequest.toTypedArray())
        } else if (!LocationGuard.isGpsEnabled(context) && activity != null) {
            LocationGuard.promptEnableGps(
                activity = activity,
                resolutionLauncher = { gpsResolutionLauncher.launch(it) },
                onFallbackSettings = { LocationGuard.openLocationSettings(context) }
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocationPerm = LocationGuard.hasForegroundLocationPermission(context)
                hasNotificationPerm = NotificationGuard.hasNotificationPermission(context)
                gpsEnabled = LocationGuard.isGpsEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Login bo'lgandan keyin haydovchining joriy GPS nuqtasini olib turish uchun fon xizmatini ishga tushirish
    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn && uiState.activeOrder == null) {
            TaximeterForegroundService.startOrUpdate(
                context = context,
                baseFare = uiState.tariff.minFare,
                perKmRate = uiState.tariff.perKmRate,
                freeWaitSeconds = uiState.tariff.freeWaitSeconds,
                perWaitMinuteRate = uiState.tariff.perWaitMinuteRate,
                isDriving = false,
                isWaiting = false,
                resetTrip = false
            )
        }
    }

    LaunchedEffect(liveServiceState) {
        if (liveServiceState.isServiceRunning) {
            viewModel.syncFromBackgroundService(
                distanceKm = liveServiceState.distanceKm,
                totalWaitSeconds = liveServiceState.totalWaitSeconds,
                waitExtraSum = liveServiceState.waitExtraSum,
                currentFareSum = liveServiceState.currentFareSum,
                driverLat = liveServiceState.lastLat,
                driverLng = liveServiceState.lastLng
            )
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    if (!hasLocationPerm || !hasNotificationPerm) {
        PermissionGateScreen(
            hasLocation = hasLocationPerm,
            hasNotification = hasNotificationPerm,
            onRequestPermissions = {
                val reqs = mutableListOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    reqs.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                initialPermissionsLauncher.launch(reqs.toTypedArray())
            },
            onOpenNotificationSettings = {
                NotificationGuard.openAppNotificationSettings(context)
            }
        )
        return
    }

    if (!gpsEnabled) {
        GpsRequiredScreen(
            onEnableGps = {
                if (activity != null) {
                    LocationGuard.promptEnableGps(
                        activity = activity,
                        resolutionLauncher = { gpsResolutionLauncher.launch(it) },
                        onFallbackSettings = { LocationGuard.openLocationSettings(context) }
                    )
                } else {
                    LocationGuard.openLocationSettings(context)
                }
            }
        )
        return
    }

    if (!uiState.isLoggedIn) {
        LoginScreen(
            isLoading = uiState.isLoading,
            errorMessage = uiState.statusMessage,
            onLoginClick = { plate, pass ->
                viewModel.login(plate, pass)
            }
        )
        return
    }

    uiState.lastReceipt?.let { receipt ->
        ReceiptDialog(
            receipt = receipt,
            onDismiss = { viewModel.dismissReceipt() }
        )
    }

    Scaffold(
        containerColor = TaxiPalette.BgDark,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (uiState.activeOrder == null) {
                NavigationBar(
                    containerColor = TaxiPalette.CardBg,
                    contentColor = TaxiPalette.TextPrimary
                ) {
                    NavigationBarItem(
                        selected = uiState.currentTab == AppTab.ORDERS,
                        onClick = { viewModel.selectTab(AppTab.ORDERS) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.LocalTaxi,
                                contentDescription = "Buyurtmalar"
                            )
                        },
                        label = { Text("Buyurtmalar") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TaxiPalette.Emerald,
                            selectedTextColor = TaxiPalette.Emerald,
                            indicatorColor = TaxiPalette.Emerald.copy(alpha = 0.15f),
                            unselectedIconColor = TaxiPalette.TextMuted,
                            unselectedTextColor = TaxiPalette.TextMuted
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.currentTab == AppTab.PROFILE,
                        onClick = { viewModel.selectTab(AppTab.PROFILE) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profil"
                            )
                        },
                        label = { Text("Profil") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TaxiPalette.Emerald,
                            selectedTextColor = TaxiPalette.Emerald,
                            indicatorColor = TaxiPalette.Emerald.copy(alpha = 0.15f),
                            unselectedIconColor = TaxiPalette.TextMuted,
                            unselectedTextColor = TaxiPalette.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.activeOrder != null) {
                ActiveTripScreen(
                    order = uiState.activeOrder,
                    tariff = uiState.tariff,
                    tripStage = uiState.tripStage,
                    isDrivingActive = uiState.isDrivingActive,
                    isWaitButtonEnabled = uiState.isWaitButtonEnabled,
                    isWaitingNow = uiState.isWaitingNow,
                    distanceKm = uiState.distanceKm,
                    totalWaitSeconds = uiState.totalWaitSeconds,
                    waitExtraSum = uiState.waitExtraSum,
                    currentFareSum = uiState.currentFareSum,
                    onArrivedSlided = {
                        viewModel.onArrivedSlided()
                        val ord = uiState.activeOrder ?: return@ActiveTripScreen
                        TaximeterForegroundService.startOrUpdate(
                            context = context,
                            baseFare = maxOf(ord.baseOrderSum, uiState.tariff.minFare),
                            perKmRate = uiState.tariff.perKmRate,
                            freeWaitSeconds = uiState.tariff.freeWaitSeconds,
                            perWaitMinuteRate = uiState.tariff.perWaitMinuteRate,
                            isDriving = false,
                            isWaiting = false,
                            resetTrip = true
                        )
                    },
                    onDriveOrPauseClicked = {
                        val willDrive = !uiState.isDrivingActive
                        viewModel.onDriveOrPauseClicked()
                        val ord = uiState.activeOrder ?: return@ActiveTripScreen
                        TaximeterForegroundService.startOrUpdate(
                            context = context,
                            baseFare = maxOf(ord.baseOrderSum, uiState.tariff.minFare),
                            perKmRate = uiState.tariff.perKmRate,
                            freeWaitSeconds = uiState.tariff.freeWaitSeconds,
                            perWaitMinuteRate = uiState.tariff.perWaitMinuteRate,
                            isDriving = willDrive,
                            isWaiting = false
                        )
                    },
                    onWaitClicked = {
                        val willWait = !uiState.isWaitingNow
                        viewModel.onWaitClicked()
                        val ord = uiState.activeOrder ?: return@ActiveTripScreen
                        TaximeterForegroundService.startOrUpdate(
                            context = context,
                            baseFare = maxOf(ord.baseOrderSum, uiState.tariff.minFare),
                            perKmRate = uiState.tariff.perKmRate,
                            freeWaitSeconds = uiState.tariff.freeWaitSeconds,
                            perWaitMinuteRate = uiState.tariff.perWaitMinuteRate,
                            isDriving = false,
                            isWaiting = willWait
                        )
                    },
                    onFinishTripSlided = {
                        TaximeterForegroundService.stopService(context)
                        viewModel.finishTripSlided()
                    }
                )
            } else {
                when (uiState.currentTab) {
                    AppTab.ORDERS, AppTab.ACTIVE_TRIP -> {
                        OrdersScreen(
                            driver = uiState.driver,
                            orders = uiState.orders,
                            isLoading = uiState.isLoading,
                            onRefresh = { viewModel.refreshOrders() },
                            onAcceptOrder = { selectedOrder ->
                                viewModel.acceptOrder(selectedOrder)
                                TaximeterForegroundService.startOrUpdate(
                                    context = context,
                                    baseFare = selectedOrder.baseOrderSum,
                                    perKmRate = uiState.tariff.perKmRate,
                                    freeWaitSeconds = uiState.tariff.freeWaitSeconds,
                                    perWaitMinuteRate = uiState.tariff.perWaitMinuteRate,
                                    isDriving = false,
                                    isWaiting = false,
                                    resetTrip = true
                                )
                            }
                        )
                    }
                    AppTab.PROFILE -> {
                        ProfileScreen(
                            driver = uiState.driver,
                            earnings = uiState.earnings,
                            completedOrders = uiState.completedOrders,
                            showMyOrdersScreen = uiState.showMyOrdersScreen,
                            showPasswordDialog = uiState.showPasswordDialog,
                            notificationsEnabled = uiState.notificationsEnabled,
                            onOpenMyOrders = { viewModel.openMyOrders(it) },
                            onOpenPasswordDialog = { viewModel.openPasswordDialog(it) },
                            onToggleNotifications = { viewModel.toggleNotifications(it) },
                            onChangePassword = { oldP, newP -> viewModel.changePassword(oldP, newP) },
                            onLogout = {
                                TaximeterForegroundService.stopService(context)
                                viewModel.logout()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionGateScreen(
    hasLocation: Boolean,
    hasNotification: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Ruxsatlar talab qilinadi",
            color = TaxiPalette.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = buildString {
                if (!hasLocation) append("• GPS va fon lokatsiyasi (masofa va safarni hisoblash uchun)\n")
                if (!hasNotification) append("• Bildirishnomalar (yangi buyurtmalar va fon taksimetr uchun)")
            },
            color = TaxiPalette.TextMuted,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRequestPermissions,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TaxiPalette.Emerald,
                contentColor = Color(0xFF07090E)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Ruxsat berish", fontWeight = FontWeight.Bold)
        }
        if (!hasNotification) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenNotificationSettings,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TaxiPalette.CardElevated,
                    contentColor = TaxiPalette.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Bildirishnoma sozlamalarini ochish")
            }
        }
    }
}

@Composable
private fun GpsRequiredScreen(onEnableGps: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaxiPalette.BgDark)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GPS o'chirilgan!",
            color = TaxiPalette.Amber,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Taksimetr ishlashi uchun qurilmada GPS ni yoqing. GPS o'chirilgan holda buyurtma olish va masofa hisoblash mumkin emas.",
            color = TaxiPalette.TextMuted,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onEnableGps,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TaxiPalette.Amber,
                contentColor = Color(0xFF07090E)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("GPS ni yoqish", fontWeight = FontWeight.Bold)
        }
    }
}
