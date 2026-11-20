package com.example.lumi

import android.widget.Toast
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

const val CHANNEL_ID = "chores"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createChannel(this)
        setContent {
            val context = LocalContext.current
            val launcher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) showTestNotification(context)
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(onClick = {
                    val allowed = Build.VERSION.SDK_INT < 33 ||
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                    if (allowed) showTestNotification(context)
                    else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) {
                    Text("Test notification")
                }
                // ADD FROM HERE
                Button(onClick = { scheduleTestAlarm(context) }) {
                    Text("Alarm in 1 minute")
                }
                // ADD FROM HERE
                Button(onClick = {
                    Toast.makeText(context, scheduleAll(context), Toast.LENGTH_LONG).show()
                }) {
                    Text("Schedule weekly reminders")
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