package com.example.levelup

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MissionsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var layoutMissions: LinearLayout
    private lateinit var tvMissionCount: TextView
    private lateinit var tvEmpty: TextView

    private var userId: Int = -1

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // Boîtes de dialogue sombres, quel que soit le thème du téléphone
    private fun newDialogBuilder(): AlertDialog.Builder {
        return AlertDialog.Builder(
            this,
            android.R.style.Theme_DeviceDefault_Dialog_Alert
        )
    }

    // Applique la palette LevelUp au dialogue (fond carte + boutons)
    private fun styleDialog(dialog: AlertDialog) {
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_mission)

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            ?.setTextColor(getColor(R.color.level_purple))

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            ?.setTextColor(getColor(R.color.level_grey))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_missions)

        dbHelper = DBHelper(this)

        userId = getSharedPreferences(
            "LevelUpSession",
            MODE_PRIVATE
        ).getInt("user_id", -1)

        if (userId == -1) {
            finish()
            return
        }

        layoutMissions = findViewById(R.id.layoutMissions)
        tvMissionCount = findViewById(R.id.tvMissionCount)
        tvEmpty = findViewById(R.id.tvEmpty)

        findViewById<TextView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnAddMission).setOnClickListener {
            showMissionDialog(null)
        }

        loadMissions()
    }

    private fun showMissionDialog(mission: Mission?) {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(8))
        }

        val etTitle = EditText(this).apply {
            hint = "Mission title"
            setSingleLine(true)
            setText(mission?.title ?: "")
            setTextColor(getColor(R.color.level_white))
            setHintTextColor(getColor(R.color.level_grey))
            backgroundTintList =
                ColorStateList.valueOf(getColor(R.color.level_purple))
        }

        val etDescription = EditText(this).apply {
            hint = "Description (optional)"
            minLines = 2
            maxLines = 4
            setText(mission?.description ?: "")
            setTextColor(getColor(R.color.level_white))
            setHintTextColor(getColor(R.color.level_grey))
            backgroundTintList =
                ColorStateList.valueOf(getColor(R.color.level_purple))
        }

        val difficultyLabel = TextView(this).apply {
            text = "Choose difficulty"
            textSize = 14f
            setTextColor(getColor(R.color.level_white))
            setPadding(0, dp(12), 0, dp(6))
        }

        val spinner = Spinner(this)

        val difficulties = arrayOf("Easy", "Medium", "Hard")

        // Adaptateur avec les couleurs de la palette
        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            difficulties
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(getColor(R.color.level_white))
                return view
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.setTextColor(getColor(R.color.level_white))
                view.setBackgroundColor(getColor(R.color.level_card))
                return view
            }
        }

        spinner.adapter = adapter

        val selectedIndex = difficulties.indexOf(mission?.difficulty)
        if (selectedIndex >= 0) {
            spinner.setSelection(selectedIndex)
        }

        container.addView(etTitle)
        container.addView(etDescription)
        container.addView(difficultyLabel)
        container.addView(spinner)

        val dialog = newDialogBuilder()
            .setTitle(
                if (mission == null) "Create Mission"
                else "Edit Mission"
            )
            .setView(container)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val title = etTitle.text.toString().trim()
                    val description =
                        etDescription.text.toString().trim()
                    val difficulty =
                        spinner.selectedItem.toString()

                    if (title.isEmpty()) {
                        etTitle.error = "Please enter a mission title"
                        etTitle.requestFocus()
                        return@setOnClickListener
                    }

                    val xp = when (difficulty) {
                        "Easy" -> 10
                        "Medium" -> 20
                        else -> 30
                    }

                    if (mission == null) {

                        dbHelper.addMission(
                            userId,
                            title,
                            description,
                            difficulty,
                            xp
                        )

                        Toast.makeText(
                            this,
                            "Mission created!",
                            Toast.LENGTH_SHORT
                        ).show()

                    } else {

                        dbHelper.updateMission(
                            mission.id,
                            title,
                            description,
                            difficulty,
                            xp
                        )

                        Toast.makeText(
                            this,
                            "Mission updated!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    dialog.dismiss()
                    loadMissions()
                }
        }

        dialog.show()
        styleDialog(dialog)
    }

    private fun createActionButton(
        label: String,
        color: Int,
        onClick: () -> Unit
    ): Button {

        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(getColor(R.color.level_white))
            backgroundTintList = ColorStateList.valueOf(getColor(color))

            // Évite que les 3 boutons débordent sur un petit écran
            minWidth = 0
            minimumWidth = 0

            setPadding(dp(8), 0, dp(8), 0)

            setOnClickListener {
                onClick()
            }
        }
    }

    private fun loadMissions() {

        layoutMissions.removeAllViews()

        val missions = dbHelper.getMissions(userId)

        tvMissionCount.text = missions.size.toString()

        tvEmpty.visibility = if (missions.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }

        for (mission in missions) {

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(18), dp(18), dp(18))
                setBackgroundResource(R.drawable.bg_mission)

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                params.bottomMargin = dp(14)
                layoutParams = params
            }

            val title = TextView(this).apply {
                text = mission.title
                textSize = 18f
                setTextColor(getColor(R.color.level_white))
                setTypeface(null, Typeface.BOLD)
            }

            val description = TextView(this).apply {
                text = mission.description.ifBlank {
                    "No description provided"
                }
                textSize = 13f
                setTextColor(getColor(R.color.level_grey))
                setPadding(0, dp(8), 0, dp(8))
            }

            val details = TextView(this).apply {
                text = "${mission.difficulty}  •  ${mission.xpReward} XP"
                textSize = 13f
                setTextColor(getColor(R.color.level_gold))
            }

            val status = TextView(this).apply {
                text = if (mission.completed) {
                    "✓  Completed"
                } else {
                    "○  In progress"
                }

                textSize = 13f

                setTextColor(
                    getColor(
                        if (mission.completed) {
                            R.color.level_success
                        } else {
                            R.color.level_purple
                        }
                    )
                )

                setPadding(0, dp(12), 0, dp(10))
            }

            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }

            if (!mission.completed) {

                val editButton = createActionButton(
                    "Edit",
                    R.color.level_purple
                ) {
                    showMissionDialog(mission)
                }

                val completeButton = createActionButton(
                    "Complete",
                    R.color.level_burgundy
                ) {
                    val success = dbHelper.completeMission(
                        mission.id,
                        userId
                    )

                    if (success) {

                        dbHelper.initializeAchievements(userId)
                        dbHelper.updateAchievements(userId)

                        Toast.makeText(
                            this@MissionsActivity,
                            "+${mission.xpReward} XP earned!",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadMissions()

                    } else {

                        Toast.makeText(
                            this@MissionsActivity,
                            "Unable to complete this mission.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val editParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(46)
                )
                editParams.marginEnd = dp(8)

                actions.addView(editButton, editParams)

                actions.addView(
                    completeButton,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(46)
                    )
                )
            }

            val deleteButton = createActionButton(
                "Delete",
                R.color.level_card
            ) {
                val deleteDialog = newDialogBuilder()
                    .setTitle("Delete Mission")
                    .setMessage(
                        "Are you sure you want to delete this mission?"
                    )
                    .setPositiveButton("Delete") { _, _ ->

                        dbHelper.deleteMission(mission.id)
                        loadMissions()

                        Toast.makeText(
                            this@MissionsActivity,
                            "Mission deleted.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .setNegativeButton("Cancel", null)
                    .create()

                deleteDialog.show()
                styleDialog(deleteDialog)
            }

            val deleteParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(46)
            )

            if (actions.childCount > 0) {
                deleteParams.marginStart = dp(8)
            }

            actions.addView(deleteButton, deleteParams)

            card.addView(title)
            card.addView(description)
            card.addView(details)
            card.addView(status)
            card.addView(actions)

            layoutMissions.addView(card)
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }
}