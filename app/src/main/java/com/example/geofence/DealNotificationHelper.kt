package com.example.geofence

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.engine.RecommendationResult
import com.example.domain.model.BankDeal
import com.example.domain.model.MerchantLocation
import com.example.domain.model.WalletCard
import java.text.NumberFormat
import java.util.Locale

object DealNotificationHelper {

    const val CHANNEL_ID = "bachat_deals_channel"
    const val NEW_OFFERS_CHANNEL_ID = "bachat_new_offers_channel"
    const val REMINDERS_CHANNEL_ID = "bachat_reminders_channel"
    const val EXTRA_MERCHANT_ID = "extra_merchant_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nearby Card Deal Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Instant bank card discount verdicts when you arrive at partner merchants."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(NEW_OFFERS_CHANNEL_ID) == null) {
                val offersChannel = NotificationChannel(
                    NEW_OFFERS_CHANNEL_ID,
                    "New Wallet Card Offers",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Alerts for newly launched discounts matching cards in your Wallet."
                }
                manager.createNotificationChannel(offersChannel)
            }
            if (manager.getNotificationChannel(REMINDERS_CHANNEL_ID) == null) {
                val remindersChannel = NotificationChannel(
                    REMINDERS_CHANNEL_ID,
                    "Renewal & Weekend Digests",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Annual fee waiver countdown reminders and Friday weekend deal summaries."
                }
                manager.createNotificationChannel(remindersChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showMerchantDealNotification(
        context: Context,
        merchant: MerchantLocation,
        result: RecommendationResult
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val title = "📍 ${merchant.brandName} Detected — Best Card Ready"
        val best = result.bestWalletMatch
        val better = result.betterUnownedOptions.firstOrNull()
        val curr = result.currencyCode

        val body = when {
            best != null && best.savedAmount > 0 && better != null -> {
                "Use your ${best.card.shortTitle} (${best.deal.discountPercent}% off, save ${formatMoney(best.savedAmount, curr)}). Tip: ${better.recommendedCardTitle} gives ${better.deal.discountPercent}% off."
            }
            best != null && best.savedAmount > 0 -> {
                "Use your ${best.card.shortTitle} (${best.deal.discountPercent}% off, save ${formatMoney(best.savedAmount, curr)}) — best deal unlocked!"
            }
            better != null -> {
                "No wallet match yet. Tip: ${better.recommendedCardTitle} gives ${better.deal.discountPercent}% off (save ${formatMoney(better.savedAmount, curr)})."
            }
            else -> {
                "Check active bank card promotions available at ${merchant.brandName}."
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MERCHANT_ID, merchant.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            merchant.brandId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bachat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(merchant.brandId.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showNewOfferNotification(
        context: Context,
        card: WalletCard,
        deal: BankDeal
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val title = "New Offer for your ${card.bank} ${card.network}"
        val body = "${deal.discountPercent}% off on ${deal.merchantName} (up to ${formatMoney(deal.maxCapAmount, deal.currencyCode)}). ${deal.notes}"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            deal.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NEW_OFFERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bachat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(deal.id.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showRenewalReminderNotification(
        context: Context,
        card: WalletCard,
        daysUntilRenewal: Long
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val feeText = if (card.annualFeePkr > 0) "PKR ${formatPkr(card.annualFeePkr)} fee" else "annual fee"
        val title = "${card.shortTitle} renews in $daysUntilRenewal days"
        val body = "Spend PKR ${formatPkr(card.remainingFeeSpendPkr)} more before ${card.renewalMonth} to waive your $feeText."

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ("renewal_${card.id}_$daysUntilRenewal").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bachat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify(("renewal_${card.id}").hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showWeekendDigestNotification(
        context: Context,
        lines: List<String>,
        expiringCount: Int
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context) || lines.isEmpty()) return false

        val title = if (expiringCount > 0) {
            "Weekend Deals Ready • $expiringCount ending soon"
        } else {
            "Your Weekend Dining & Cinema Deals"
        }
        val summary = lines.joinToString("\n")

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            "weekend_digest".hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bachat)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context)
                .notify("weekend_digest".hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun formatPkr(amount: Int): String =
        NumberFormat.getNumberInstance(Locale.US).format(amount)

    fun formatMoney(amount: Int, currencyCode: String = "PKR"): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
        return when (currencyCode.uppercase()) {
            "USD" -> "$$formatted"
            "GBP" -> "£$formatted"
            "MYR" -> "RM $formatted"
            "SGD" -> "S$$formatted"
            else -> "${currencyCode.uppercase()} $formatted"
        }
    }
}
