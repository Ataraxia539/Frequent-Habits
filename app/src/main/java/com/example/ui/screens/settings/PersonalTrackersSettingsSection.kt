package com.example.ui.screens.settings

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabase
import com.example.data.ReadingBook
import com.example.data.ReadingDayGoal
import com.example.data.ReadingSession
import com.example.data.SleepLog
import com.example.tr
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatClock(minutes: Int?): String {
    if (minutes == null) return "—"
    val hour24 = (minutes / 60) % 24
    val minute = minutes % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) { 0 -> 12; else -> h }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, suffix)
}

private fun durationLabel(bed: Int?, wake: Int?): String {
    if (bed == null || wake == null) return "—"
    var duration = wake - bed
    if (duration <= 0) duration += 24 * 60
    return "${duration / 60}h${duration % 60}m"
}

private fun targetDelta(actual: Int?, target: Int?): String {
    if (actual == null || target == null) return "—"
    val delta = ((actual - target + 720) % 1440 + 1440) % 1440 - 720
    return when {
        delta == 0 -> "On time"
        delta < 0 -> "${-delta} min early"
        else -> "${delta} min late"
    }
}

fun LazyListScope.PersonalTrackersSettingsSection(language: String) {
    item {
    val context = LocalContext.current
    val db = remember(context) { AppDatabase.getDatabase(context) }
    val dao = remember(db) { db.sleepReadingDao() }
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    var selectedDate by remember { mutableStateOf(today) }
    val dateString = selectedDate.format(dateFormatter)
    val sleepLog by dao.observeSleepLog(dateString).collectAsState(initial = null)
    val books by dao.observeBooks().collectAsState(initial = emptyList())
    val readingSessions by dao.observeReadingSessions(dateString).collectAsState(initial = emptyList())
    val readingDayGoal by dao.observeReadingDayGoal(dateString).collectAsState(initial = null)
    val allReading by dao.observeAllReadingSessions().collectAsState(initial = emptyList())
    val allSleep by dao.observeSleepLogs().collectAsState(initial = emptyList())
    val prefs = remember(context) { context.getSharedPreferences("personal_tracker_settings", android.content.Context.MODE_PRIVATE) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var sleepMode by remember { mutableStateOf(prefs.getString("sleep_mode", "BOTH") ?: "BOTH") }
    var bedTarget by remember { mutableIntStateOf(prefs.getInt("bed_target", 22 * 60)) }
    var wakeTarget by remember { mutableIntStateOf(prefs.getInt("wake_target", 7 * 60)) }
    var readingMode by remember { mutableStateOf(prefs.getString("reading_mode", "DAILY_GOAL") ?: "DAILY_GOAL") }
    var pageGoal by remember { mutableIntStateOf(prefs.getInt("reading_page_goal", 20)) }
    var bookName by remember { mutableStateOf("") }
    var fromPage by remember { mutableStateOf("") }
    var toPage by remember { mutableStateOf("") }
    var selectedBookId by remember { mutableIntStateOf(0) }

    fun persistSleepMode(value: String) {
        sleepMode = value
        prefs.edit().putString("sleep_mode", value).apply()
    }
    fun persistReadingMode(value: String) {
        readingMode = value
        prefs.edit().putString("reading_mode", value).apply()
    }
    fun chooseTime(initial: Int, onChosen: (Int) -> Unit) {
        TimePickerDialog(context, { _, hour, minute -> onChosen(hour * 60 + minute) },
            (initial / 60) % 24, initial % 60, false).show()
    }
    fun saveSleepField(isBedtime: Boolean, value: Int) {
        scope.launch {
            val old = dao.getSleepLog(dateString)
            val mode = sleepMode
            dao.saveSleepLog(
                (old ?: SleepLog(sleepDate = dateString, trackingMode = mode))
                    .copy(
                        trackingMode = old?.trackingMode ?: mode,
                        bedtimeMinutes = if (isBedtime) value else old?.bedtimeMinutes,
                        wakeTimeMinutes = if (isBedtime) old?.wakeTimeMinutes else value,
                        bedtimeTargetMinutes = old?.bedtimeTargetMinutes ?: if (mode != "WAKE_ONLY") bedTarget else null,
                        wakeTargetMinutes = old?.wakeTargetMinutes ?: if (mode != "BED_ONLY") wakeTarget else null,
                        updatedAt = System.currentTimeMillis()
                    )
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text(tr(language, "ঘুম", "Sleep")) })
            FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text(tr(language, "বই পড়া", "Reading")) })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr(language, "তারিখ", "Date"), fontWeight = FontWeight.SemiBold)
            TextButton(onClick = {
                DatePickerDialog(context, { _, y, m, d -> selectedDate = LocalDate.of(y, m + 1, d) },
                    selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth).show()
            }) { Text(selectedDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))) }
        }

        if (selectedTab == 0) {
            Text(tr(language, "Sleep Tracking", "Sleep Tracking"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(tr(language, "একসাথে অথবা শুধু bedtime / wake-up ট্র্যাক করো।", "Track both bedtime and wake-up, or either one independently."))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("BOTH" to tr(language, "দুটিই", "Both"), "BED_ONLY" to tr(language, "শুধু ঘুমাতে যাওয়া", "Bedtime only"), "WAKE_ONLY" to tr(language, "শুধু ঘুম থেকে ওঠা", "Wake-up only")).forEach { (key, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sleepMode == key, onClick = {
                            persistSleepMode(key)
                            scope.launch { dao.getSleepLog(dateString)?.let { dao.saveSleepLog(it.copy(trackingMode = key, updatedAt = System.currentTimeMillis())) } }
                        })
                        Text(label)
                    }
                }
            }
            if (sleepMode != "WAKE_ONLY") {
                OutlinedButton(onClick = { chooseTime(sleepLog?.bedtimeTargetMinutes ?: bedTarget) { bedTarget = it; prefs.edit().putInt("bed_target", it).apply() } }) {
                    Text("${tr(language, "লক্ষ্য bedtime", "Bedtime target")}: ${formatClock(sleepLog?.bedtimeTargetMinutes ?: bedTarget)}")
                }
                OutlinedButton(onClick = { chooseTime(sleepLog?.bedtimeMinutes ?: bedTarget) { saveSleepField(true, it) } }) {
                    Text("${tr(language, "বাস্তবে ঘুমিয়েছি", "Actual bedtime")}: ${formatClock(sleepLog?.bedtimeMinutes)}")
                }
                Text("${targetDelta(sleepLog?.bedtimeMinutes, sleepLog?.bedtimeTargetMinutes ?: bedTarget)} • ${if (sleepLog?.bedtimeMinutes == null) tr(language, "এখনো লগ হয়নি", "Not logged") else if (targetDelta(sleepLog?.bedtimeMinutes, sleepLog?.bedtimeTargetMinutes ?: bedTarget).let { !it.contains("late") }) tr(language, "সফল", "Success") else tr(language, "ব্যর্থ", "Failed")}")
            }
            if (sleepMode != "BED_ONLY") {
                OutlinedButton(onClick = { chooseTime(sleepLog?.wakeTargetMinutes ?: wakeTarget) { wakeTarget = it; prefs.edit().putInt("wake_target", it).apply() } }) {
                    Text("${tr(language, "লক্ষ্য wake-up", "Wake-up target")}: ${formatClock(sleepLog?.wakeTargetMinutes ?: wakeTarget)}")
                }
                OutlinedButton(onClick = { chooseTime(sleepLog?.wakeTimeMinutes ?: wakeTarget) { saveSleepField(false, it) } }) {
                    Text("${tr(language, "বাস্তবে উঠেছি", "Actual wake-up")}: ${formatClock(sleepLog?.wakeTimeMinutes)}")
                }
                Text("${targetDelta(sleepLog?.wakeTimeMinutes, sleepLog?.wakeTargetMinutes ?: wakeTarget)} • ${if (sleepLog?.wakeTimeMinutes == null) tr(language, "এখনো লগ হয়নি", "Not logged") else if (targetDelta(sleepLog?.wakeTimeMinutes, sleepLog?.wakeTargetMinutes ?: wakeTarget).let { !it.contains("late") }) tr(language, "সফল", "Success") else tr(language, "ব্যর্থ", "Failed")}")
            }
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr(language, "মোট ঘুম", "Total sleep"), fontWeight = FontWeight.SemiBold)
                    Text(durationLabel(sleepLog?.bedtimeMinutes, sleepLog?.wakeTimeMinutes), style = MaterialTheme.typography.headlineMedium)
                }
            }
            Text(tr(language, "সাম্প্রতিক ঘুমের রেকর্ড", "Recent sleep records"), fontWeight = FontWeight.Bold)
            allSleep.take(7).forEach { log ->
                Text("${log.sleepDate}  •  ${durationLabel(log.bedtimeMinutes, log.wakeTimeMinutes)}")
            }
        } else {
            Text(tr(language, "Book Reading", "Book Reading"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(tr(language, "প্রতিটি সেশন আলাদা করে যোগ করো; একদিনে একাধিক বই ও সেশন রাখা যাবে।", "Add each session separately; multiple books and sessions per day are supported."))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("DAILY_GOAL" to tr(language, "দৈনিক পৃষ্ঠা লক্ষ্য", "Daily page goal"), "LOG_ONLY" to tr(language, "শুধু লগ", "Log only"), "FLEXIBLE" to tr(language, "Flexible mode", "Flexible mode")).forEach { (key, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = readingMode == key, onClick = { persistReadingMode(key) })
                        Text(label)
                    }
                }
            }
            if (readingMode == "DAILY_GOAL") {
                OutlinedTextField(value = pageGoal.toString(), onValueChange = { it.toIntOrNull()?.let { n -> pageGoal = n.coerceAtLeast(1); prefs.edit().putInt("reading_page_goal", pageGoal).apply() } },
                    label = { Text(tr(language, "দৈনিক পৃষ্ঠা লক্ষ্য", "Daily page goal")) }, singleLine = true)
            }
            OutlinedTextField(value = bookName, onValueChange = { bookName = it; selectedBookId = 0 },
                label = { Text(tr(language, "বইয়ের নাম", "Book name")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (books.isNotEmpty()) {
                Text(tr(language, "আগে যোগ করা বই", "Saved books"), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    books.take(5).forEach { book ->
                        AssistChip(onClick = { bookName = book.name; selectedBookId = book.id }, label = { Text(book.name, maxLines = 1) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fromPage, onValueChange = { fromPage = it.filter(Char::isDigit) }, label = { Text(tr(language, "শুরু পৃষ্ঠা", "From page")) }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = toPage, onValueChange = { toPage = it.filter(Char::isDigit) }, label = { Text(tr(language, "শেষ পৃষ্ঠা", "To page")) }, modifier = Modifier.weight(1f), singleLine = true)
            }
            val from = fromPage.toIntOrNull()
            val to = toPage.toIntOrNull()
            val pages = if (from != null && to != null && to >= from) to - from + 1 else 0
            Text("${tr(language, "মোট পড়া", "Pages read")}: $pages")
            Button(
                enabled = bookName.isNotBlank() && pages > 0,
                onClick = {
                    scope.launch {
                        val normalized = bookName.trim().lowercase(Locale.ROOT)
                        var book = dao.getBookByNormalizedName(normalized)
                        if (book == null) {
                            val id = dao.insertBook(ReadingBook(name = bookName.trim(), normalizedName = normalized))
                            book = if (id > 0) ReadingBook(id = id.toInt(), name = bookName.trim(), normalizedName = normalized)
                                else dao.getBookByNormalizedName(normalized)
                        }
                        if (book != null) {
                            if (dao.getReadingDayGoal(dateString) == null) {
                                dao.saveReadingDayGoal(ReadingDayGoal(readingDate = dateString, goalMode = readingMode, pageGoal = pageGoal))
                            }
                            dao.insertReadingSession(ReadingSession(readingDate = dateString, bookId = book.id, bookName = book.name, fromPage = from!!, toPage = to!!, pagesRead = pages))
                            bookName = ""; fromPage = ""; toPage = ""; selectedBookId = 0
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(tr(language, "রিডিং সেশন সংরক্ষণ", "Save reading session")) }

            val todayPages = readingSessions.sumOf { it.pagesRead }
            val dayGoalMode = readingDayGoal?.goalMode ?: readingMode
            val dayPageGoal = readingDayGoal?.pageGoal ?: pageGoal
            val weeklyPages = allReading.filter { runCatching { LocalDate.parse(it.readingDate).let { d -> !d.isBefore(selectedDate.minusDays(6)) && !d.isAfter(selectedDate) } }.getOrDefault(false) }.sumOf { it.pagesRead }
            val monthlyPages = allReading.filter { it.readingDate.startsWith(selectedDate.format(DateTimeFormatter.ofPattern("yyyy-MM"))) }.sumOf { it.pagesRead }
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${tr(language, "আজকের পৃষ্ঠা", "Pages this day")}: $todayPages")
                    Text("${tr(language, "গত ৭ দিন", "Last 7 days")}: $weeklyPages")
                    Text("${tr(language, "এই মাস", "This month")}: $monthlyPages")
                    if (dayGoalMode == "DAILY_GOAL") Text("${tr(language, "লক্ষ্য", "Goal")}: $todayPages / $dayPageGoal • ${if (todayPages >= dayPageGoal) tr(language, "সম্পন্ন", "Completed") else tr(language, "চলছে", "In progress")}")
                    if (dayGoalMode == "LOG_ONLY") Text(tr(language, "কোনো দৈনিক লক্ষ্য নেই", "No daily target"))
                    if (dayGoalMode == "FLEXIBLE") Text(tr(language, "যতটুকু পড়বে, ততটুকুই রেকর্ড হবে", "Read at your own pace; every page is recorded"))
                }
            }
            Text(tr(language, "বইভিত্তিক মোট পড়া", "Pages by book"), fontWeight = FontWeight.Bold)
            allReading.groupBy { it.bookName }.toList().sortedByDescending { it.second.sumOf { session -> session.pagesRead } }.forEach { (name, sessions) ->
                Text("$name • ${sessions.sumOf { it.pagesRead }} pages • ${sessions.size} sessions")
            }
            Text(tr(language, "এই দিনের সেশন", "Sessions for this day"), fontWeight = FontWeight.Bold)
            readingSessions.forEach { session ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(session.bookName, fontWeight = FontWeight.SemiBold)
                            Text("p. ${session.fromPage}–${session.toPage} • ${session.pagesRead} pages")
                        }
                        IconButton(onClick = { scope.launch { dao.deleteReadingSession(session.id) } }) {
                            Icon(Icons.Default.Delete, contentDescription = tr(language, "মুছুন", "Delete"))
                        }
                    }
                }
            }
        }
    }
    }
}
