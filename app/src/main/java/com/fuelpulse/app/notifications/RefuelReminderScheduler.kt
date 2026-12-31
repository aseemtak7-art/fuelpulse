package com.fuelpulse.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fuelpulse.app.MainActivity
import com.fuelpulse.app.R
import com.fuelpulse.app.data.FuelRepository
import com.fuelpulse.app.model.FuelCalculator
import com.fuelpulse.app.model.VehicleAnalytics
import kotlin.math.roundToInt

object RefuelReminderScheduler {
    const val CHANNEL_ID = "fuelpulse_refuel_alerts"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    private const val REQUEST_CODE = 7001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Refuel Warnings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts you on the day your bike or car needs petrol based on mileage."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleForAnalytics(
        context: Context,
        analytics: VehicleAnalytics,
        enabled: Boolean,
        hinglish: Boolean = true
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RefuelReminderReceiver::class.java)
        val existingPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(existingPending)

        if (!enabled) return
        val triggerAt = analytics.predictedRefuelDateMs ?: return
        val safeTrigger = maxOf(System.currentTimeMillis() + 5_000L, triggerAt)

        val title = if (hinglish) {
            "Petrol Warning: ${analytics.vehicle.name}"
        } else {
            "Refuel Reminder: ${analytics.vehicle.name}"
        }
        val warnKm = analytics.vehicle.reserveWarningKm.roundToInt()
        val body = if (hinglish) {
            if (analytics.remainingKm <= analytics.vehicle.reserveWarningKm) {
                "Sirf ~${analytics.remainingKm.roundToInt()} km bacha hai (alert: $warnKm km, avg ${"%.1f".format(analytics.averageMileageKmpl)} km/L). Aaj petrol bharwa lo!"
            } else {
                "Average ${"%.1f".format(analytics.averageMileageKmpl)} km/L ke hisaab se " +
                    "ab ~${warnKm} km hi bacha hoga. Aaj petrol bharwa lo!"
            }
        } else {
            if (analytics.remainingKm <= analytics.vehicle.reserveWarningKm) {
                "Only ~${analytics.remainingKm.roundToInt()} km left (alert at $warnKm km, ${"%.1f".format(analytics.averageMileageKmpl)} km/L avg). Time to refuel!"
            } else {
                "At ${"%.1f".format(analytics.averageMileageKmpl)} km/L average, " +
                    "only ~$warnKm km range remains. Time to refuel!"
            }
        }

        val alertIntent = Intent(context, RefuelReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
    }

    fun showNotificationNow(context: Context, title: String, body: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_fuel)
            .setColor(0xFFF59E0B.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        NotificationManagerCompat.from(context).notify(1001, notification)
    }
}

class RefuelReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(RefuelReminderScheduler.EXTRA_TITLE)
            ?: "Refuel Reminder"
        val body = intent.getStringExtra(RefuelReminderScheduler.EXTRA_BODY)
            ?: "Aaj gadi mein petrol bharwane ka din hai!"
        RefuelReminderScheduler.showNotificationNow(context, title, body)
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val repo = FuelRepository(context)
        if (!repo.isRemindersEnabled()) return
        val vehicles = repo.loadVehicles()
        val activeId = repo.loadActiveVehicleId()
        val vehicle = vehicles.firstOrNull { it.id == activeId } ?: vehicles.firstOrNull() ?: return
        val entries = repo.loadEntries()
        val trips = repo.loadTrips()
        val services = repo.loadServiceLogs()
        val manualOdo = repo.loadManualOdometer(vehicle.id)
        val analytics = FuelCalculator.analyze(vehicle, entries, manualOdo, trips = trips, serviceLogs = services)
        RefuelReminderScheduler.scheduleForAnalytics(
            context = context,
            analytics = analytics,
            enabled = true,
            hinglish = repo.isHinglish()
        )
        if (repo.isAutoTrackingEnabled()) {
            runCatching {
                com.fuelpulse.app.tracking.AutoRideTrackerService.start(context, manualStart = false)
            }
        }
    }
}
