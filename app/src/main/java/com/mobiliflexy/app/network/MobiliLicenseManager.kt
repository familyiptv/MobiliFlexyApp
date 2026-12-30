package com.mobiliflexy.app.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemoteConfig(
    val flexyEnabled: Boolean = true,
    val offersEnabled: Boolean = true,
    val ocrEnabled: Boolean = true,
    val biometricRequired: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val minVersionCode: Int = 16,
    val latestVersionName: String = "1.0.9",
    val forceUpdate: Boolean = false,
    val announcement: String = "",
    val ussdFlexyTemplate: String = "*610*{phone}*{amount}*{pin}#",
    val ussdBalanceCode: String = "*222#",
    val ussdOffersCode: String = "*600#"
) {
    companion object {
        fun fromJson(obj: JSONObject?): RemoteConfig {
            if (obj == null) return RemoteConfig()
            return RemoteConfig(
                flexyEnabled = obj.optBoolean("flexyEnabled", true),
                offersEnabled = obj.optBoolean("offersEnabled", true),
                ocrEnabled = obj.optBoolean("ocrEnabled", true),
                biometricRequired = obj.optBoolean("biometricRequired", true),
                maintenanceMode = obj.optBoolean("maintenanceMode", false),
                maintenanceMessage = obj.optString("maintenanceMessage", ""),
                minVersionCode = obj.optInt("minVersionCode", 16),
                latestVersionName = obj.optString("latestVersionName", "1.0.9"),
                forceUpdate = obj.optBoolean("forceUpdate", false),
                announcement = obj.optString("announcement", ""),
                ussdFlexyTemplate = obj.optString("ussdFlexyTemplate", "*610*{phone}*{amount}*{pin}#"),
                ussdBalanceCode = obj.optString("ussdBalanceCode", "*222#"),
                ussdOffersCode = obj.optString("ussdOffersCode", "*600#")
            )
        }
    }
}

sealed class LicenseState {
    object Loading : LicenseState()
    data class Active(val config: RemoteConfig, val customer: String, val expiresAt: String, val daysLeft: Int) : LicenseState()
    data class Maintenance(val message: String) : LicenseState()
    data class Blocked(val reason: String) : LicenseState()
    data class NeedsActivation(val error: String? = null) : LicenseState()
}

class MobiliLicenseManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("mobili_license_prefs", Context.MODE_PRIVATE)

    fun getServerBaseUrl(): String =
        prefs.getString("server_base_url", "http://10.0.2.2:8002/mobili/api")
            ?.trimEnd('/') ?: "http://10.0.2.2:8002/mobili/api"

    fun setServerBaseUrl(url: String) {
        prefs.edit().putString("server_base_url", url.trim().trimEnd('/')).apply()
    }

    @SuppressLint("HardwareIds")
    fun getDeviceId(): String {
        val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "UNKNOWN"
        return "AND-${raw.take(10).uppercase()}"
    }

    fun getDeviceModel(): String = "${Build.MANUFACTURER} ${Build.MODEL}"

    fun getSavedKey(): String = prefs.getString("license_key", "") ?: ""

    private fun saveKey(key: String) {
        prefs.edit().putString("license_key", key.trim().uppercase()).apply()
    }

    suspend fun verifyOnStartup(): LicenseState = withContext(Dispatchers.IO) {
        try {
            val savedKey = getSavedKey()
            val payload = JSONObject().apply {
                put("device_id", getDeviceId())
                if (savedKey.isNotBlank()) put("key", savedKey)
            }
            val res = postJson("${getServerBaseUrl()}/check-license", payload)
            val config = RemoteConfig.fromJson(res.optJSONObject("config"))

            if (config.maintenanceMode) {
                return@withContext LicenseState.Maintenance(
                    config.maintenanceMessage.ifBlank { "التطبيق في وضع الصيانة مؤقتاً." }
                )
            }

            if (res.optBoolean("valid", false)) {
                return@withContext LicenseState.Active(
                    config = config,
                    customer = res.optString("customer", "مستخدم مفعّل"),
                    expiresAt = res.optString("expiresAt", ""),
                    daysLeft = res.optInt("daysLeft", 0)
                )
            }

            val reason = res.optString("reason", "NOT_ACTIVATED")
            val msg = res.optString("message", "يرجى إدخال كود التفعيل")
            if (reason == "DEVICE_BANNED" || reason == "KEY_SUSPENDED") {
                LicenseState.Blocked(msg)
            } else {
                LicenseState.NeedsActivation(if (savedKey.isNotBlank()) msg else null)
            }
        } catch (e: Exception) {
            LicenseState.NeedsActivation("تعذر الاتصال بخادم التفعيل (${getServerBaseUrl()}): ${e.localizedMessage}")
        }
    }

    suspend fun activateWithKey(key: String, appVersion: String = "1.0.9"): LicenseState = withContext(Dispatchers.IO) {
        try {
            val cleanKey = key.trim().uppercase()
            val payload = JSONObject().apply {
                put("key", cleanKey)
                put("device_id", getDeviceId())
                put("device_model", getDeviceModel())
                put("app_version", appVersion)
            }
            val res = postJson("${getServerBaseUrl()}/activate", payload)
            if (res.optBoolean("valid", false)) {
                saveKey(cleanKey)
                val config = RemoteConfig.fromJson(res.optJSONObject("config"))
                val lic = res.optJSONObject("license")
                if (config.maintenanceMode) {
                    LicenseState.Maintenance(config.maintenanceMessage)
                } else {
                    LicenseState.Active(
                        config = config,
                        customer = lic?.optString("customer", "مستخدم مفعّل") ?: "مستخدم مفعّل",
                        expiresAt = lic?.optString("expiresAt", "") ?: "",
                        daysLeft = lic?.optInt("daysLeft", 0) ?: 0
                    )
                }
            } else {
                LicenseState.NeedsActivation(res.optString("error", "كود التفعيل غير صالح"))
            }
        } catch (e: Exception) {
            LicenseState.NeedsActivation("فشل الاتصال بالخادم: ${e.localizedMessage}")
        }
    }

    private fun postJson(endpoint: String, payload: JSONObject): JSONObject {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return JSONObject(text)
    }
}
