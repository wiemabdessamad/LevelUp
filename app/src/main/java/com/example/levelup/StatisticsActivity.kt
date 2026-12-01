package com.example.levelup

import android.os.Bundle
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class StatisticsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)

        dbHelper = DBHelper(this)

        val userId = getSharedPreferences(
            "LevelUpSession", MODE_PRIVATE
        ).getInt("user_id", -1)

        if (userId == -1) {
            finish()
            return
        }

        findViewById<TextView>(R.id.btnBackStatistics)
            .setOnClickListener { finish() }

        val user = dbHelper.getUserById(userId)
        val stats = dbHelper.getMissionStatistics(userId)

        if (user != null) {

            val total = stats[0]
            val completed = stats[1]

            val rate = if (total > 0) {
                (completed * 100) / total
            } else {
                0
            }

            findViewById<TextView>(R.id.tvStatsXP).text =
                "${user.xp} XP"

            findViewById<TextView>(R.id.tvStatsLevel).text =
                "Level ${user.level}"

            findViewById<TextView>(R.id.tvStatsTotal).text =
                total.toString()

            findViewById<TextView>(R.id.tvStatsCompleted).text =
                completed.toString()

            findViewById<TextView>(R.id.tvStatsRate).text =
                "$rate%"

            findViewById<ProgressBar>(R.id.progressStats)
                .progress = rate
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}