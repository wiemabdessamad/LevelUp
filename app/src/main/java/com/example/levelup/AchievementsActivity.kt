package com.example.levelup

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class AchievementsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private var userId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_achievements)

        dbHelper = DBHelper(this)

        userId = getSharedPreferences(
            "LevelUpSession", MODE_PRIVATE
        ).getInt("user_id", -1)

        if (userId == -1) {
            finish()
            return
        }

        dbHelper.initializeAchievements(userId)
        dbHelper.updateAchievements(userId)

        findViewById<TextView>(R.id.btnBackAchievements)
            .setOnClickListener { finish() }

        loadAchievements()
    }

    // Convertit des dp en pixels (rendu identique sur tous les écrans)
    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun loadAchievements() {

        val container =
            findViewById<LinearLayout>(R.id.layoutAchievements)

        container.removeAllViews()

        val achievements = dbHelper.getAchievements(userId)
        val unlockedCount = achievements.count { it.unlocked }

        findViewById<TextView>(R.id.tvAchievementProgress).text =
            "$unlockedCount / ${achievements.size} achievements unlocked"

        val progressBar = findViewById<ProgressBar>(R.id.progressAchievements)
        progressBar.max = if (achievements.isEmpty()) 1 else achievements.size
        progressBar.progress = unlockedCount

        for (achievement in achievements) {

            val unlocked = achievement.unlocked

            // Carte horizontale : icône à gauche, textes à droite
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(18), dp(16), dp(18), dp(16))
                background = ContextCompat.getDrawable(
                    this@AchievementsActivity,
                    if (unlocked) R.drawable.bg_achievement_unlocked
                    else R.drawable.bg_achievement_locked
                )
                alpha = if (unlocked) 1f else 0.7f

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = dp(12)
                layoutParams = params
            }

            val icon = TextView(this).apply {
                text = if (unlocked) "🏆" else "🔒"
                textSize = 30f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    dp(52),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val textColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { marginStart = dp(12) }
            }

            val title = TextView(this).apply {
                text = achievement.title
                textSize = 17f
                setTextColor(getColor(R.color.level_white))
                setTypeface(null, Typeface.BOLD)
            }

            val description = TextView(this).apply {
                text = achievement.description
                textSize = 13f
                setTextColor(getColor(R.color.level_grey))
                setPadding(0, dp(4), 0, 0)
            }

            val status = TextView(this).apply {
                text = if (unlocked) "✓ UNLOCKED" else "LOCKED"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(8), 0, 0)
                setTextColor(
                    getColor(
                        if (unlocked) R.color.level_success
                        else R.color.level_grey
                    )
                )
            }

            textColumn.addView(title)
            textColumn.addView(description)
            textColumn.addView(status)

            card.addView(icon)
            card.addView(textColumn)

            container.addView(card)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}