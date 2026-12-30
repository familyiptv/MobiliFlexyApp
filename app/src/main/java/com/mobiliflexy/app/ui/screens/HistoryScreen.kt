package com.mobiliflexy.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobiliflexy.app.data.FlexyTransaction

@Composable
fun HistoryScreen(transactions: List<FlexyTransaction>) {
    var query by remember { mutableStateOf("") }
    val filtered = if (query.isBlank()) transactions else transactions.filter {
        it.phone.contains(query) || it.type.contains(query, ignoreCase = true) || it.id.contains(query, ignoreCase = true)
    }

    val totalVolume = transactions.filter { it.status == "ناجحة" }.sumOf { it.amount }
    val totalProfit = transactions.filter { it.status == "ناجحة" }.sumOf { it.profit }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("سجل العمليات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("إجمالي المبيعات", style = MaterialTheme.typography.labelSmall)
                    Text("$totalVolume د.ج", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
            }
            Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("صافي الأرباح", style = MaterialTheme.typography.labelSmall)
                    Text("+${String.format("%.1f", totalProfit)} د.ج", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("ابحث برقم 06 أو المرجع...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد عمليات مسجلة بعد.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { tx ->
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tx.phone, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${tx.type} • ${tx.timestamp}", style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${tx.amount} د.ج", fontWeight = FontWeight.Black)
                                Text(
                                    "${tx.status} (+${tx.profit} د.ج)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tx.status == "ناجحة") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
