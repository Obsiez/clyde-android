package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra(NotificationHelper.EXTRA_HOUR, 21)
        val minute = intent.getIntExtra(NotificationHelper.EXTRA_MINUTE, 0)
        NotificationHelper.showNotification(
            context = context,
            title = "Daily Ledger Check-in",
            body = "Take a moment to review today's dues, payments, and upcoming reminders in CLYDE."
        )
        NotificationHelper.scheduleDailyReminder(context, hour, minute)
    }
}
