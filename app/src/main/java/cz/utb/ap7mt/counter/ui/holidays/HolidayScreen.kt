package cz.utb.ap7mt.counter.ui.holidays

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HolidayScreen(ui: HolidayUiState, onSelect: (String) -> Unit, onRefresh: () -> Unit) {
    val uri = LocalUriHandler.current
    val dateFormat = remember { DateTimeFormatter.ofPattern("d. M. yyyy") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Odpočet do svátku", style = MaterialTheme.typography.headlineMedium)
            Text("Dnes: ${ui.today.format(dateFormat)}")
            Button(onClick = onRefresh, enabled = !ui.refreshing) { Text(if (ui.refreshing) "Načítám…" else "Obnovit") }
        }
        if (ui.loading) item { CircularProgressIndicator() }
        ui.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
        ui.lastUpdated?.let { time -> item {
            Text("Uloženo: " + Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d. M. yyyy HH:mm")))
        } }
        if (ui.coverageWarning) item { Text("Uložená data nepokrývají celé požadované období. Připojte se a obnovte je.") }
        ui.selected?.let { holiday -> item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(holiday.name, style = MaterialTheme.typography.titleLarge)
                    Text(holiday.date.format(dateFormat))
                    val days = daysUntil(ui.today, holiday.date)
                    Text(if (days == 0L) "Dnes" else "Zbývá dnů: $days", style = MaterialTheme.typography.headlineMedium)
                }
            }
        } }
        if (!ui.loading && ui.available.isEmpty()) item { Text("Pro zvolené období nejsou dostupné žádné svátky.") }
        item { Text("Vyberte svátek", style = MaterialTheme.typography.titleMedium) }
        items(ui.available, key = { it.id }) { holiday ->
            OutlinedButton(onClick = { onSelect(holiday.id) }, modifier = Modifier.fillMaxWidth()) {
                Text((if (holiday.id == ui.selected?.id) "✓ " else "") + "${holiday.date.format(dateFormat)} – ${holiday.name}")
            }
        }
        item {
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/") }) { Text("Zdroj: OpenHolidays API") }
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/faq/") }) { Text("Licence dat: ODbL") }
        }
    }
}
