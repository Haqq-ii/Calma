package com.fantasticefive.calma.feature.student

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fantasticefive.calma.core.designsystem.*
import java.time.LocalDate
import kotlinx.coroutines.delay

internal data class ProgressDay(val date: LocalDate, val entry: DailyEntry?)

internal fun progressDays(entries: List<DailyEntry>, end: LocalDate, period: Int): List<ProgressDay> {
    require(period == 7 || period == 30)
    val byDate = entries.associateBy { it.day }
    return (period - 1 downTo 0).map { offset ->
        val date = end.minusDays(offset.toLong())
        ProgressDay(date, byDate[date])
    }
}

@Composable
internal fun StudentProgress(journal: StudentJournal, history: () -> Unit) {
    val entries by journal.days.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableIntStateOf(7) }
    val today by produceState(LocalDate.now()) {
        while (true) { value = LocalDate.now(); delay(60000L) }
    }
    val days = remember(entries, today, period) { progressDays(entries, today, period) }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        listOf(7, 30).forEach { size ->
            FilterChip(period == size, { period = size }, label = { Text("$size hari") })
        }
    }
    PeriodChart("Mood", days, (5 downTo 1).toList(), "Skala mood 1–5",
        value = { it.mood }, describe = { "$it dari 5" })
    val maxMinutes = days.maxOf { it.entry?.sleep ?: 0 }
    val hourStep = maxOf(2, (maxMinutes + 239) / 240)
    PeriodChart("Durasi tidur", days, (4 downTo 0).map { it * hourStep * 60 }, "Jam tidur",
        value = { it.sleep }, describe = { "${it / 60} jam ${it % 60} menit" }, axisLabel = { (it / 60).toString() })
    val recorded = days.count { it.entry != null }
    Text("$recorded dari $period hari tercatat")
    if (period == 30 && recorded < period) {
        Text("Data belum cukup untuk menunjukkan pola 30 hari yang utuh. Lihat catatan 7 hari atau riwayat harian.")
        TextButton({ period = 7 }) { Text("Lihat 7 hari") }
    }
    TextButton(history) { Text("Riwayat check-in") }
}

@Composable
private fun PeriodChart(
    title: String, days: List<ProgressDay>, ticks: List<Int>, legend: String,
    value: (DailyEntry) -> Int?, describe: (Int) -> String, axisLabel: (Int) -> String = Int::toString,
) {
    val values = days.map { it.entry?.let(value) }
    if (values.all { it == null }) {
        EmptyState(title, "Belum ada catatan pada periode ini.")
        return
    }
    val summary = days.zip(values).joinToString(". ") { (day, measurement) ->
        "${day.date}: " + (measurement?.let(describe) ?: "belum dicatat")
    }
    CalmaCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Column(Modifier.height(Space.chartHeight), verticalArrangement = Arrangement.SpaceBetween) {
                ticks.forEach { Text(axisLabel(it), style = MaterialTheme.typography.bodySmall) }
            }
            Column(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(Space.chartHeight).semantics { contentDescription = summary }) {
                    val inset = Space.xxs.toPx()
                    val height = size.height - 2 * inset
                    val width = size.width - 2 * inset
                    val range = ticks.first() - ticks.last()
                    fun y(v: Int) = inset + height * (ticks.first() - v) / range
                    ticks.forEach { drawLine(Ocean.border, Offset(0f, y(it)), Offset(size.width, y(it))) }
                    var previous: Offset? = null
                    values.forEachIndexed { index, measurement ->
                        val point = measurement?.let { Offset(inset + width * index / days.lastIndex, y(it)) }
                        if (point != null) {
                            previous?.let { drawLine(Ocean.primary, it, point, Space.micro.toPx()) }
                            drawCircle(Ocean.primary, inset, point)
                        }
                        previous = point
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (mark in 0..6) {
                        val date = days[(mark * days.lastIndex + 3) / 6].date
                        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text(legend, style = MaterialTheme.typography.bodySmall)
    }
}
