package com.mobiliflexy.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FlexyOffer(
    val id: String,
    val name: String,
    val category: String,
    val price: Int,
    val description: String,
    val ussdCode: String
)

data class FlexyTransaction(
    val id: String,
    val phone: String,
    val type: String,
    val amount: Int,
    val profit: Double,
    val status: String,
    val timestamp: String,
    val ussdResponse: String
)

class FlexyRepository(context: Context) {
    private val prefs = context.getSharedPreferences("mobili_flexy_data", Context.MODE_PRIVATE)

    fun getFlexyPin(): String = prefs.getString("flexy_pin", "0000") ?: "0000"
    fun setFlexyPin(pin: String) = prefs.edit().putString("flexy_pin", pin).apply()

    fun getCommissionRate(): Double = prefs.getFloat("commission_rate", 3.5f).toDouble()
    fun setCommissionRate(rate: Double) = prefs.edit().putFloat("commission_rate", rate.toFloat()).apply()

    fun isBiometricEnabled(): Boolean = prefs.getBoolean("biometric_enabled", true)
    fun setBiometricEnabled(enabled: Boolean) = prefs.edit().putBoolean("biometric_enabled", enabled).apply()

    fun getDefaultOffers(): List<FlexyOffer> = listOf(
        FlexyOffer("m1", "PixX 500", "PixX", 500, "إنترنت + مكالمات صالحة 15 يوماً", "*600*1#"),
        FlexyOffer("m2", "PixX 1000", "PixX", 1000, "30 جيغا + مكالمات غير محدودة نحو موبيليس", "*600*2#"),
        FlexyOffer("m3", "Sama 1000", "Sama", 1000, "مكالمات + رصيد إنترنت شهري", "*600*5#"),
        FlexyOffer("m4", "Sama 2000", "Sama", 2000, "باقة شهرية شاملة 80 جيغا ومكالمات", "*600*6#"),
        FlexyOffer("m5", "Pass 200", "إنترنت", 200, "إنترنت سريع صالح لمدة 48 ساعة", "*600*3#"),
        FlexyOffer("m6", "Pass 100", "إنترنت", 100, "باقة إنترنت يومية سريعة", "*600*4#")
    )

    fun getTransactions(): List<FlexyTransaction> {
        val raw = prefs.getString("transactions_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FlexyTransaction(
                id = o.optString("id"),
                phone = o.optString("phone"),
                type = o.optString("type"),
                amount = o.optInt("amount"),
                profit = o.optDouble("profit"),
                status = o.optString("status"),
                timestamp = o.optString("timestamp"),
                ussdResponse = o.optString("ussdResponse")
            )
        }
    }

    fun addTransaction(phone: String, type: String, amount: Int, success: Boolean, ussdResponse: String): FlexyTransaction {
        val rate = getCommissionRate()
        val profit = if (success) ((amount * rate / 100.0) * 10.0).toInt() / 10.0 else 0.0
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val tx = FlexyTransaction(
            id = "MB-${(1000..9999).random()}",
            phone = phone,
            type = type,
            amount = amount,
            profit = profit,
            status = if (success) "ناجحة" else "فاشلة",
            timestamp = fmt.format(Date()),
            ussdResponse = ussdResponse
        )
        val current = getTransactions().toMutableList()
        current.add(0, tx)
        val arr = JSONArray()
        current.take(200).forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("phone", item.phone)
                put("type", item.type)
                put("amount", item.amount)
                put("profit", item.profit)
                put("status", item.status)
                put("timestamp", item.timestamp)
                put("ussdResponse", item.ussdResponse)
            })
        }
        prefs.edit().putString("transactions_json", arr.toString()).apply()
        return tx
    }
}
