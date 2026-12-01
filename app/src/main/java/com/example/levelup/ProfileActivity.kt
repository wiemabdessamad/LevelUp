package com.example.levelup

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class
ProfileActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private var userId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        dbHelper = DBHelper(this)

        val session = getSharedPreferences(
            "LevelUpSession", MODE_PRIVATE
        )

        userId = session.getInt("user_id", -1)

        if (userId == -1) {
            finish()
            return
        }

        val etName = findViewById<EditText>(R.id.etProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val tvAvatar = findViewById<TextView>(R.id.tvProfileAvatar)

        val user = dbHelper.getUserById(userId)

        if (user != null) {
            etName.setText(user.name)
            tvEmail.text = user.email
            updateAvatar(tvAvatar, user.name)
        }

        findViewById<TextView>(R.id.btnBackProfile)
            .setOnClickListener { finish() }

        findViewById<Button>(R.id.btnSaveProfile)
            .setOnClickListener {

                val newName = etName.text.toString().trim()

                if (newName.isEmpty()) {
                    etName.error = "Enter your name"
                } else {

                    val success =
                        dbHelper.updateUserName(userId, newName)

                    if (success) {
                        session.edit()
                            .putString("user_name", newName)
                            .apply()

                        updateAvatar(tvAvatar, newName)
                        hideKeyboard(etName)

                        Toast.makeText(
                            this,
                            "Profile updated successfully!",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this,
                            "Could not update profile. Please try again.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

        findViewById<Button>(R.id.btnProfileLogout)
            .setOnClickListener {
                logout()
            }
    }

    // Affiche la première lettre du nom dans le cercle de l'avatar
    private fun updateAvatar(avatar: TextView, name: String) {
        val letter = name.trim().take(1).uppercase()
        avatar.text = if (letter.isEmpty()) "👤" else letter
    }

    private fun hideKeyboard(field: EditText) {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(field.windowToken, 0)
        field.clearFocus()
    }

    private fun logout() {

        getSharedPreferences(
            "LevelUpSession", MODE_PRIVATE
        ).edit().clear().apply()

        val intent = Intent(this, MainActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}