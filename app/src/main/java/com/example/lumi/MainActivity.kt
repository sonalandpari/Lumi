package com.example.lumi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
//import androidx.compose.material.Icons.Icons
//import androidx.compose.material.Icons.filled.Check
//import androidx.compose.material.Icons.filled.Refresh
//import androidx.compose.material.Icons.filled.Settings
//import androidx.compose.material.Icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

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
        setContent {
            var selected by rememberSaveable { mutableIntStateOf(0) }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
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
                        Tab.INVENTORY -> PlaceholderScreen("Inventory")
                        Tab.ROUTINES -> PlaceholderScreen("Routines")
                        Tab.DEV -> DevToolsScreen()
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