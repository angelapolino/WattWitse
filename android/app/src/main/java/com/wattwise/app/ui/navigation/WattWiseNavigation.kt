package com.wattwise.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.TenantAccountStatus
import com.wattwise.app.ui.components.BottomNavTab
import com.wattwise.app.ui.components.WattWiseBottomBar
import com.wattwise.app.ui.screens.AddEditRoomScreen
import com.wattwise.app.ui.screens.AddEditTenantScreen
import com.wattwise.app.ui.screens.BillBreakdownScreen
import com.wattwise.app.ui.screens.BillDetailsScreen
import com.wattwise.app.ui.screens.BillingHistoryScreen
import com.wattwise.app.ui.screens.CameraMeterScannerScreen
import com.wattwise.app.ui.screens.DashboardScreen
import com.wattwise.app.ui.screens.ElectricityRateSettingsScreen
import com.wattwise.app.ui.screens.GeneralSettingsScreen
import com.wattwise.app.ui.screens.LoginScreen
import com.wattwise.app.ui.screens.ManualMeterReadingScreen
import com.wattwise.app.ui.screens.MeterReadingMethodScreen
import com.wattwise.app.ui.screens.OwnerAccountSetupScreen
import com.wattwise.app.ui.screens.PaymentHistoryScreen
import com.wattwise.app.ui.screens.PaymentRecordingScreen
import com.wattwise.app.ui.screens.ReadingConfirmationScreen
import com.wattwise.app.ui.screens.ReceiptPreviewScreen
import com.wattwise.app.ui.screens.RoomDetailsScreen
import com.wattwise.app.ui.screens.RoomManagementScreen
import com.wattwise.app.ui.screens.TenantManagementScreen
import com.wattwise.app.ui.screens.WattWiseAssistantScreen
import com.wattwise.app.ui.screens.WelcomeScreen
import com.wattwise.app.ui.theme.WarmAlabaster
import com.wattwise.app.viewmodel.AssistantViewModel
import com.wattwise.app.viewmodel.MainSessionViewModel
import com.wattwise.app.viewmodel.ManagementViewModel
import com.wattwise.app.viewmodel.ReadingFlowViewModel

object Routes {
    const val WELCOME = "welcome"
    const val OWNER_SETUP = "owner_setup"
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val ROOM_LIST = "room_list"
    const val ROOM_EDIT = "room_edit/{roomId}"
    const val ROOM_DETAILS = "room_details/{roomId}"
    const val TENANT_LIST = "tenant_list"
    const val TENANT_EDIT = "tenant_edit/{tenantId}"
    const val READING_METHOD = "reading_method"
    const val READING_METHOD_FOR_ROOM = "reading_method/{roomId}"
    const val CAMERA_SCANNER = "camera_scanner"
    const val MANUAL_READING = "manual_reading"
    const val READING_CONFIRMATION = "reading_confirmation"
    const val BILL_BREAKDOWN = "bill_breakdown"
    const val BILLING_HISTORY = "billing_history"
    const val BILL_DETAILS = "bill_details/{billId}"
    const val PAYMENT_RECORDING = "payment_recording/{billId}"
    const val PAYMENT_HISTORY = "payment_history/{billId}"
    const val RECEIPT_PREVIEW = "receipt_preview/{billId}"
    const val ASSISTANT = "assistant"
    const val RATE_SETTINGS = "rate_settings"
    const val GENERAL_SETTINGS = "general_settings"

    fun roomEdit(roomId: Long = 0L) = "room_edit/$roomId"
    fun roomDetails(roomId: Long) = "room_details/$roomId"
    fun tenantEdit(tenantId: Long = 0L) = "tenant_edit/$tenantId"
    fun readingMethodForRoom(roomId: Long) = "reading_method/$roomId"
    fun billDetails(billId: Long) = "bill_details/$billId"
    fun paymentRecording(billId: Long) = "payment_recording/$billId"
    fun paymentHistory(billId: Long) = "payment_history/$billId"
    fun receiptPreview(billId: Long) = "receipt_preview/$billId"
}

