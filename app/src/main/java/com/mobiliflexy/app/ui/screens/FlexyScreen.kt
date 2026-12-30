package com.mobiliflexy.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mobiliflexy.app.data.FlexyRepository
import com.mobiliflexy.app.network.RemoteConfig
import com.mobiliflexy.app.ocr.OcrScannerDialog
import com.mobiliflexy.app.ui.theme.MobiliEmerald
import com.mobiliflexy.app.ui.theme.MobiliEmeraldDark
import com.mobiliflexy.app.ui.theme.ObsidianBg
import com.mobiliflexy.app.ussd.UssdExecutor

@Composable
fun FlexyScreen(
    config: RemoteConfig,
    customerName: String,
    daysLeft: Int,
    repo: FlexyRepository,
    preselectedAmount: Int?,
    preselectedOfferLabel: String,
    onTransactionAdded: () -> Unit
) {
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var amountText by remember(preselectedAmount) { mutableStateOf((preselectedAmount ?: 500).toString()) }
    var offerLabel by remember(preselectedOfferLabel) { mutableStateOf(preselectedOfferLabel) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var showOcr by remember { mutableStateOf(false) }

    val callPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) statusMessage = "يرجى السماح بصلاحية الاتصال لتنفيذ USSD"
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showOcr = true else statusMessage = "يرجى السماح بصلاحية الكاميرا لاستخدام OCR"
    }

    val amountInt = amountText.toIntOrNull() ?: 0
    val pin = repo.getFlexyPin()
    val previewCode = UssdExecutor.buildFlexyCode(
        config.ussdFlexyTemplate,
        phone.ifBlank { "06XXXXXXXX" },
        amountInt,
        "••••"
    )

    if (showOcr) {
        OcrScannerDialog(
            onNumberDetected = { scanned ->
                phone = scanned
                showOcr = false
                statusMessage = "تم التقاط الرقم عبر OCR: $scanned"
            },
            onDismiss = { showOcr = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Announcement Banner from Remote Config
        if (config.announcement.isNotBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = config.announcement,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(listOf(MobiliEmeraldDark, MobiliEmerald, ObsidianBg)),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(customerName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("الترخيص نشط • متبقي $daysLeft يوم", color = Color(0xFFD1FAE5), style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!UssdExecutor.hasCallPermission(context)) {
                                callPermLauncher.launch(Manifest.permission.CALL_PHONE)
                            } else {
                                UssdExecutor.sendUssd(context, config.ussdBalanceCode) { _, resp ->
                                    statusMessage = resp
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(config.ussdBalanceCode)
                    }
                }
            }
        }

        if (!config.flexyEnabled) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    "تم إيقاف خدمة الفليكسي مؤقتاً من لوحة التحكم.",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("فليكسي موبيليس ($offerLabel)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        if (config.ocrEnabled) {
                            OutlinedButton(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                        showOcr = true
                                    } else {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مسح OCR")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input -> phone = input.filter { it.isDigit() }.take(10) },
                        label = { Text("رقم موبيليس (06XXXXXXXX)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            offerLabel = "فليكسي"
                            amountText = input.filter { it.isDigit() }.take(5)
                        },
                        label = { Text("المبلغ بالدينار الجزائري (د.ج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(100, 200, 500, 1000, 2000)) { amt ->
                            FilterChip(
                                selected = amountInt == amt,
                                onClick = {
                                    offerLabel = "فليكسي"
                                    amountText = amt.toString()
                                },
                                label = { Text("$amt د.ج") }
                            )
                        }
                    }

                    // USSD Code Preview
                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("كود USSD الجاهز", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                            Text(previewCode, color = MobiliEmerald, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        enabled = !isSending,
                        onClick = {
                            if (!Regex("^06\\d{8}$").matches(phone)) {
                                statusMessage = "يرجى إدخال رقم موبيليس صحيح يبدأ بـ 06 ومكوّن من 10 أرقام."
                                return@Button
                            }
                            if (amountInt < 50) {
                                statusMessage = "الحد الأدنى للفليكسي هو 50 د.ج."
                                return@Button
                            }
                            if (!UssdExecutor.hasCallPermission(context)) {
                                callPermLauncher.launch(Manifest.permission.CALL_PHONE)
                                return@Button
                            }
                            isSending = true
                            val realCode = UssdExecutor.buildFlexyCode(config.ussdFlexyTemplate, phone, amountInt, pin)
                            UssdExecutor.sendUssd(context, realCode) { ok, resp ->
                                isSending = false
                                repo.addTransaction(phone, offerLabel, amountInt, ok, resp)
                                onTransactionAdded()
                                statusMessage = resp
                                if (ok) phone = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تنفيذ التعبئة الآن", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(statusMessage!!, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
