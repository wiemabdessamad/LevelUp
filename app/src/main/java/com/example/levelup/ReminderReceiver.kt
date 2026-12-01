package com.example.levelup

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {

        // Vérifier l'autorisation des notifications
        if (
            Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val session = context.getSharedPreferences(
            "LevelUpSession",
            Context.MODE_PRIVATE
        )

        // Aucun utilisateur connecté : pas de notification
        if (session.getInt("user_id", -1) == -1) {
            return
        }

        // Récupérer le nom de l'utilisateur connecté
        val userName = session.getString(
            "user_name",
            "Champion"
        ) ?: "Champion"

        NotificationHelper.createNotificationChannel(context)

        // Au clic sur la notification, on ouvre le Dashboard
        val openIntent = Intent(context, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Préparer la notification
        val notification = NotificationCompat.Builder(
            context,
            NotificationHelper.CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🔥 Time to Level Up, $userName!")
            .setContentText(
                "Your missions are waiting! Complete a mission and keep your streak alive!"
            )
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Hey $userName! Don't stop now. Complete your daily missions, earn XP and keep your streak alive! 💪"
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        // Afficher la notification
        NotificationManagerCompat.from(context).notify(
            1001,
            notification
        )
    }
}