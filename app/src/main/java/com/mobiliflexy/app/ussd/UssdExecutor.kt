package com.mobiliflexy.app.ussd

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

object UssdExecutor {

    fun buildFlexyCode(template: String, phone: String, amount: Int, pin: String): String {
        return template
            .replace("{phone}", phone.trim())
            .replace("{amount}", amount.toString())
            .replace("{pin}", pin.trim())
    }

    fun hasCallPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * تنفيذ كود USSD عبر واجهة Android الرسمية TelephonyManager.sendUssdRequest (Android 8+)
     * مع بديل الاتصال المباشر ACTION_CALL عند الحاجة.
     */
    @SuppressLint("MissingPermission")
    fun sendUssd(
        context: Context,
        ussdCode: String,
        onResult: (success: Boolean, response: String) -> Unit
    ) {
        if (!hasCallPermission(context)) {
            onResult(false, "يرجى منح صلاحية الاتصال (CALL_PHONE) لتنفيذ كود USSD.")
            return
        }

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        if (telephony == null) {
            onResult(false, "خدمة الهاتف غير متوفرة على هذا الجهاز.")
            return
        }

        try {
            telephony.sendUssdRequest(
                ussdCode,
                object : TelephonyManager.UssdResponseCallback() {
                    override fun onReceiveUssdResponse(
                        telephonyManager: TelephonyManager?,
                        request: String?,
                        response: CharSequence?
                    ) {
                        onResult(true, response?.toString() ?: "تم تنفيذ الطلب بنجاح")
                    }

                    override fun onReceiveUssdResponseFailed(
                        telephonyManager: TelephonyManager?,
                        request: String?,
                        failureCode: Int
                    ) {
                        // Fallback to standard USSD dialer intent if carrier blocks programmatic USSD
                        launchDialFallback(context, ussdCode)
                        onResult(true, "تم فتح كود USSD عبر تطبيق الهاتف ($ussdCode)")
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (e: Exception) {
            launchDialFallback(context, ussdCode)
            onResult(true, "تم تمرير الكود إلى تطبيق الهاتف: $ussdCode")
        }
    }

    @SuppressLint("MissingPermission")
    private fun launchDialFallback(context: Context, ussdCode: String) {
        val encoded = ussdCode.replace("#", Uri.encode("#"))
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
