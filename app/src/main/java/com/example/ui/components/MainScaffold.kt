package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppScreen
import com.example.model.AuthUser
import com.example.model.UserRole
import com.example.ui.theme.BgSky
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.Slate600
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class NavMenuItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun buildMenuItemsForRole(role: UserRole): List<NavMenuItem> = when (role) {
    UserRole.JEFE -> listOf(
        NavMenuItem(AppScreen.DASHBOARD, stringResource(R.string.nav_dashboard), Icons.Default.Dashboard, "nav_dashboard"),
        NavMenuItem(AppScreen.INVENTORY, stringResource(R.string.nav_inventory), Icons.Default.Inventory2, "nav_inventory"),
        NavMenuItem(AppScreen.DIRECT_SALES, stringResource(R.string.nav_sales), Icons.Default.PointOfSale, "nav_sales"),
        NavMenuItem(AppScreen.DELIVERIES, stringResource(R.string.nav_deliveries), Icons.Default.LocalShipping, "nav_deliveries"),
        NavMenuItem(AppScreen.CLIENTS, stringResource(R.string.nav_clients), Icons.Default.People, "nav_clients"),
        NavMenuItem(AppScreen.DAILY_CLOSING, stringResource(R.string.nav_closing), Icons.Default.CheckCircle, "nav_closing"),
        NavMenuItem(AppScreen.PRICES, stringResource(R.string.nav_prices), Icons.Default.AttachMoney, "nav_prices"),
        NavMenuItem(AppScreen.MATERIALS, stringResource(R.string.nav_materials), Icons.Default.Science, "nav_materials"),
        NavMenuItem(AppScreen.CASH_REGISTER, stringResource(R.string.nav_cash), Icons.Default.AccountBalanceWallet, "nav_cash"),
        NavMenuItem(AppScreen.FINANCE_PAYROLL, stringResource(R.string.nav_finance), Icons.Default.ReceiptLong, "nav_finance"),
        NavMenuItem(AppScreen.REPORTS_AUDIT, stringResource(R.string.nav_reports), Icons.Default.Assessment, "nav_reports")
    )
    UserRole.ADMIN_SEMANA, UserRole.ADMIN_DOMINGO -> listOf(
        NavMenuItem(AppScreen.DASHBOARD, stringResource(R.string.nav_dashboard), Icons.Default.Dashboard, "nav_dashboard"),
        NavMenuItem(AppScreen.INVENTORY, stringResource(R.string.nav_inventory), Icons.Default.Inventory2, "nav_inventory"),
        NavMenuItem(AppScreen.DIRECT_SALES, stringResource(R.string.nav_sales), Icons.Default.PointOfSale, "nav_sales"),
        NavMenuItem(AppScreen.DELIVERIES, stringResource(R.string.nav_deliveries), Icons.Default.LocalShipping, "nav_deliveries"),
        NavMenuItem(AppScreen.CLIENTS, stringResource(R.string.nav_clients), Icons.Default.People, "nav_clients"),
        NavMenuItem(AppScreen.DAILY_CLOSING, stringResource(R.string.nav_closing), Icons.Default.CheckCircle, "nav_closing"),
        NavMenuItem(AppScreen.MATERIALS, stringResource(R.string.nav_materials), Icons.Default.Science, "nav_materials"),
        NavMenuItem(AppScreen.CASH_REGISTER, stringResource(R.string.nav_cash), Icons.Default.AccountBalanceWallet, "nav_cash"),
        NavMenuItem(AppScreen.FINANCE_PAYROLL, "Gastos y Anticipos", Icons.Default.ReceiptLong, "nav_finance"),
        NavMenuItem(AppScreen.REPORTS_AUDIT, "Bitácora del Sistema", Icons.Default.Assessment, "nav_reports")
    )
    UserRole.OPERARIO -> listOf(
        NavMenuItem(AppScreen.DASHBOARD, stringResource(R.string.nav_plant_dashboard), Icons.Default.Dashboard, "nav_dashboard"),
        NavMenuItem(AppScreen.INVENTORY, stringResource(R.string.nav_plant_inventory), Icons.Default.Inventory2, "nav_inventory"),
        NavMenuItem(AppScreen.MATERIALS, stringResource(R.string.nav_materials), Icons.Default.Science, "nav_materials"),
        NavMenuItem(AppScreen.FINANCE_PAYROLL, stringResource(R.string.nav_operario_advances), Icons.Default.ReceiptLong, "nav_finance"),
        NavMenuItem(AppScreen.REPORTS_AUDIT, stringResource(R.string.nav_plant_audit), Icons.Default.Assessment, "nav_reports")
    )
    UserRole.DOMICILIARIO -> listOf(
        NavMenuItem(AppScreen.DASHBOARD, stringResource(R.string.nav_driver_dashboard), Icons.Default.LocalShipping, "nav_dashboard")
    )
    UserRole.CLIENTE -> listOf(
        NavMenuItem(AppScreen.DASHBOARD, stringResource(R.string.nav_client_dashboard), Icons.Default.ShoppingCart, "nav_dashboard")
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    user: AuthUser,
    businessDate: String,
    currentScreen: AppScreen,
    snackbarHostState: SnackbarHostState,
    onSelectScreen: (AppScreen) -> Unit,
    onDateChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val menuItems = buildMenuItemsForRole(user.role)
    val activeTitle = menuItems.firstOrNull { it.screen == currentScreen }?.label ?: stringResource(R.string.app_name)
    var showDatePicker by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    if (showNotificationsDialog) {
        NotificationSettingsDialog(onDismiss = { showNotificationsDialog = false })
    }

    if (currentScreen != AppScreen.DASHBOARD) {
        BackHandler {
            onSelectScreen(AppScreen.DASHBOARD)
        }
    }

    if (showDatePicker) {
        val initialMillis = runCatching {
            LocalDate.parse(businessDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        onDateChange(picked)
                    }
                    showDatePicker = false
                }) {
                    Text("Aplicar Jornada")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val drawerContent: @Composable (onClose: () -> Unit) -> Unit = { onClose ->
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0284C7), CyanPrimary, Color(0xFF0369A1))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            BrandLogo(compact = true, lightMode = true, modifier = Modifier.padding(horizontal = 6.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${user.role.label} · @${user.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0F2FE)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(10.dp))

            menuItems.forEach { item ->
                val selected = currentScreen == item.screen
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = item.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    selected = selected,
                    onClick = {
                        onSelectScreen(item.screen)
                        onClose()
                    },
                    icon = { Icon(item.icon, contentDescription = null) },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = Color.White,
                        selectedIconColor = IndigoNavy,
                        selectedTextColor = IndigoNavy,
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = Color.White,
                        unselectedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .testTag(item.testTag)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(10.dp))

            NavigationDrawerItem(
                label = { Text("Cerrar Sesión", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onClose()
                    onLogout()
                },
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                colors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = Color.White.copy(alpha = 0.12f),
                    unselectedIconColor = Color.White,
                    unselectedTextColor = Color.White
                ),
                modifier = Modifier.testTag("logout_button")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Orito, Putumayo · COP",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        val innerScaffold: @Composable (showMenuButton: Boolean) -> Unit = { showMenu ->
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = BgSky,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.White,
                            titleContentColor = IndigoNavy
                        ),
                        navigationIcon = {
                            if (showMenu) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Abrir menú")
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = activeTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IndigoNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = user.role.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600
                                )
                            }
                        },
                        actions = {
                            if (user.role != UserRole.CLIENTE) {
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = BgSkySoft,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderSky),
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .testTag("jornada_date_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Cambiar fecha de jornada",
                                            tint = CyanDark,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = businessDate,
                                            fontFamily = JetBrainsMonoFont,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IndigoNavy,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showNotificationsDialog = true },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Recordatorios y notificaciones",
                                    tint = CyanDark
                                )
                            }
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Actualizar datos",
                                    tint = CyanDark
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1040.dp)
                    ) {
                        content()
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(modifier = Modifier.width(270.dp)) {
                        drawerContent {}
                    }
                }
            ) {
                innerScaffold(false)
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                        drawerContent { scope.launch { drawerState.close() } }
                    }
                }
            ) {
                innerScaffold(true)
            }
        }
    }
}
