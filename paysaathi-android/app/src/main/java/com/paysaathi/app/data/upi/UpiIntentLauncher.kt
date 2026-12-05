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

data class InstalledUpiAppShortcut(
    val packageName: String,
    val appLabel: String,
)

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
    fun findInstalledUpiAppShortcuts(): List<InstalledUpiAppShortcut> = emptyList()
    fun buildOpenAppHomeIntent(packageName: String): Intent? = null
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
        return queryMatchingActivities(probeIntent).size
    }

    override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation {
        val upiUri = AndroidUpiUriHelper.buildUri(request)
        val baseIntent = Intent(Intent.ACTION_VIEW, upiUri)
        val appCount = queryMatchingActivities(baseIntent).size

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

    /**
     * Discovers installed UPI apps via the declared `upi://pay` query filter so users can safely
     * open their UPI app's main screen to inspect history without triggering a payment intent.
     */
    override fun findInstalledUpiAppShortcuts(): List<InstalledUpiAppShortcut> {
        val pm = context.packageManager
        val probeUri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .build()
        val probeIntent = Intent(Intent.ACTION_VIEW, probeUri)
        return queryMatchingActivities(probeIntent)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim().ifEmpty { pkg }
                InstalledUpiAppShortcut(packageName = pkg, appLabel = label)
            }
            .distinctBy { it.packageName }
    }

    override fun buildOpenAppHomeIntent(packageName: String): Intent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun queryMatchingActivities(intent: Intent) =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }).filter { info ->
            val activityInfo = info.activityInfo
            activityInfo != null && activityInfo.exported && activityInfo.packageName.isNotBlank()
        }

    companion object {
        fun parseActivityResult(resultCode: Int, data: Intent?): RealUpiReturnOutcome {
            val responseString = data?.getStringExtra("response")
            val statusExtra = data?.getStringExtra("Status") ?: data?.getStringExtra("status")
            val txnRefExtra = data?.getStringExtra("txnRef") ?: data?.getStringExtra("txnref")
            val txnIdExtra = data?.getStringExtra("txnId") ?: data?.getStringExtra("txnid")
            val approvalRefExtra = data?.getStringExtra("ApprovalRefNo") ?: data?.getStringExtra("approvalrefno")
            val responseCodeExtra = data?.getStringExtra("responseCode") ?: data?.getStringExtra("responsecode")
            return RealUpiResponseParser.parse(
                resultCode = resultCode,
                responsePayload = responseString,
                statusExtra = statusExtra,
                txnRefExtra = txnRefExtra,
                txnIdExtra = txnIdExtra,
                approvalRefExtra = approvalRefExtra,
                responseCodeExtra = responseCodeExtra,
            )
        }
    }
}
