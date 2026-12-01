package com.example.levelup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {

        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {

            val enabled = context.getSharedPreferences(
                "LevelUpReminders",
                Context.MODE_PRIVATE
            ).getBoolean("enabled", false)

            // Après un redémarrage, on remet l'alarme si le rappel était activé
            if (enabled) {
                NotificationHelper.scheduleDailyReminder(context)
            }
        }
    }
}