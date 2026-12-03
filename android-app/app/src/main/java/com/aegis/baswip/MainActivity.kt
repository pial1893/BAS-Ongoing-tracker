package com.aegis.baswip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegis.baswip.ui.BasViewModel
import com.aegis.baswip.ui.screens.DashboardScreen
import com.aegis.baswip.ui.screens.ProjectsScreen
import com.aegis.baswip.ui.screens.SettingsScreen
import com.aegis.baswip.ui.theme.AlertRed
import com.aegis.baswip.ui.theme.BasWipTheme
import com.aegis.baswip.ui.theme.BrandMaroon
import com.aegis.baswip.ui.theme.TealCost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BasWipTheme {
                BasWipApp()
            }
        }
    }
}

private enum class NavTab(val label: String) {
    DASHBOARD("Dashboard"),
    PROJECTS("Projects"),
    SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasWipApp(vm: BasViewModel = viewModel()) {
    val state by vm.ui.collectAsState()
    var activeTab by remember { mutableStateOf(NavTab.DASHBOARD) }
    val snackHost = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMsg) {
        state.bannerMsg?.let {
            snackHost.showSnackbar(it)
            vm.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackHost) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AEGIS SERVICES", fontSize = 10.sp, letterSpacing = 1.6.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("BAS WIP Tracker", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandMaroon),
                actions = {
                    IconButton(onClick = { vm.refresh() }, enabled = !state.isLoading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = activeTab == NavTab.DASHBOARD,
                    onClick = { activeTab = NavTab.DASHBOARD },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                    label = { Text(NavTab.DASHBOARD.label) }
                )
                NavigationBarItem(
                    selected = activeTab == NavTab.PROJECTS,
                    onClick = { activeTab = NavTab.PROJECTS },
                    icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                    label = { Text(NavTab.PROJECTS.label) }
                )
                NavigationBarItem(
                    selected = activeTab == NavTab.SETTINGS,
                    onClick = { activeTab = NavTab.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(NavTab.SETTINGS.label) }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = TealCost
                )
            }
            state.errorMsg?.let { err ->
                Surface(
                    color = AlertRed.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = err,
                        color = AlertRed,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    NavTab.DASHBOARD -> DashboardScreen(
                        state = state,
                        onSelectUnit = vm::setUnit,
                        onOpenSettings = { activeTab = NavTab.SETTINGS },
                        onJumpToStatus = { st ->
                            vm.setStatusFilter(st)
                            activeTab = NavTab.PROJECTS
                        }
                    )
                    NavTab.PROJECTS -> ProjectsScreen(
                        state = state,
                        onSearch = vm::setSearch,
                        onStatusFilter = vm::setStatusFilter,
                        onCategoryFilter = vm::setCategoryFilter,
                        onInchargeFilter = vm::setInchargeFilter,
                        onSalesFilter = vm::setSalesFilter,
                        onResetFilters = vm::resetFilters,
                        onUpdateProject = vm::updateProject
                    )
                    NavTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onSaveAndSync = { url, pin ->
                            vm.saveSettingsAndSync(url, pin)
                            activeTab = NavTab.DASHBOARD
                        }
                    )
                }
            }
        }
    }
}
