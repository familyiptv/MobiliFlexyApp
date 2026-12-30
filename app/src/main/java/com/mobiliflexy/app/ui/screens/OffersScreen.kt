package com.mobiliflexy.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobiliflexy.app.data.FlexyOffer
import com.mobiliflexy.app.data.FlexyRepository
import com.mobiliflexy.app.network.RemoteConfig

@Composable
fun OffersScreen(
    config: RemoteConfig,
    repo: FlexyRepository,
    onSelectOffer: (FlexyOffer) -> Unit
) {
    if (!config.offersEnabled) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("قسم العروض معطّل حالياً من لوحة التحكم.", fontWeight = FontWeight.Bold)
        }
        return
    }

    val offers = remember { repo.getDefaultOffers() }
    val categories = listOf("الكل", "PixX", "Sama", "إنترنت")
    var selectedCat by remember { mutableStateOf("الكل") }
    val filtered = if (selectedCat == "الكل") offers else offers.filter { it.category == selectedCat }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("عروض وباقات موبيليس", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.id }) { offer ->
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(offer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(offer.ussdCode, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(offer.description, style = MaterialTheme.typography.bodySmall)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${offer.price} د.ج",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black
                            )
                            Button(onClick = { onSelectOffer(offer) }) {
                                Text("تعبئة العرض")
                            }
                        }
                    }
                }
            }
        }
    }
}
