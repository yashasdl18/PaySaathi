package com.paysaathi.app.data.upi

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.payment.RealUpiResponseParser
import com.paysaathi.app.domain.payment.RealUpiReturnOutcome

/**
 * Android URI builder using `android.net.Uri.Builder` to construct standard `upi://pay` URIs safely
 * without raw unescaped string concatenation.
 */
object AndroidUpiUriHelper {

    fun buildUri(request: RealPaymentRequest): Uri {
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")

        RealPaymentIntentBuilder.buildOrderedQueryParameters(request).forEach { (key, value) ->
            builder.appendQueryParameter(key, value)
        }
        return builder.build()
    }
}

sealed interface UpiAppLaunchPreparation {
    data class Ready(
        val chooserIntent: Intent,
        val uriString: String,
        val compatibleAppCount: Int,
    ) : UpiAppLaunchPreparation

    data class NoCompatibleApp(val message: String) : UpiAppLaunchPreparation
}

interface UpiIntentLauncher {
    fun resolveCompatibleAppCount(): Int
    fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation
}

/**
 * Standard Android implicit `ACTION_VIEW` UPI Intent launcher.
 * Never hardcodes specific UPI app packages and gracefully detects missing compatible apps.
 */
class AndroidUpiIntentLauncher(
    private val context: Context,
) : UpiIntentLauncher {

    override fun resolveCompatibleAppCount(): Int {
        val probeUri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .build()
        val probeIntent = Intent(Intent.ACTION_VIEW, probeUri)
        return queryMatchingActivityCount(probeIntent)
    }

    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation {
        val upiUri = AndroidUpiUriHelper.buildUri(request)
        val baseIntent = Intent(Intent.ACTION_VIEW, upiUri)
        val appCount = queryMatchingActivityCount(baseIntent)

        if (appCount <= 0) {
            return UpiAppLaunchPreparation.NoCompatibleApp(
                "No compatible UPI payment app is installed on this device. Install PhonePe, Google Pay, BHIM, Paytm, or another UPI app to authorize a real payment, or use Demo Simulation Mode instead."
            )
        }

        val chooserIntent = Intent.createChooser(baseIntent, "Pay with UPI App")
        return UpiAppLaunchPreparation.Ready(
            chooserIntent = chooserIntent,
            uriString = upiUri.toString(),
            compatibleAppCount = appCount,
        )
    }

    private fun queryMatchingActivityCount(intent: Intent): Int {
        val pm = context.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved.size
    }

    companion object {
        fun parseActivityResult(resultCode: Int, data: Intent?): RealUpiReturnOutcome {
            val responseString = data?.getStringExtra("response")
            val statusExtra = data?.getStringExtra("Status") ?: data?.getStringExtra("status")
            val txnRefExtra = data?.getStringExtra("txnRef")
            val txnIdExtra = data?.getStringExtra("txnId")
            val approvalRefExtra = data?.getStringExtra("ApprovalRefNo")
            return RealUpiResponseParser.parse(
                resultCode = resultCode,
                responsePayload = responseString,
                statusExtra = statusExtra,
                txnRefExtra = txnRefExtra,
                txnIdExtra = txnIdExtra,
                approvalRefExtra = approvalRefExtra,
            )
        }
    }
}
