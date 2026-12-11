package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.PurchaseVoiceHelper
import com.example.model.AppScreen
import com.example.notifications.HydrationNotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.components.MainAppScaffold
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CashRegisterScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DailyClosingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveriesScreen
import com.example.ui.screens.DirectSalesScreen
import com.example.ui.screens.FinancePayrollScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MaterialsScreen
import com.example.ui.screens.PricesScreen
import com.example.ui.screens.ReportsAuditScreen
import com.example.ui.theme.AguaCristalinaTheme
import com.example.ui.theme.CyanPrimary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as AguaCristalinaApp

        setContent {
            AguaCristalinaTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.factory(app))
                val state by vm.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val context = LocalContext.current
                val purchaseVoiceHelper = remember(context) { PurchaseVoiceHelper(context) }

                DisposableEffect(purchaseVoiceHelper) {
                    onDispose { purchaseVoiceHelper.release() }
                }

                LaunchedEffect(state.purchaseThankYouVoiceEventId) {
                    if (state.purchaseThankYouVoiceEventId > 0L) {
                        purchaseVoiceHelper.speakThankYou()
                        vm.clearPurchaseThankYouVoiceEvent()
                    }
                }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    HydrationNotificationHelper.markPermissionAsked(context)
                    if (granted) {
                        HydrationNotificationHelper.scheduleNextRandomReminder(context, forceReschedule = true)
                    }
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !HydrationNotificationHelper.hasNotificationPermission(context) &&
                        !HydrationNotificationHelper.wasPermissionAsked(context)
                    ) {
                        HydrationNotificationHelper.markPermissionAsked(context)
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                LaunchedEffect(state.message) {
                    val msg = state.message
                    if (!msg.isNullOrBlank() && state.currentUser != null) {
                        snackbarHostState.showSnackbar(msg)
                        vm.clearMessage()
                    }
                }

                when {
                    state.initializing -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyanPrimary)
                        }
                    }
                    state.currentUser == null -> {
                        AuthScreen(
                            needsSetup = state.needsSetup,
                            isBusy = state.isBusy,
                            message = state.message,
                            isError = state.isError,
                            onSetupJefe = vm::setupInitialJefe,
                            onLogin = vm::login,
                            onRegisterClient = vm::registerClientSelf,
                            onResetWithToken = vm::resetPasswordWithToken
                        )
                    }
                    else -> {
                        val user = state.currentUser!!
                        val navController = rememberNavController()

                        LaunchedEffect(state.currentScreen) {
                            val currentRoute = navController.currentDestination?.route
                            if (currentRoute != state.currentScreen.route) {
                                navController.navigate(state.currentScreen.route) {
                                    popUpTo(AppScreen.DASHBOARD.route) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        }

                        MainAppScaffold(
                            user = user,
                            businessDate = state.businessDate,
                            currentScreen = state.currentScreen,
                            snackbarHostState = snackbarHostState,
                            onSelectScreen = vm::selectScreen,
                            onDateChange = vm::setBusinessDate,
                            onRefresh = vm::refreshAllData,
                            onLogout = vm::logout
                        ) {
                            val dayClosed = state.dashboard?.dayClosed ?: false
                            NavHost(
                                navController = navController,
                                startDestination = AppScreen.DASHBOARD.route
                            ) {
                                composable(AppScreen.DASHBOARD.route) {
                                    DashboardScreen(
                                        user = user,
                                        dashboard = state.dashboard,
                                        isBusy = state.isBusy,
                                        onNavigate = vm::selectScreen,
                                        onCreateClientOrder = { botEx, botNew, hielo, paca, bolsa6l, address, phone, notes, lat, lng ->
                                            vm.createClientOrder(null, botEx, botNew, hielo, paca, bolsa6l, address, phone, notes, lat, lng)
                                        },
                                        onCancelClientOrder = { orderId ->
                                            vm.updateClientOrderStatus(orderId, "cancelado", null)
                                        },
                                        onAcceptClientOrder = vm::acceptClientOrderByDriver,
                                        onMarkClientOrderDelivered = { orderId, paidAmount, paymentNote ->
                                            vm.updateClientOrderStatus(orderId, "entregado", null, paidAmount, paymentNote)
                                        },
                                        onUpdateOwnClientProfile = vm::updateOwnCustomerProfile,
                                        onCreateDriverSelfDispatch = vm::createSelfDispatch,
                                        onUpdateDriverOwnDispatch = vm::updateDispatch,
                                        onRegisterDriverOwnReturn = vm::registerReturn,
                                        onUpdateDriverOwnReturn = vm::updateReturn
                                    )
                                }
                                composable(AppScreen.INVENTORY.route) {
                                    InventoryScreen(
                                        user = user,
                                        businessDate = state.businessDate,
                                        dayClosed = dayClosed,
                                        products = state.products,
                                        entries = state.inventoryEntries,
                                        counts = state.physicalCounts,
                                        movements = state.inventoryMovements,
                                        isBusy = state.isBusy,
                                        onAddEntry = vm::addInventoryEntry,
                                        onSavePhysicalCount = vm::savePhysicalCount,
                                        onAuthorizedAdjustment = vm::authorizedInventoryAdjustment
                                    )
                                }
                                composable(AppScreen.DIRECT_SALES.route) {
                                    DirectSalesScreen(
                                        user = user,
                                        businessDate = state.businessDate,
                                        dayClosed = dayClosed,
                                        products = state.products,
                                        sales = state.directSales,
                                        isBusy = state.isBusy,
                                        onRegisterSale = vm::registerDirectSale,
                                        onUpdateSale = vm::updateDirectSale
                                    )
                                }
                                composable(AppScreen.DELIVERIES.route) {
                                    DeliveriesScreen(
                                        user = user,
                                        businessDate = state.businessDate,
                                        activeMonth = state.activeMonth,
                                        dayClosed = dayClosed,
                                        products = state.products,
                                        deliverySurcharge = state.botellonDeliverySurcharge,
                                        drivers = state.drivers,
                                        dispatches = state.dispatches,
                                        settlements = state.settlements,
                                        partnerCompanies = state.partnerCompanies,
                                        driverContracts = state.driverContracts,
                                        partnerMonthlyRows = state.partnerMonthlyRows,
                                        partnerMonthlyContracts = state.partnerMonthlyContracts,
                                        isBusy = state.isBusy,
                                        onCreateDispatch = vm::createDispatch,
                                        onUpdateDispatch = vm::updateDispatch,
                                        onRegisterReturn = vm::registerReturn,
                                        onUpdateReturn = vm::updateReturn,
                                        onSettleDriver = vm::settleDriver,
                                        onCreateDriver = vm::createDriver,
                                        onCreateAccountForDriver = vm::createAccountForDriver,
                                        onToggleDriverActive = vm::toggleDriverActive,
                                        onUpdateDriver = vm::updateDriver,
                                        onDeleteDriver = vm::deleteDriver,
                                        onCreateContract = vm::createDriverContract,
                                        onDeleteContract = vm::deleteDriverContract,
                                        onCreatePartnerCompany = vm::createPartnerCompany,
                                        onUpdatePartnerTariff = vm::updatePartnerTariff
                                    )
                                }
                                composable(AppScreen.CLIENTS.route) {
                                    ClientsScreen(
                                        user = user,
                                        products = state.products,
                                        deliverySurcharge = state.botellonDeliverySurcharge,
                                        customers = state.customers,
                                        orders = state.clientOrders,
                                        drivers = state.drivers,
                                        isBusy = state.isBusy,
                                        onCreateCustomer = vm::createCustomer,
                                        onCreateAccountForCustomer = vm::createAccountForCustomer,
                                        onToggleCustomerActive = vm::toggleCustomerActive,
                                        onUpdateCustomer = vm::updateCustomer,
                                        onDeleteCustomer = vm::deleteCustomer,
                                        onCreateOrder = vm::createClientOrder,
                                        onUpdateOrderStatus = vm::updateClientOrderStatus
                                    )
                                }
                                composable(AppScreen.DAILY_CLOSING.route) {
                                    DailyClosingScreen(
                                        user = user,
                                        summary = state.closingSummary,
                                        history = state.closingHistory,
                                        isBusy = state.isBusy,
                                        onConfirmClosing = vm::confirmDailyClosing,
                                        onAuthorizeCorrection = vm::authorizeClosingCorrection
                                    )
                                }
                                composable(AppScreen.PRICES.route) {
                                    PricesScreen(
                                        products = state.products,
                                        priceHistory = state.priceHistory,
                                        motoRentalRate = state.motoRentalRate,
                                        cashBaseAmount = state.cashBaseAmount,
                                        botellonDeliverySurcharge = state.botellonDeliverySurcharge,
                                        isBusy = state.isBusy,
                                        onUpdateProductPrice = vm::updateProductPrice,
                                        onUpdateGlobalConfig = vm::updateGlobalConfig
                                    )
                                }
                                composable(AppScreen.MATERIALS.route) {
                                    MaterialsScreen(
                                        user = user,
                                        businessDate = state.businessDate,
                                        dayClosed = dayClosed,
                                        materials = state.materialsRecord,
                                        chemicals = state.chemicals,
                                        supplyRequests = state.supplyRequests,
                                        isBusy = state.isBusy,
                                        onSaveMaterials = vm::saveMaterials,
                                        onUpdateChemical = vm::updateChemicalStatus,
                                        onCreateSupplyRequest = vm::createSupplyRequest,
                                        onAdvanceSupplyRequest = vm::advanceSupplyRequest
                                    )
                                }
                                composable(AppScreen.CASH_REGISTER.route) {
                                    CashRegisterScreen(
                                        user = user,
                                        cashSummary = state.cashSummary,
                                        isBusy = state.isBusy,
                                        onAddMovement = vm::addCashMovement,
                                        onUpdateMovement = vm::updateCashMovement,
                                        onCloseCash = vm::closeCashRegister
                                    )
                                }
                                composable(AppScreen.FINANCE_PAYROLL.route) {
                                    FinancePayrollScreen(
                                        user = user,
                                        activeMonth = state.activeMonth,
                                        purchases = state.purchases,
                                        expenses = state.expenses,
                                        employees = state.employees,
                                        advances = state.advances,
                                        salaryPayments = state.salaryPayments,
                                        usersAdmin = state.usersAdmin,
                                        isBusy = state.isBusy,
                                        onCreatePurchase = vm::createPurchase,
                                        onCreateExpense = vm::createExpense,
                                        onCreateEmployee = vm::createEmployee,
                                        onCreateAdvance = vm::createAdvance,
                                        onConfirmAdvance = vm::confirmAdvance,
                                        onPaySalary = vm::paySalary
                                    )
                                }
                                composable(AppScreen.REPORTS_AUDIT.route) {
                                    ReportsAuditScreen(
                                        user = user,
                                        reportPeriod = state.reportPeriod,
                                        reportSummary = state.reportSummary,
                                        auditLogs = state.auditLogs,
                                        usersAdmin = state.usersAdmin,
                                        drivers = state.drivers,
                                        customers = state.customers,
                                        employees = state.employees,
                                        lastResetToken = state.lastGeneratedResetToken,
                                        isBusy = state.isBusy,
                                        onSelectReportPeriod = vm::setReportPeriod,
                                        onCreateUser = vm::createUser,
                                        onUpdateUserAccount = vm::updateUserAccount,
                                        onDeleteUserAccount = vm::deleteUserAccount,
                                        onToggleUserActive = vm::toggleUserActive,
                                        onGenerateRecoveryToken = vm::generateRecoveryToken,
                                        onClearResetToken = vm::clearResetToken
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
