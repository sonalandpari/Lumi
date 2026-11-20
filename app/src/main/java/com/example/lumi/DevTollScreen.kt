package com.example.lumi

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
fun DevToolsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showTestNotification(context)
    }

    Column(modifier = modifier) {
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
        Button(onClick = { scheduleTestAlarm(context) }) {
            Text("Alarm in 1 minute")
        }
        Button(onClick = {
            Toast.makeText(context, scheduleAll(context), Toast.LENGTH_LONG).show()
        }) {
            Text("Schedule weekly reminders")
        }
        Button(onClick = {
            Toast.makeText(context, scheduleTestAt(context, 12, 0), Toast.LENGTH_LONG).show()
        }) {
            Text("Test alarm at 12:00")
        }
    }
}