package com.mobiliflexy.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.mobiliflexy.app.data.FlexyRepository
import com.mobiliflexy.app.network.LicenseState
import com.mobiliflexy.app.network.MobiliLicenseManager
import com.mobiliflexy.app.security.BiometricHelper
import com.mobiliflexy.app.ui.screens.FlexyScreen
import com.mobiliflexy.app.ui.screens.HistoryScreen
import com.mobiliflexy.app.ui.screens.OffersScreen
import com.mobiliflexy.app.ui.screens.SettingsScreen
import com.mobiliflexy.app.ui.theme.MobiliFlexyTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val licenseManager = MobiliLicenseManager(this)
        val repository = FlexyRepository(this)

        setContent {
            MobiliFlexyTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        MobiliFlexyRoot(
                            activity = this,
                            licenseManager = licenseManager,
                            repo = repository
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MobiliFlexyRoot(
    activity: FragmentActivity,
    licenseManager: MobiliLicenseManager,
    repo: FlexyRepository
) {
    val scope = rememberCoroutineScope()
    var licenseState by remember { mutableStateOf<LicenseState>(LicenseState.Loading) }
    var unlocked by remember { mutableStateOf(!repo.isBiometricEnabled()) }
    var bioError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        licenseState = licenseManager.verifyOnStartup()
    }

    // Biometric Gate if required by local setting or Remote Config
    val activeState = licenseState as? LicenseState.Active
    val mustAuth = (repo.isBiometricEnabled() || activeState?.config?.biometricRequired == true) && !unlocked

    if (activeState != null && mustAuth && BiometricHelper.isAvailable(activity)) {
        LaunchedEffect(Unit) {
            BiometricHelper.authenticate(
                activity = activity,
                onSuccess = { unlocked = true },
                onError = { bioError = it }
            )
        }
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mobili Flexy محمي بالبصمة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                if (!bioError.isNullOrBlank()) Text(bioError!!, color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    BiometricHelper.authenticate(
                        activity = activity,
                        onSuccess = { unlocked = true },
                        onError = { bioError = it }
                    )
                }) {
                    Text("فتح بالبصمة / الرمز")
                }
            }
        }
        return
    }

    when (val current = licenseState) {
        is LicenseState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("جاري الاتصال بلوحة التفعيل...")
                }
            }
        }

        is LicenseState.Maintenance -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("وضع الصيانة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    Text(current.message)
                    Button(onClick = {
                        scope.launch {
                            licenseState = LicenseState.Loading
                            licenseState = licenseManager.verifyOnStartup()
                        }
                    }) { Text("إعادة المحاولة") }
                }
            }
        }

        is LicenseState.Blocked -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تم إيقاف الوصول", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Black)
                    Text(current.reason)
                    Text("Device ID: ${licenseManager.getDeviceId()}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        is LicenseState.NeedsActivation -> {
            var keyInput by remember { mutableStateOf(licenseManager.getSavedKey()) }
            var serverInput by remember { mutableStateOf(licenseManager.getServerBaseUrl()) }

            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("تفعيل Mobili Flexy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    Text("معرّف الجهاز: ${licenseManager.getDeviceId()}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("كود التفعيل (MOBI-XXXX-XXXX)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = serverInput,
                        onValueChange = { serverInput = it },
                        label = { Text("رابط الخادم (API URL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!current.error.isNullOrBlank()) {
                        Text(current.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            licenseManager.setServerBaseUrl(serverInput)
                            scope.launch {
                                licenseState = LicenseState.Loading
                                licenseState = licenseManager.activateWithKey(keyInput)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("تفعيل التطبيق الآن", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        is LicenseState.Active -> {
            var tab by remember { mutableIntStateOf(0) }
            var preselectedAmount by remember { mutableStateOf<Int?>(null) }
            var preselectedOffer by remember { mutableStateOf("فليكسي") }
            var txList by remember { mutableStateOf(repo.getTransactions()) }

            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Send, null) }, label = { Text("فليكسي") })
                        NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.LocalOffer, null) }, label = { Text("العروض") })
                        NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("السجل") })
                        NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("الإعدادات") })
                    }
                }
            ) { innerPadding ->
                Box(Modifier.padding(innerPadding)) {
                    when (tab) {
                        0 -> FlexyScreen(
                            config = current.config,
                            customerName = current.customer,
                            daysLeft = current.daysLeft,
                            repo = repo,
                            preselectedAmount = preselectedAmount,
                            preselectedOfferLabel = preselectedOffer,
                            onTransactionAdded = { txList = repo.getTransactions() }
                        )
                        1 -> OffersScreen(
                            config = current.config,
                            repo = repo,
                            onSelectOffer = { offer ->
                                preselectedAmount = offer.price
                                preselectedOffer = offer.name
                                tab = 0
                            }
                        )
                        2 -> HistoryScreen(transactions = txList)
                        3 -> SettingsScreen(
                            licenseManager = licenseManager,
                            repo = repo,
                            onRefreshLicense = {
                                scope.launch {
                                    licenseState = LicenseState.Loading
                                    licenseState = licenseManager.verifyOnStartup()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
