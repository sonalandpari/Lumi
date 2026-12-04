package com.example.lumi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.lumi.dashboard.DashboardScreen
import com.example.lumi.dev.DevToolsScreen
import com.example.lumi.routine.RoutinesScreen
import com.example.lumi.todo.EXTRA_OPEN_TODO
import com.example.lumi.todo.TodoScreen
import com.example.lumi.ui.theme.PlaceholderScreen
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import com.example.lumi.alarms.rearmAll
import com.example.lumi.inventory.InventoryScreen
import com.example.lumi.inventory.releaseStaleInUse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val CHANNEL_ID = "chores"

enum class Tab(val label: String, val emoji: String) {
    TODO("To-Do", "✅"),
    INVENTORY("Inventory", "👕"),
    ROUTINES("Routines", "🔁"),
    DEV("Dev", "🛠️")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createChannel(this)
        CoroutineScope(Dispatchers.IO).launch {
            rearmAll(applicationContext)
            releaseStaleInUse(applicationContext)
        }
        setContent {
            LumiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var inDetail by rememberSaveable {
                        mutableStateOf(intent.getBooleanExtra(EXTRA_OPEN_TODO, false))
                    }
                    var selected by rememberSaveable { mutableIntStateOf(0) }
                    val notificationLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { }
                    LaunchedEffect(Unit) {
                        if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(
                                this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    BackHandler(enabled = inDetail) { inDetail = false }

                    if (!inDetail) {
                        DashboardScreen(onOpenDetailed = { inDetail = true })
                    } else {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                NavigationBar {
                                    Tab.entries.forEachIndexed { index, tab ->
                                        NavigationBarItem(
                                            selected = selected == index,
                                            onClick = { selected = index },
                                            icon = { Text(tab.emoji) },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .padding(innerPadding)
                                    .statusBarsPadding()
                                    .imePadding()
                                    .padding(16.dp)
                            ) {
                                when (Tab.entries[selected]) {
                                    Tab.TODO -> TodoScreen()
                                    Tab.INVENTORY -> InventoryScreen()
                                    Tab.ROUTINES -> RoutinesScreen()
                                    Tab.DEV -> DevToolsScreen()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun createChannel(context: Context) {
    val channel = NotificationChannel(
        CHANNEL_ID, "Chore reminders", NotificationManager.IMPORTANCE_HIGH
    )
    context.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(channel)
}

fun showTestNotification(context: Context) {
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Lumi")
        .setContentText("Test: this is your towel reminder")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(1, notification)
    } catch (e: SecurityException) {
        // permission missing; ignore for this test
    }
}