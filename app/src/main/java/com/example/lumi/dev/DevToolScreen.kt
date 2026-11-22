package com.example.lumi.dev

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.runtime.rememberCoroutineScope
import com.example.lumi.alarms.scheduleAll
import com.example.lumi.alarms.scheduleTestAlarm
import com.example.lumi.alarms.scheduleTestAt
import com.example.lumi.inventory.OutfitCarouselScreen
import com.example.lumi.inventory.outfitProvider
import com.example.lumi.routine.RoutineCatalog
import com.example.lumi.routine.runRoutinesSelfTest
import com.example.lumi.showTestNotification
import kotlinx.coroutines.launch
@Composable
fun DevToolsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showTestNotification(context)
    }

    var showCarousel by remember { mutableStateOf(false) }
    if (showCarousel) {
        OutfitCarouselScreen(
            outfits = outfitProvider.outfits(),
            onChosen = {
                Toast.makeText(context, "Chose ${it.name}", Toast.LENGTH_SHORT).show()
                showCarousel = false
            },
            onCancel = { showCarousel = false },
            modifier = modifier
        )
        return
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
        // ADD FROM HERE
        Button(onClick = {
            val r = RoutineCatalog.morning
            Toast.makeText(
                context,
                "${r.name}: ${r.activities.size} activities, ${r.departureCheckpoint.size} departure items",
                Toast.LENGTH_LONG
            ).show()
        }) {
            Text("Check routine catalog")
        }
        Button(onClick = {
            scope.launch {
                val result = runRoutinesSelfTest(context)
                Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            }
        }) {
            Text("Test routines storage")
        }

        Button(onClick = { showCarousel = true }) {
            Text("Test outfit carousel")
        }
    }
}