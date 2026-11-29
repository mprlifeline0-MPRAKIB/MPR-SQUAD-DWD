package com.mprsquad.dwd

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.mprsquad.dwd.data.WorkRecordEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

@Composable
internal fun WorkRecordScreen(title: String, type: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { DwdDatabase.get(ctx).dwdDao() }
    val scope = rememberCoroutineScope()
    val rows by dao.observeWorkRecords(type).collectAsState(initial = emptyList())
    val isBill = type == "BILL"
    val isContract = type == "CONTRACT"
    val isStock = type == "STOCK"
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var filterFrom by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var filterTo by remember { mutableStateOf(LocalDate.now().toString()) }
    var place by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("0") }
    var details by remember { mutableStateOf("") }
    var outboundMode by remember { mutableStateOf("") }
    var outboundFare by remember { mutableStateOf("0") }
    var returnMode by remember { mutableStateOf("") }
    var returnFare by remember { mutableStateOf("0") }
    var mealDay by remember { mutableStateOf("0") }
    var mealNight by remember { mutableStateOf("0") }
    var peopleCount by remember { mutableStateOf("0") }
    var peopleNames by remember { mutableStateOf("") }
    var payer by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf(false) }
    var contractCompany by remember { mutableStateOf("") }
    var contractMonth by remember { mutableStateOf(LocalDate.now().toString().substring(0, 7)) }
    var salaryAmount by remember { mutableStateOf("0") }
    var mobileBillAmount by remember { mutableStateOf("0") }
    var bonusAmount by remember { mutableStateOf("0") }
    var stockCategory by remember { mutableStateOf("") }
    var stockUnit by remember { mutableStateOf("pcs") }
    var stockQuantity by remember { mutableStateOf("0") }
    var stockUnitPrice by remember { mutableStateOf("0") }
    var stockCondition by remember { mutableStateOf("নতুন") }
    var editing by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf("") }

    val filteredRows = remember(rows, filterFrom, filterTo) { val start = runCatching { LocalDate.parse(filterFrom).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrDefault(Long.MIN_VALUE); val end = runCatching { LocalDate.parse(filterTo).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1L }.getOrDefault(Long.MAX_VALUE); rows.filter { it.recordDate in start..end } }
    val periodTotal = filteredRows.sumOf { it.amount + it.outboundFare + it.returnFare + it.mealDay + it.mealNight }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) runCatching {
            val pdf = PdfDocument()
            val paint = Paint().apply { textSize = 11f; isAntiAlias = true }
            val lines = buildList {
                add("MPR SQUAD DWD - $title")
                add("Period: $filterFrom to $filterTo | Entries: ${filteredRows.size}")
                add("Total BDT: $periodTotal")
                filteredRows.forEach { row ->
                    add("${LocalDate.ofInstant(Instant.ofEpochMilli(row.recordDate), ZoneId.systemDefault())} | ${row.location} | ${row.title} | BDT ${row.amount + row.outboundFare + row.returnFare + row.mealDay + row.mealNight}")
                    if (isStock) add("Category: ${row.stockCategory}; quantity: ${row.stockQuantity} ${row.stockUnit}; unit price: ${row.stockUnitPrice}; condition: ${row.stockCondition}")
                    if (isContract) add("Office: ${row.contractCompany}; month: ${row.contractMonth}; salary: ${row.salaryAmount}; mobile: ${row.mobileBillAmount}; bonus: ${row.bonusAmount}")
                    if (isBill) {
                        add("Travel: ${row.outboundMode} ${row.outboundFare}; return: ${row.returnMode} ${row.returnFare}; meals: ${row.mealDay}/${row.mealNight}; people: ${row.peopleCount} ${row.peopleNames}; payer: ${row.payer}; paid: ${row.paid}")
                    }
                    if (row.description.isNotBlank()) add("Details: ${row.description}")
                }
            }
            lines.chunked(46).forEachIndexed { index, chunk ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, index + 1).create())
                var y = 42f
                chunk.forEach { line -> page.canvas.drawText(line.take(100), 36f, y, paint); y += 16f }
                pdf.finishPage(page)
            }
            ctx.contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) } ?: error("PDF destination unavailable")
            pdf.close()
        }.onFailure { error = "PDF তৈরি করা যায়নি: ${it.message}" }
    }
    fun clearForm() {
        date = LocalDate.now().toString(); place = ""; name = ""; amount = "0"; details = ""
        outboundMode = ""; outboundFare = "0"; returnMode = ""; returnFare = "0"
        mealDay = "0"; mealNight = "0"; peopleCount = "0"; peopleNames = ""; payer = ""
        paid = false; editing = null; error = ""
        contractCompany = ""; contractMonth = LocalDate.now().toString().substring(0, 7)
        salaryAmount = "0"; mobileBillAmount = "0"; bonusAmount = "0"
        stockCategory = ""; stockUnit = "pcs"; stockQuantity = "0"; stockUnitPrice = "0"; stockCondition = "নতুন"
    }
    fun money(value: String): Double = value.toDoubleOrNull()?.also { require(it >= 0) } ?: throw IllegalArgumentException("Invalid amount")

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "ফিরে যান") }
            Text(title, color = Color.White, fontSize = 21.sp)
        }
        Text("মোট এন্ট্রি: ${rows.size}", color = Color.Cyan)
        OutlinedButton(onClick = { pdfLauncher.launch("MPR-DWD-${type}-report.pdf") }, modifier = Modifier.fillMaxWidth()) { Text("তারিখ অনুযায়ী PDF রিপোর্ট") }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF124A68))) { Column(Modifier.padding(12.dp)) { Text("তারিখভিত্তিক হিসাব", color = Color.White); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(filterFrom, { filterFrom = it }, label = { Text("শুরু YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true); OutlinedTextField(filterTo, { filterTo = it }, label = { Text("শেষ YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true) }; Text("নির্বাচিত সময়ের এন্ট্রি: ${filteredRows.size}", color = Color.White); Text("মোট: ৳${"%.2f".format(periodTotal)}", color = Color.Cyan, fontSize = 22.sp); TextButton(onClick = { filterFrom = LocalDate.now().withDayOfMonth(1).toString(); filterTo = LocalDate.now().toString() }) { Text("এই মাস") } } }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
            item {
                OutlinedTextField(date, { date = it }, label = { Text("তারিখ YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(place, { place = it }, label = { Text("কাজের স্থান") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text(when { isBill -> "বিলের শিরোনাম / কাজ"; isContract -> "বেতনের ধরন (মাসিক বেতন / মোবাইল বিল / বোনাস)"; isStock -> "পণ্যের নাম / স্টকের ধরন"; else -> "খরচের খাত" }) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it }, label = { Text(when { isBill -> "অন্যান্য / মূল বিলের টাকা"; isContract -> "টাকার পরিমাণ"; isStock -> "স্টকের পরিমাণ / সংখ্যা"; else -> "টাকার পরিমাণ" }) }, modifier = Modifier.fillMaxWidth())
                if (isContract) {
                    Text("অফিস কন্ট্রাক্টের তথ্য", color = Color.Cyan, fontSize = 17.sp)
                    OutlinedTextField(contractCompany, { contractCompany = it }, label = { Text("কোম্পানি / অফিসের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contractMonth, { contractMonth = it }, label = { Text("মাস (YYYY-MM)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(salaryAmount, { salaryAmount = it }, label = { Text("মাসিক বেতন (৳)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(mobileBillAmount, { mobileBillAmount = it }, label = { Text("মোবাইল বিল (৳)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(bonusAmount, { bonusAmount = it }, label = { Text("বোনাস (৳)") }, modifier = Modifier.fillMaxWidth())
                }
                if (isStock) {
                    Text("স্টক ইনভেন্টরি তথ্য", color = Color.Cyan, fontSize = 17.sp)
                    OutlinedTextField(stockCategory, { stockCategory = it }, label = { Text("ক্যাটাগরি / ধরন") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stockQuantity, { stockQuantity = it }, label = { Text("পরিমাণ") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stockUnit, { stockUnit = it }, label = { Text("একক (pcs/kg/litre ইত্যাদি)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stockUnitPrice, { stockUnitPrice = it }, label = { Text("প্রতি এককের মূল্য (৳)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stockCondition, { stockCondition = it }, label = { Text("অবস্থা (নতুন/ব্যবহৃত/নষ্ট)") }, modifier = Modifier.fillMaxWidth())
                }
                if (isBill) {
                    Text("যাতায়াত", color = Color.Cyan, fontSize = 17.sp)
                    OutlinedTextField(outboundMode, { outboundMode = it }, label = { Text("যাওয়ার মাধ্যম (বাস/ট্রেন/রিকশা ইত্যাদি)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(outboundFare, { outboundFare = it }, label = { Text("যাওয়ার ভাড়া") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(returnMode, { returnMode = it }, label = { Text("ফেরার মাধ্যম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(returnFare, { returnFare = it }, label = { Text("ফেরার ভাড়া") }, modifier = Modifier.fillMaxWidth())
                    Text("খাবার ও লোকজন", color = Color.Cyan, fontSize = 17.sp)
                    OutlinedTextField(mealDay, { mealDay = it }, label = { Text("দিনের খাবার বিল") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(mealNight, { mealNight = it }, label = { Text("রাতের খাবার বিল") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(peopleCount, { peopleCount = it }, label = { Text("লোকসংখ্যা") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(peopleNames, { peopleNames = it }, label = { Text("লোকজনের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(payer, { payer = it }, label = { Text("কে টাকা দিয়েছেন") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = paid, onCheckedChange = { paid = it })
                        Text("বিল পরিশোধ হয়েছে", color = Color.White)
                    }
                }
                OutlinedTextField(details, { details = it }, label = { Text("সম্পূর্ণ বিবরণ") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                if (error.isNotBlank()) Text(error, color = Color.Red)
                Row {
                    Button(onClick = {
                        try {
                            val millis = LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            require(place.isNotBlank() && name.isNotBlank())
                            if (isStock) {
                                require(stockCategory.isNotBlank() && stockUnit.isNotBlank())
                                require(money(stockQuantity) > 0)
                            }
                            if (isContract) {
                                require(contractCompany.isNotBlank())
                                require(contractMonth.matches(Regex("\\d{4}-\\d{2}")))
                            }
                            val row = WorkRecordEntity(
                                id = editing ?: 0L, recordDate = millis, location = place.trim(),
                                recordType = type, title = name.trim(), description = details,
                                amount = when { isContract -> money(salaryAmount) + money(mobileBillAmount) + money(bonusAmount); isStock -> money(stockQuantity) * money(stockUnitPrice); else -> money(amount) }, outboundMode = outboundMode,
                                outboundFare = if (isBill) money(outboundFare) else 0.0,
                                returnMode = returnMode, returnFare = if (isBill) money(returnFare) else 0.0,
                                mealDay = if (isBill) money(mealDay) else 0.0,
                                mealNight = if (isBill) money(mealNight) else 0.0,
                                peopleCount = if (isBill) (peopleCount.toIntOrNull() ?: throw IllegalArgumentException("Invalid people count")) else 0,
                                peopleNames = peopleNames, payer = payer, paid = paid,
                                contractCompany = if (isContract) contractCompany.trim() else "",
                                contractMonth = if (isContract) contractMonth.trim() else "",
                                salaryAmount = if (isContract) money(salaryAmount) else 0.0,
                                mobileBillAmount = if (isContract) money(mobileBillAmount) else 0.0,
                                bonusAmount = if (isContract) money(bonusAmount) else 0.0,
                                stockCategory = if (isStock) stockCategory.trim() else "",
                                stockUnit = if (isStock) stockUnit.trim() else "",
                                stockQuantity = if (isStock) money(stockQuantity) else 0.0,
                                stockUnitPrice = if (isStock) money(stockUnitPrice) else 0.0,
                                stockCondition = if (isStock) stockCondition.trim() else ""
                            )
                            scope.launch {
                                if (editing == null) dao.saveWorkRecord(row) else dao.updateWorkRecord(row)
                                clearForm()
                            }
                        } catch (e: Exception) { error = "তারিখ, স্থান, শিরোনাম ও সব টাকার ঘর সঠিকভাবে পূরণ করুন।" }
                    }) { Text(if (editing == null) "সংরক্ষণ" else "আপডেট") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { clearForm() }) { Text("নতুন") }
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
            }
            items(filteredRows, key = { it.id }) { row ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${LocalDate.ofInstant(Instant.ofEpochMilli(row.recordDate), ZoneId.systemDefault())} • ${row.location}")
                        Text("${row.title} — ৳${row.amount}", color = Color.White)
                        if (isContract) {
                            Text("অফিস: ${row.contractCompany} • মাস: ${row.contractMonth}")
                            Text("বেতন ৳${row.salaryAmount} • মোবাইল ৳${row.mobileBillAmount} • বোনাস ৳${row.bonusAmount}")
                        }
                        if (isStock) {
                            Text("ক্যাটাগরি: ${row.stockCategory} • পরিমাণ: ${row.stockQuantity} ${row.stockUnit}")
                            Text("একক মূল্য: ৳${row.stockUnitPrice} • অবস্থা: ${row.stockCondition}")
                        }
                        if (isBill) {
                            Text("যাওয়া: ${row.outboundMode} ৳${row.outboundFare} | ফেরা: ${row.returnMode} ৳${row.returnFare}")
                            Text("দিনের খাবার ৳${row.mealDay} • রাতের খাবার ৳${row.mealNight}")
                            Text("লোক: ${row.peopleCount} ${row.peopleNames} • দিয়েছেন: ${row.payer}")
                            Text(if (row.paid) "পরিশোধিত" else "বাকি", color = if (row.paid) Color.Green else Color.Yellow)
                        }
                        if (row.description.isNotBlank()) Text(row.description)
                        Row {
                            TextButton(onClick = {
                                editing = row.id
                                date = LocalDate.ofInstant(Instant.ofEpochMilli(row.recordDate), ZoneId.systemDefault()).toString()
                                place = row.location; name = row.title; amount = row.amount.toString(); details = row.description
                                outboundMode = row.outboundMode; outboundFare = row.outboundFare.toString()
                                returnMode = row.returnMode; returnFare = row.returnFare.toString()
                                mealDay = row.mealDay.toString(); mealNight = row.mealNight.toString()
                                peopleCount = row.peopleCount.toString(); peopleNames = row.peopleNames
                                payer = row.payer; paid = row.paid
                                contractCompany = row.contractCompany; contractMonth = row.contractMonth
                                salaryAmount = row.salaryAmount.toString(); mobileBillAmount = row.mobileBillAmount.toString()
                                bonusAmount = row.bonusAmount.toString()
                                stockCategory = row.stockCategory; stockUnit = row.stockUnit
                                stockQuantity = row.stockQuantity.toString(); stockUnitPrice = row.stockUnitPrice.toString()
                                stockCondition = row.stockCondition; error = ""
                            }) { Text("সম্পাদনা") }
                            TextButton(onClick = { scope.launch { dao.deleteWorkRecord(row.id) } }) { Text("মুছুন") }
                        }
                    }
                }
            }
        }
    }
}