@Composable
fun WattWiseAppNavHost(
    sessionVm: MainSessionViewModel = viewModel(),
    managementVm: ManagementViewModel = viewModel(),
    readingVm: ReadingFlowViewModel = viewModel(),
    assistantVm: AssistantViewModel = viewModel()
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val sessionLoggedInState by sessionVm.sessionLoggedInState.collectAsStateWithLifecycle()
    val authState by sessionVm.authState.collectAsStateWithLifecycle()
    val owner by sessionVm.owner.collectAsStateWithLifecycle()
    val boardingHouse by sessionVm.boardingHouse.collectAsStateWithLifecycle()
    val statusMessage by managementVm.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            managementVm.clearStatusMessage()
        }
    }

    if (sessionLoggedInState == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmAlabaster)
        )
        return
    }

    val isLoggedIn = sessionLoggedInState == true
    val fixedStartDestination = remember {
        if (isLoggedIn) Routes.DASHBOARD else Routes.WELCOME
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: fixedStartDestination

    LaunchedEffect(isLoggedIn, currentRoute) {
        if (isLoggedIn && currentRoute == Routes.WELCOME) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateSingleTop(route: String) {
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val bottomBarRoutes = remember {
        setOf(
            Routes.DASHBOARD,
            Routes.READING_METHOD,
            Routes.RATE_SETTINGS,
            Routes.ASSISTANT,
            Routes.BILLING_HISTORY
        )
    }
    val showBottomBar = isLoggedIn && currentRoute in bottomBarRoutes

    Scaffold(
        containerColor = WarmAlabaster,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                WattWiseBottomBar(
                    currentRoute = currentRoute,
                    onSelectTab = { tab ->
                        if (currentRoute == tab.route) return@WattWiseBottomBar
                        if (tab == BottomNavTab.HOME) {
                            val popped = navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                            if (!popped) {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            val poppedToDashboard = navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                            if (poppedToDashboard) {
                                navController.navigate(tab.route) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = fixedStartDestination,
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(120)) },
                popEnterTransition = { fadeIn(animationSpec = tween(150)) },
                popExitTransition = { fadeOut(animationSpec = tween(120)) }
            ) {
                composable(Routes.WELCOME) {
                    WelcomeScreen(
                        hasExistingOwner = authState.hasExistingOwner,
                        onGetStarted = {
                            sessionVm.clearError()
                            navigateSingleTop(Routes.OWNER_SETUP)
                        },
                        onGoToLogin = {
                            sessionVm.clearError()
                            navigateSingleTop(Routes.LOGIN)
                        }
                    )
                }

                composable(Routes.OWNER_SETUP) {
                    OwnerAccountSetupScreen(
                        authState = authState,
                        onBack = { navController.popBackStack() },
                        onSubmit = { name, id, pass, house, addr, rate ->
                            sessionVm.setupAccount(name, id, pass, house, addr, rate) {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                composable(Routes.LOGIN) {
                    LoginScreen(
                        authState = authState,
                        defaultIdentifier = owner?.emailOrUsername ?: "",
                        onBack = { navController.popBackStack() },
                        onLogin = { id, pass ->
                            sessionVm.login(id, pass) {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onGoToSetup = {
                            sessionVm.clearError()
                            navigateSingleTop(Routes.OWNER_SETUP)
                        }
                    )
                }

                composable(Routes.DASHBOARD) {
                    val stats by managementVm.dashboardStats.collectAsStateWithLifecycle()
                    val bills by managementVm.bills.collectAsStateWithLifecycle()
                    DashboardScreen(
                        ownerName = owner?.fullName ?: "Owner",
                        boardingHouseName = boardingHouse?.name ?: "Boarding House Tenants",
                        stats = stats,
                        recentBills = bills,
                        onOpenRooms = { navigateSingleTop(Routes.ROOM_LIST) },
                        onOpenTenants = { navigateSingleTop(Routes.TENANT_LIST) },
                        onOpenSettings = { navigateSingleTop(Routes.GENERAL_SETTINGS) },
                        onManualEntry = { navigateSingleTop(Routes.READING_METHOD) },
                        onScanMeter = { navigateSingleTop(Routes.READING_METHOD) },
                        onOpenRates = { navigateSingleTop(Routes.RATE_SETTINGS) },
                        onOpenBillDetails = { id -> navController.navigate(Routes.billDetails(id)) },
                        onOpenAllBills = { navigateSingleTop(Routes.BILLING_HISTORY) }
                    )
                }

                composable(Routes.ROOM_LIST) {
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    val tenants by managementVm.tenants.collectAsStateWithLifecycle()
                    val bills by managementVm.bills.collectAsStateWithLifecycle()
                    RoomManagementScreen(
                        rooms = rooms,
                        tenants = tenants,
                        bills = bills,
                        onBack = { navController.popBackStack() },
                        onAddRoom = { navController.navigate(Routes.roomEdit(0L)) },
                        onOpenRoomDetails = { id -> navController.navigate(Routes.roomDetails(id)) },
                        onEditRoom = { id -> navController.navigate(Routes.roomEdit(id)) }
                    )
                }

                composable(
                    route = Routes.ROOM_EDIT,
                    arguments = listOf(navArgument("roomId") { type = NavType.LongType })
                ) { entry ->
                    val roomId = entry.arguments?.getLong("roomId") ?: 0L
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    val existing = rooms.firstOrNull { it.roomId == roomId }
                    AddEditRoomScreen(
                        existingRoom = existing,
                        onBack = { navController.popBackStack() },
                        onSave = { roomEntity ->
                            managementVm.saveRoom(roomEntity) { navController.popBackStack() }
                        },
                        onDeleteOrArchive = if (existing != null) {
                            { id -> managementVm.deleteOrArchiveRoom(id) { navController.popBackStack() } }
                        } else null
                    )
                }

                composable(
                    route = Routes.ROOM_DETAILS,
                    arguments = listOf(navArgument("roomId") { type = NavType.LongType })
                ) { entry ->
                    val roomId = entry.arguments?.getLong("roomId") ?: 0L
                    val tenants by managementVm.tenants.collectAsStateWithLifecycle()
                    val room by remember(roomId) { managementVm.observeRoom(roomId) }.collectAsStateWithLifecycle()
                    val roomReadings by remember(roomId) { managementVm.observeReadingsForRoom(roomId) }.collectAsStateWithLifecycle()
                    val roomBills by remember(roomId) { managementVm.observeBillsForRoom(roomId) }.collectAsStateWithLifecycle()
                    val assignedTenants = tenants.filter {
                        it.roomId == roomId && it.accountStatus == TenantAccountStatus.ACTIVE
                    }

                    RoomDetailsScreen(
                        room = room,
                        assignedTenants = assignedTenants,
                        readings = roomReadings,
                        bills = roomBills,
                        onBack = { navController.popBackStack() },
                        onEditRoom = { id -> navController.navigate(Routes.roomEdit(id)) },
                        onRecordReading = { id -> navController.navigate(Routes.readingMethodForRoom(id)) },
                        onOpenBillDetails = { id -> navController.navigate(Routes.billDetails(id)) }
                    )
                }

                composable(Routes.TENANT_LIST) {
                    val tenants by managementVm.tenants.collectAsStateWithLifecycle()
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    val bills by managementVm.bills.collectAsStateWithLifecycle()
                    TenantManagementScreen(
                        tenants = tenants,
                        rooms = rooms,
                        bills = bills,
                        onBack = { navController.popBackStack() },
                        onAddTenant = { navController.navigate(Routes.tenantEdit(0L)) },
                        onEditTenant = { id -> navController.navigate(Routes.tenantEdit(id)) },
                        onOpenBillDetails = { id -> navController.navigate(Routes.billDetails(id)) }
                    )
                }

                composable(
                    route = Routes.TENANT_EDIT,
                    arguments = listOf(navArgument("tenantId") { type = NavType.LongType })
                ) { entry ->
                    val tenantId = entry.arguments?.getLong("tenantId") ?: 0L
                    val tenants by managementVm.tenants.collectAsStateWithLifecycle()
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    val existing = tenants.firstOrNull { it.tenantId == tenantId }
                    val tenantBills by remember(tenantId) { managementVm.observeBillsForTenant(tenantId) }.collectAsStateWithLifecycle()

                    AddEditTenantScreen(
                        existingTenant = existing,
                        rooms = rooms,
                        tenantBills = tenantBills,
                        onBack = { navController.popBackStack() },
                        onSave = { entity ->
                            managementVm.saveTenant(entity) { navController.popBackStack() }
                        },
                        onRemoveTenant = if (existing != null) {
                            { id -> managementVm.removeTenant(id) { navController.popBackStack() } }
                        } else null,
                        onOpenBillDetails = { id -> navController.navigate(Routes.billDetails(id)) }
                    )
                }

                composable(Routes.READING_METHOD) {
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    MeterReadingMethodScreen(
                        rooms = rooms,
                        selectedRoomId = null,
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onAddRoom = { navController.navigate(Routes.roomEdit(0L)) },
                        onStartCameraScan = { room ->
                            readingVm.selectRoomAndMethod(room, CaptureMethod.OCR)
                            navigateSingleTop(Routes.CAMERA_SCANNER)
                        },
                        onUploadGalleryPhoto = { room, uri ->
                            readingVm.selectRoomAndProcessGalleryUri(room, uri)
                            navigateSingleTop(Routes.CAMERA_SCANNER)
                        },
                        onStartManualEntry = { room ->
                            readingVm.selectRoomAndMethod(room, CaptureMethod.MANUAL)
                            navigateSingleTop(Routes.MANUAL_READING)
                        }
                    )
                }

                composable(
                    route = Routes.READING_METHOD_FOR_ROOM,
                    arguments = listOf(navArgument("roomId") { type = NavType.LongType })
                ) { entry ->
                    val roomId = entry.arguments?.getLong("roomId") ?: 0L
                    val rooms by managementVm.rooms.collectAsStateWithLifecycle()
                    MeterReadingMethodScreen(
                        rooms = rooms,
                        selectedRoomId = roomId,
                        onBack = { navController.popBackStack() },
                        onAddRoom = { navController.navigate(Routes.roomEdit(0L)) },
                        onStartCameraScan = { room ->
                            readingVm.selectRoomAndMethod(room, CaptureMethod.OCR)
                            navigateSingleTop(Routes.CAMERA_SCANNER)
                        },
                        onUploadGalleryPhoto = { room, uri ->
                            readingVm.selectRoomAndProcessGalleryUri(room, uri)
                            navigateSingleTop(Routes.CAMERA_SCANNER)
                        },
                        onStartManualEntry = { room ->
                            readingVm.selectRoomAndMethod(room, CaptureMethod.MANUAL)
                            navigateSingleTop(Routes.MANUAL_READING)
                        }
                    )
                }

                composable(Routes.CAMERA_SCANNER) {
                    val readingFlowState by readingVm.state.collectAsStateWithLifecycle()
                    CameraMeterScannerScreen(
                        flowState = readingFlowState,
                        onBack = { navController.popBackStack() },
                        onImageCapturedForOcr = { uri, fromCamera ->
                            readingVm.processCapturedImage(uri, focusOnCenterGuide = fromCamera)
                        },
                        onAnalyzeLiveFrame = { bitmap -> readingVm.analyzeLiveScannerFrame(bitmap) },
                        onUseLiveReading = { reading, candidates, rawText ->
                            readingVm.applyLiveDetectedReading(reading, candidates, rawText)
                            navigateSingleTop(Routes.READING_CONFIRMATION)
                        },
                        onRescanWithAi = { readingVm.rescanCapturedImageWithAi() },
                        onProceedToConfirm = { navigateSingleTop(Routes.READING_CONFIRMATION) },
                        onSwitchToManual = { navigateSingleTop(Routes.MANUAL_READING) }
                    )
                }

                composable(Routes.MANUAL_READING) {
                    val readingFlowState by readingVm.state.collectAsStateWithLifecycle()
                    ManualMeterReadingScreen(
                        flowState = readingFlowState,
                        onBack = { navController.popBackStack() },
                        onUpdateDraft = { curr, period, rollover, max ->
                            readingVm.updateReadingDraft(
                                currentReading = curr,
                                billingPeriod = period,
                                isRollover = rollover,
                                rolloverMax = max
                            )
                        },
                        onContinueToConfirm = {
                            if (readingVm.validateAndPrepareConfirmation()) {
                                navigateSingleTop(Routes.READING_CONFIRMATION)
                            }
                        }
                    )
                }

                composable(Routes.READING_CONFIRMATION) {
                    val readingFlowState by readingVm.state.collectAsStateWithLifecycle()
                    ReadingConfirmationScreen(
                        flowState = readingFlowState,
                        onBack = { navController.popBackStack() },
                        onUpdateReading = { curr, period ->
                            readingVm.updateReadingDraft(currentReading = curr, billingPeriod = period)
                        },
                        onConfirmReading = {
                            if (readingVm.validateAndPrepareConfirmation()) {
                                navigateSingleTop(Routes.BILL_BREAKDOWN)
                            }
                        }
                    )
                }

                composable(Routes.BILL_BREAKDOWN) {
                    val readingFlowState by readingVm.state.collectAsStateWithLifecycle()
                    BillBreakdownScreen(
                        flowState = readingFlowState,
                        onBack = { navController.popBackStack() },
                        onUpdateAdjustments = { rate, charges, discounts, notes ->
                            readingVm.updateReadingDraft(
                                rate = rate,
                                charges = charges,
                                discounts = discounts,
                                notes = notes
                            )
                        },
                        onFinalizeAndSaveBill = {
                            readingVm.confirmAndSaveBill { billId ->
                                navController.navigate(Routes.billDetails(billId)) {
                                    popUpTo(Routes.DASHBOARD)
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                composable(Routes.BILLING_HISTORY) {
                    val bills by managementVm.bills.collectAsStateWithLifecycle()
                    BillingHistoryScreen(
                        bills = bills,
                        onBack = null,
                        onOpenBillDetails = { id -> navController.navigate(Routes.billDetails(id)) },
                        onDeleteBill = { id -> managementVm.deleteBillHistory(id) },
                        onClearAllHistory = { managementVm.clearAllBillingHistory() }
                    )
                }

                composable(
                    route = Routes.BILL_DETAILS,
                    arguments = listOf(navArgument("billId") { type = NavType.LongType })
                ) { entry ->
                    val billId = entry.arguments?.getLong("billId") ?: 0L
                    val bill by remember(billId) { managementVm.observeBill(billId) }.collectAsStateWithLifecycle()
                    val payments by remember(billId) { managementVm.observePaymentsForBill(billId) }.collectAsStateWithLifecycle()

                    BillDetailsScreen(
                        bill = bill,
                        payments = payments,
                        onBack = { navController.popBackStack() },
                        onRecordPayment = { id -> navController.navigate(Routes.paymentRecording(id)) },
                        onOpenPaymentHistory = { id -> navController.navigate(Routes.paymentHistory(id)) },
                        onOpenReceiptPreview = { id -> navController.navigate(Routes.receiptPreview(id)) },
                        onDeleteBill = { id ->
                            managementVm.deleteBillHistory(id) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(
                    route = Routes.PAYMENT_RECORDING,
                    arguments = listOf(navArgument("billId") { type = NavType.LongType })
                ) { entry ->
                    val billId = entry.arguments?.getLong("billId") ?: 0L
                    val bill by remember(billId) { managementVm.observeBill(billId) }.collectAsStateWithLifecycle()

                    PaymentRecordingScreen(
                        bill = bill,
                        onBack = { navController.popBackStack() },
                        onSubmitPayment = { id, amt, date, notes, cb ->
                            managementVm.recordPayment(id, amt, date, notes, cb)
                        }
                    )
                }

                composable(
                    route = Routes.PAYMENT_HISTORY,
                    arguments = listOf(navArgument("billId") { type = NavType.LongType })
                ) { entry ->
                    val billId = entry.arguments?.getLong("billId") ?: 0L
                    val bill by remember(billId) { managementVm.observeBill(billId) }.collectAsStateWithLifecycle()
                    val payments by remember(billId) { managementVm.observePaymentsForBill(billId) }.collectAsStateWithLifecycle()

                    PaymentHistoryScreen(
                        bill = bill,
                        payments = payments,
                        onBack = { navController.popBackStack() },
                        onRecordPayment = { id -> navController.navigate(Routes.paymentRecording(id)) },
                        onDeletePayment = { pid -> managementVm.deletePaymentTransaction(pid) }
                    )
                }

                composable(
                    route = Routes.RECEIPT_PREVIEW,
                    arguments = listOf(navArgument("billId") { type = NavType.LongType })
                ) { entry ->
                    val billId = entry.arguments?.getLong("billId") ?: 0L
                    val bill by remember(billId) { managementVm.observeBill(billId) }.collectAsStateWithLifecycle()
                    val payments by remember(billId) { managementVm.observePaymentsForBill(billId) }.collectAsStateWithLifecycle()

                    ReceiptPreviewScreen(
                        boardingHouseName = boardingHouse?.name ?: "WattWise Boarding House",
                        bill = bill,
                        latestPayment = payments.firstOrNull(),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ASSISTANT) {
                    val chatMessages by assistantVm.messages.collectAsStateWithLifecycle()
                    val chatLoading by assistantVm.isLoading.collectAsStateWithLifecycle()
                    val chatOnline by assistantVm.isOnline.collectAsStateWithLifecycle()
                    val chatError by assistantVm.lastError.collectAsStateWithLifecycle()
                    WattWiseAssistantScreen(
                        messages = chatMessages,
                        isLoading = chatLoading,
                        isOnline = chatOnline,
                        lastError = chatError,
                        onBack = null,
                        onRefreshConnectivity = { assistantVm.refreshConnectivity() },
                        onSendMessage = { prompt -> assistantVm.sendMessage(prompt) },
                        onRetry = { assistantVm.retryLast() },
                        onClearChat = { assistantVm.clearConversation() }
                    )
                }

                composable(Routes.RATE_SETTINGS) {
                    val settings by managementVm.settings.collectAsStateWithLifecycle()
                    val rateHistory by managementVm.rateHistory.collectAsStateWithLifecycle()
                    ElectricityRateSettingsScreen(
                        settings = settings,
                        rateHistory = rateHistory,
                        onBack = null,
                        onSaveRates = { rate, charges, discounts, note, cb ->
                            managementVm.updateRates(rate, charges, discounts, note, cb)
                        }
                    )
                }

                composable(Routes.GENERAL_SETTINGS) {
                    GeneralSettingsScreen(
                        owner = owner,
                        house = boardingHouse,
                        onBack = { navController.popBackStack() },
                        onOpenRates = { navigateSingleTop(Routes.RATE_SETTINGS) },
                        onUpdateProfile = { name, houseName, addr, contact, cb ->
                            sessionVm.updateProfile(name, houseName, addr, contact, cb)
                        },
                        onLogout = {
                            sessionVm.logout {
                                navController.navigate(Routes.WELCOME) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
