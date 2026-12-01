
package com.example.levelup

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper

    // Permission notifications
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                enableDailyReminder()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission denied.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // Activer le rappel quotidien
    private fun enableDailyReminder() {

        NotificationHelper.scheduleDailyReminder(this)

        getSharedPreferences(
            "LevelUpReminders",
            MODE_PRIVATE
        ).edit()
            .putBoolean("enabled", true)
            .apply()

        updateReminderButton()

        Toast.makeText(
            this,
            "Daily reminder enabled for 20:00!",
            Toast.LENGTH_LONG
        ).show()
    }

    // Désactiver le rappel
    private fun disableDailyReminder() {

        NotificationHelper.cancelDailyReminder(this)

        getSharedPreferences(
            "LevelUpReminders",
            MODE_PRIVATE
        ).edit()
            .putBoolean("enabled", false)
            .apply()

        updateReminderButton()

        Toast.makeText(
            this,
            "Daily reminder disabled.",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Actualiser le bouton rappel
    private fun updateReminderButton() {

        val preferences = getSharedPreferences(
            "LevelUpReminders",
            MODE_PRIVATE
        )

        val enabled = preferences.getBoolean("enabled", false)

        val btnReminder = findViewById<Button>(R.id.btnReminder)

        btnReminder.text = if (enabled) {
            "🔔 Disable Daily Reminder"
        } else {
            "🔔 Enable Daily Reminder"
        }
    }

    // Actualiser les informations utilisateur
    private fun refreshDashboard() {

        val session = getSharedPreferences(
            "LevelUpSession",
            MODE_PRIVATE
        )

        val userId = session.getInt("user_id", -1)

        if (userId == -1) return

        val user = dbHelper.getUserById(userId) ?: return

        // Enregistrer le nom pour les notifications
        session.edit()
            .putString("user_name", user.name)
            .apply()

        // Informations utilisateur
        findViewById<TextView>(R.id.tvGreeting).text =
            "Hello, ${user.name}!"

        findViewById<TextView>(R.id.tvLevel).text =
            "LEVEL ${user.level}"

        // Progression XP
        val xpInLevel = user.xp % 100
        val remainingXP = 100 - xpInLevel

        findViewById<TextView>(R.id.tvXP).text =
            "$xpInLevel / 100 XP • $remainingXP XP to next level"

        findViewById<ProgressBar>(R.id.progressXP).progress =
            xpInLevel

        // Statistiques
        val missionStats = dbHelper.getMissionStatistics(user.id)

        findViewById<TextView>(R.id.tvMissions).text =
            missionStats[1].toString()

        findViewById<TextView>(R.id.tvStreak).text =
            dbHelper.getCurrentStreak(user.id).toString()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_dashboard)

        dbHelper = DBHelper(this)

        // Vérifier la session
        val session = getSharedPreferences(
            "LevelUpSession",
            MODE_PRIVATE
        )

        val userId = session.getInt("user_id", -1)

        if (userId == -1) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        val user = dbHelper.getUserById(userId)

        if (user == null) {
            session.edit().clear().apply()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        // Actualiser le Dashboard
        refreshDashboard()

        // Bouton Missions
        findViewById<Button>(R.id.btnMissions)
            .setOnClickListener {
                startActivity(
                    Intent(this, MissionsActivity::class.java)
                )
            }

        // Bouton Achievements
        findViewById<Button>(R.id.btnAchievements)
            .setOnClickListener {
                startActivity(
                    Intent(this, AchievementsActivity::class.java)
                )
            }

        // Bouton Statistics
        findViewById<Button>(R.id.btnStatistics)
            .setOnClickListener {
                startActivity(
                    Intent(this, StatisticsActivity::class.java)
                )
            }

        // Bouton Profile
        findViewById<Button>(R.id.btnProfile)
            .setOnClickListener {
                startActivity(
                    Intent(this, ProfileActivity::class.java)
                )
            }

        // Bouton Logout
        findViewById<Button>(R.id.btnLogout)
            .setOnClickListener {

                session.edit().clear().apply()

                val intent = Intent(
                    this,
                    MainActivity::class.java
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                finish()
            }

        // Bouton Daily Reminder
        updateReminderButton()

        findViewById<Button>(R.id.btnReminder)
            .setOnClickListener {

                val preferences = getSharedPreferences(
                    "LevelUpReminders",
                    MODE_PRIVATE
                )

                val enabled = preferences.getBoolean(
                    "enabled",
                    false
                )

                if (enabled) {

                    disableDailyReminder()

                } else {

                    if (
                        Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {

                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )

                    } else {

                        enableDailyReminder()
                    }
                }
            }
    }

    // Actualiser après retour d'un autre écran
    override fun onResume() {
        super.onResume()

        if (::dbHelper.isInitialized) {
            refreshDashboard()
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }
}
