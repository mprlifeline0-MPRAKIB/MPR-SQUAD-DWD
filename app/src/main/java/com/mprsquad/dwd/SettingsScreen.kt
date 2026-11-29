package com.mprsquad.dwd

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsScreen(onBack: () -> Unit, onThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dwd_settings", 0) }
    var reminderEnabled by remember { mutableStateOf(prefs.getBoolean("reminder_enabled", false)) }
    var reminderTime by remember { mutableStateOf(prefs.getString("reminder_time", "20:00") ?: "20:00") }
    var darkTheme by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
    var status by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { scheduleDailyReminder(context, reminderTime) }
                .onSuccess { status = "নোটিফিকেশন অনুমোদিত; রিমাইন্ডার চালু।" }
                .onFailure { status = "সময় HH:mm ফরম্যাটে লিখুন।" }
        } else {
            reminderEnabled = false
            prefs.edit().putBoolean("reminder_enabled", false).apply()
            status = "রিমাইন্ডার চালাতে নোটিফিকেশন অনুমতি প্রয়োজন।"
        }
    }

    fun enableReminder() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching { scheduleDailyReminder(context, reminderTime) }
                .onSuccess { status = "দৈনিক রিমাইন্ডার চালু হয়েছে।" }
                .onFailure { status = "সময় সঠিকভাবে লিখুন (HH:mm)।" }
        }
    }

    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "ফিরে যান", tint = Color.Cyan)
            }
            Text("সেটিংস ও রিমাইন্ডার", color = Color.White, fontSize = 21.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text("দৈনিক হিসাবের রিমাইন্ডার", color = Color.Cyan, fontSize = 18.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("প্রতিদিন নোটিফিকেশন", color = Color.White, modifier = Modifier.weight(1f))
            Switch(checked = reminderEnabled, onCheckedChange = {
                reminderEnabled = it
                prefs.edit().putBoolean("reminder_enabled", it).apply()
                if (it) enableReminder() else {
                    cancelDailyReminder(context)
                    status = "রিমাইন্ডার বন্ধ করা হয়েছে।"
                }
            })
        }
        OutlinedTextField(
            value = reminderTime,
            onValueChange = { reminderTime = it },
            label = { Text("রিমাইন্ডারের সময় (২৪ ঘণ্টা, HH:mm)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            runCatching {
                java.time.LocalTime.parse(reminderTime)
                prefs.edit().putString("reminder_time", reminderTime)
                    .putBoolean("reminder_enabled", reminderEnabled).apply()
                if (reminderEnabled) enableReminder()
                else status = "সময় সংরক্ষণ হয়েছে; রিমাইন্ডার বন্ধ।"
            }.onFailure { status = "সময় HH:mm ফরম্যাটে লিখুন, যেমন 20:00।" }
        }) { Text("সেটিংস সংরক্ষণ") }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider()
        Text("অ্যাপের থিম পছন্দ", color = Color.Cyan, fontSize = 18.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ডার্ক থিম", color = Color.White, modifier = Modifier.weight(1f))
            Switch(checked = darkTheme, onCheckedChange = {
                darkTheme = it
                prefs.edit().putBoolean("dark_theme", it).apply()
                onThemeChange(it)
                status = if (it) "ডার্ক থিম চালু হয়েছে।" else "লাইট থিম চালু হয়েছে।"
            })
        }
        if (status.isNotBlank()) Text(status, color = Color.Yellow)
        Spacer(Modifier.height(16.dp))
        Text(
            "রিমাইন্ডার ফোনের স্থানীয় WorkManager দিয়ে চলে; কোনো তথ্য অনলাইনে পাঠানো হয় না।",
            color = Color.LightGray
        )
    }
}
