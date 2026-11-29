package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Habit
import com.example.tr
import com.example.ui.HabitsViewModel
import com.example.ui.logTimeMetric
import com.example.ui.logPageRangeMetric
import com.example.ui.theme.*
import java.util.Calendar

@Composable
fun HabitMetricEntryDialog(
    habit: Habit,
    viewModel: HabitsViewModel,
    language: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val date by viewModel.selectedDate.collectAsStateWithLifecycle()
    val entries by viewModel.allMetricEntries.collectAsStateWithLifecycle()
    val todaysEntries = entries.filter { it.habitId == habit.id && it.date == date }
    var actualMinutes by remember(habit.id, date) {
        val now = Calendar.getInstance()
        mutableIntStateOf(now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE))
    }
    var bookName by remember(habit.id, date) { mutableStateOf("") }
    var fromPage by remember(habit.id, date) { mutableStateOf("") }
    var toPage by remember(habit.id, date) { mutableStateOf("") }

    fun formatTime(minutes: Int): String {
        val h = (minutes / 60) % 24
        val h12 = if (h % 12 == 0) 12 else h % 12
        return String.format("%d:%02d %s", h12, minutes % 60, if (h < 12) "AM" else "PM")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = AppCard,
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(habit.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                if (habit.metricType == "TIME") {
                    val target = formatTime(habit.timeTargetMinutes)
                    Text(
                        when (habit.timeRule) {
                            "AFTER" -> "Target: at or after $target"
                            "ANY" -> "Target: any time"
                            else -> "Deadline: before or at $target"
                        },
                        color = TextSecondary
                    )
                    Text(tr(language, "Actual time", "Actual time", "Actual time", "Actual time"), color = TextPrimary)
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> actualMinutes = hour * 60 + minute },
                                actualMinutes / 60,
                                actualMinutes % 60,
                                false
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(formatTime(actualMinutes), color = TextPrimary)
                    }
                    Button(
                        onClick = {
                            viewModel.logTimeMetric(habit.id, date, actualMinutes)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr(language, "Save time entry", "Save time entry", "Save time entry", "Save time entry")) }
                    todaysEntries.filter { it.metricType == "TIME" }.forEach { entry ->
                        Text("Logged: ${entry.timeMinutes?.let { formatTime(it) } ?: "—"}", color = TextSecondary)
                    }
                } else {
                    Text(tr(language, "Add reading session", "Add reading session", "Add reading session", "Add reading session"), color = TextSecondary)
                    OutlinedTextField(
                        value = bookName,
                        onValueChange = { bookName = it },
                        label = { Text(tr(language, "Book name", "Book name", "Book name", "Book name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val previousBooks = entries.filter { it.habitId == habit.id && it.metricType == "PAGE_RANGE" }
                        .map { it.label }.filter { it.isNotBlank() }.distinct().take(8)
                    if (previousBooks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            previousBooks.forEach { title ->
                                AssistChip(onClick = { bookName = title }, label = { Text(title) })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fromPage,
                            onValueChange = { fromPage = it.filter(Char::isDigit) },
                            label = { Text(tr(language, "From page", "From page", "From page", "From page")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = toPage,
                            onValueChange = { toPage = it.filter(Char::isDigit) },
                            label = { Text(tr(language, "To page", "To page", "To page", "To page")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val pages = (toPage.toIntOrNull() ?: 0) - (fromPage.toIntOrNull() ?: 1) + 1
                    Text("Pages in this session: ${pages.coerceAtLeast(0)}", color = TextSecondary)
                    Button(
                        enabled = bookName.isNotBlank() && (fromPage.toIntOrNull() ?: 0) > 0 && pages > 0,
                        onClick = {
                            viewModel.logPageRangeMetric(habit.id, date, bookName, fromPage.toInt(), toPage.toInt())
                            fromPage = ""
                            toPage = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr(language, "Add session", "Add session", "Add session", "Add session")) }
                    val total = todaysEntries.filter { it.metricType == "PAGE_RANGE" }.sumOf { (it.amount ?: 0f).toDouble() }.toInt()
                    Text("Today's total: $total pages / ${habit.targetValue.toInt()} pages", color = TextPrimary)
                    todaysEntries.filter { it.metricType == "PAGE_RANGE" }.forEach { entry ->
                        Text("${entry.label}: ${entry.rangeStart}–${entry.rangeEnd} (${entry.amount?.toInt() ?: 0} pages)", color = TextSecondary)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(tr(language, "Close", "Close", "Close", "Close"), color = TextSecondary)
                }
            }
        }
    }
}
