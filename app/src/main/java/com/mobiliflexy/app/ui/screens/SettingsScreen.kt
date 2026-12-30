package com.mobiliflexy.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mobiliflexy.app.data.FlexyRepository
import com.mobiliflexy.app.network.MobiliLicenseManager

@Composable
fun SettingsScreen(
    licenseManager: MobiliLicenseManager,
    repo: FlexyRepository,
    onRefreshLicense: () -> Unit
) {
    var serverUrl by remember { mutableStateOf(licenseManager.getServerBaseUrl()) }
    var flexyPin by remember { mutableStateOf(repo.getFlexyPin()) }
    var commission by remember { mutableStateOf(repo.getCommissionRate().toString()) }
    var biometricEnabled by remember { mutableStateOf(repo.isBiometricEnabled()) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("الإعدادات والأمان", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)

        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("معلومات الجهاز والترخيص", fontWeight = FontWeight.ExtraBold)
                Text("Device ID: ${licenseManager.getDeviceId()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                Text("الكود المحفوظ: ${licenseManager.getSavedKey().ifBlank { "غير مفعّل" }}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
        }

        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("رابط خادم لوحة التحكم (API Base URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = flexyPin,
                    onValueChange = { flexyPin = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text("الرقم السري للفليكسي (USSD PIN)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = commission,
                    onValueChange = { commission = it },
                    label = { Text("نسبة العمولة (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("قفل التطبيق بالبصمة عند التشغيل", fontWeight = FontWeight.Bold)
                    Switch(checked = biometricEnabled, onCheckedChange = { biometricEnabled = it })
                }

                Button(
                    onClick = {
                        licenseManager.setServerBaseUrl(serverUrl)
                        repo.setFlexyPin(flexyPin)
                        repo.setCommissionRate(commission.toDoubleOrNull() ?: 3.5)
                        repo.setBiometricEnabled(biometricEnabled)
                        savedMsg = "تم حفظ الإعدادات بنجاح"
                        onRefreshLicense()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ وتحديث الاتصال بالخادم")
                }

                if (!savedMsg.isNullOrBlank()) {
                    Text(savedMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
