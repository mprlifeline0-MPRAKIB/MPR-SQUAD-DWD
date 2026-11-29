package com.mprsquad.dwd

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
internal fun BrandImageSetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var activeSlot by remember { mutableStateOf("profile") }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val target = File(context.filesDir, "brand_${activeSlot}.img")
                context.contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "ছবিটি পড়া যায়নি" }.use { source ->
                        target.outputStream().use { output -> source.copyTo(output) }
                    }
                }
                refresh++
                status = "ছবি স্থায়ীভাবে অ্যাপের ব্যক্তিগত স্টোরেজে সংরক্ষিত হয়েছে।"
            }.onFailure { status = "ছবি সংরক্ষণ করা যায়নি: ${it.message}" }
        }
    }

    @Composable
    fun imageSlot(key: String, title: String, note: String) {
        val file = remember(refresh) { File(context.filesDir, "brand_${key}.img") }
        val bitmap = remember(refresh) {
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 17.sp)
                Text(note, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                if (bitmap != null) Image(bitmap, contentDescription = title, modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp))
                else Text("এখনো কোনো ছবি নির্বাচন করা হয়নি", modifier = Modifier.padding(18.dp))
                Button(onClick = {
                    if (!file.exists()) {
                        activeSlot = key
                        picker.launch("image/*")
                    }
                }, enabled = !file.exists()) {
                    Text(if (file.exists()) "ছবি সংরক্ষিত ও লক করা" else "ছবি নির্বাচন করুন")
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "ফিরে যান") }
            Text("ব্র্যান্ড ছবি সেটআপ", fontSize = 21.sp)
        }
        Text("প্রতিটি ছবি একবার নির্বাচন করে সংরক্ষণ করলে অ্যাপের ব্যক্তিগত স্টোরেজে থাকবে। সাধারণভাবে পুনরায় পরিবর্তনের বোতাম থাকবে না।")
        imageSlot("icon", "App Icon Image", "এটি অ্যাপের ভেতরের ব্র্যান্ড প্রিভিউ; ফোনের Launcher Icon পরিবর্তন করবে না।")
        imageSlot("profile", "Developer Profile", "ডেভেলপার তথ্যের ছবির জন্য।")
        imageSlot("banner", "Home Banner", "ছোট ব্যানার হিসেবে অনুপাত বজায় রেখে দেখানো হবে।")
        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary)
        Text("সতর্কতা: অ্যাপের ডেটা মুছে ফেললে বা আনইনস্টল করলে এই ছবিগুলোও মুছে যেতে পারে। Backup-এ অন্তর্ভুক্ত করার ব্যবস্থা পরবর্তী ধাপে প্রয়োজন।", style = MaterialTheme.typography.bodySmall)
    }
}
