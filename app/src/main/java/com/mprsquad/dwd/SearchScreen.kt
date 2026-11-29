package com.mprsquad.dwd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.mprsquad.dwd.data.DwdDatabase
import java.time.Instant
import java.time.ZoneId

@Composable
internal fun SearchScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { DwdDatabase.get(context).dwdDao() }
    val records by dao.observeWorkRecords(Long.MIN_VALUE, Long.MAX_VALUE).collectAsState(initial = emptyList())
    val duties by dao.observeDuties().collectAsState(initial = emptyList())
    val people by dao.observePeople().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    val term = query.trim().lowercase()
    val matchedRecords = remember(records, term) {
        if (term.isBlank()) emptyList() else records.filter {
            listOf(it.location, it.title, it.description, it.recordType, it.payer, it.peopleNames)
                .any { value -> value.lowercase().contains(term) }
        }
    }
    val matchedDuties = remember(duties, term) {
        if (term.isBlank()) emptyList() else duties.filter {
            listOf(it.location, it.description, it.dutyType, it.startTime, it.endTime)
                .any { value -> value.lowercase().contains(term) }
        }
    }
    val matchedPeople = remember(people, term) {
        if (term.isBlank()) emptyList() else people.filter {
            it.displayName.lowercase().contains(term) || it.personCode.lowercase().contains(term) || it.notes.lowercase().contains(term)
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "ফিরে যান", tint = Color.Cyan) }
            Text("সব হিসাব সার্চ", color = Color.White, fontSize = 21.sp)
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("নাম, স্থান, বিবরণ বা আইডি লিখুন") },
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        if (term.isBlank()) {
            Text("ডিউটি, বিল, খরচ, স্টক, কন্ট্রাক্ট ও ব্যক্তির নাম/আইডি খুঁজুন।", color = Color.LightGray)
        } else {
            Text("ফলাফল: ${matchedRecords.size + matchedDuties.size + matchedPeople.size}", color = Color.Cyan)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matchedRecords, key = { "r-${it.id}" }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102A43))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(item.title, color = Color.White)
                        Text("${item.location} • ${item.recordType} • ৳${item.amount}", color = Color.Cyan)
                        Text(Instant.ofEpochMilli(item.recordDate).atZone(ZoneId.systemDefault()).toLocalDate().toString(), color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            }
            items(matchedDuties, key = { "d-${it.id}" }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102A43))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(if (item.dutyType == "DAY_OFF") "ছুটির দিন" else "ডিউটি • ${item.location}", color = Color.White)
                        Text("${item.startTime} – ${item.endTime} • ${item.durationMinutes / 60} ঘণ্টা ${item.durationMinutes % 60} মিনিট", color = Color.Cyan)
                        Text(Instant.ofEpochMilli(item.workDate).atZone(ZoneId.systemDefault()).toLocalDate().toString(), color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            }
            items(matchedPeople, key = { "p-${it.id}" }) { person ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102A43))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(person.displayName, color = Color.White)
                        Text("আইডি: ${person.personCode}", color = Color.Cyan)
                    }
                }
            }
        }
    }
}
