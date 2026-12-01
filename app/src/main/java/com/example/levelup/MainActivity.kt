package com.example.levelup

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Connexion automatique : si une session existe, on va direct au Dashboard
        val session = getSharedPreferences(
            "LevelUpSession", MODE_PRIVATE
        )

        if (session.getInt("user_id", -1) != -1) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        dbHelper = DBHelper(this)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)

        // "Sign up" en violet et gras
        val fullText = "Don't have an account?  Sign up"
        val start = fullText.indexOf("Sign up")
        val spannable = SpannableString(fullText)
        spannable.setSpan(
            ForegroundColorSpan(getColor(R.color.level_purple)),
            start, fullText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            start, fullText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        tvRegister.text = spannable

        val registeredEmail =
            intent.getStringExtra("registered_email")

        if (registeredEmail != null) {
            etEmail.setText(registeredEmail)
        }

        btnLogin.setOnClickListener { attemptLogin() }

        // Touche "OK" du clavier = lancer la connexion
        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        tvRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }
    }

    private fun attemptLogin() {

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        when {

            email.isEmpty() -> {
                etEmail.error = "Enter your email"
            }

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                etEmail.error = "Enter a valid email address"
            }

            password.isEmpty() -> {
                etPassword.error = "Enter your password"
            }

            else -> {

                val user = dbHelper.loginUser(email, password)

                if (user != null) {

                    getSharedPreferences("LevelUpSession", MODE_PRIVATE)
                        .edit()
                        .putInt("user_id", user.id)
                        .putString("user_name", user.name)
                        .putString("user_email", user.email)
                        .apply()

                    startActivity(
                        Intent(this, DashboardActivity::class.java)
                    )
                    finish()

                } else {

                    Toast.makeText(
                        this,
                        "Incorrect email or password.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // dbHelper n'existe pas si on a fait la connexion automatique
        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
    }
}