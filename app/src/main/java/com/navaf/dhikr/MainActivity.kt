package com.navaf.dhikr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.navaf.dhikr.notify.Reminders
import com.navaf.dhikr.ui.AppViewModel
import com.navaf.dhikr.ui.ChapterScreen
import com.navaf.dhikr.ui.DhikrHomeScreen
import com.navaf.dhikr.ui.DhikrTheme
import com.navaf.dhikr.ui.HomeScreen
import com.navaf.dhikr.ui.LocalPalette
import com.navaf.dhikr.ui.QiblaScreen
import com.navaf.dhikr.ui.SectionScreen
import com.navaf.dhikr.ui.SettingsScreen
import com.navaf.dhikr.ui.TasbihScreen

class MainActivity : ComponentActivity() {

    private val pendingOpen = mutableStateOf<String?>(null)

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        Reminders.scheduleAll(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Reminders.createChannels(this)
        Reminders.scheduleAll(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        pendingOpen.value = intent?.getStringExtra(Reminders.EXTRA_OPEN)

        setContent {
            val vm: AppViewModel = viewModel()
            DhikrTheme(themeMode = vm.store.themeMode) {
                val nav = rememberNavController()
                val open by pendingOpen
                LaunchedEffect(open) {
                    open?.let { route ->
                        nav.navigate(route)
                        pendingOpen.value = null
                    }
                }
                val entry by nav.currentBackStackEntryAsState()
                val route = entry?.destination?.route ?: "home"
                val pal = LocalPalette.current
                val tabs = listOf(
                    Triple("home", "Home", Icons.Default.Home),
                    Triple("dhikr", "Dhikr", Icons.Default.MenuBook),
                    Triple("tasbih", "Tasbih", Icons.Default.TouchApp),
                    Triple("qibla", "Qibla", Icons.Default.Explore),
                    Triple("settings", "Settings", Icons.Default.Settings),
                )
                Scaffold(
                    containerColor = pal.bg,
                    bottomBar = {
                        NavigationBar(containerColor = pal.card) {
                            tabs.forEach { (r, label, icon) ->
                                NavigationBarItem(
                                    selected = route == r,
                                    onClick = {
                                        nav.navigate(r) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(icon, label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = pal.accent,
                                        selectedTextColor = pal.accent,
                                        indicatorColor = pal.soft,
                                    ),
                                )
                            }
                        }
                    },
                ) { pad ->
                    NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
                        composable("home") { HomeScreen(vm, nav) }
                        composable("dhikr") { DhikrHomeScreen(vm, nav) }
                        composable("tasbih") { TasbihScreen(vm) }
                        composable("qibla") { QiblaScreen(vm) }
                        composable("settings") { SettingsScreen(vm) }
                        composable(
                            "section/{key}",
                            arguments = listOf(navArgument("key") { type = NavType.StringType }),
                        ) { e -> SectionScreen(vm, nav, e.arguments?.getString("key") ?: "salah") }
                        composable(
                            "chapter/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.IntType }),
                        ) { e -> ChapterScreen(vm, nav, e.arguments?.getInt("id") ?: 1) }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Reminders.EXTRA_OPEN)?.let { pendingOpen.value = it }
    }
}
