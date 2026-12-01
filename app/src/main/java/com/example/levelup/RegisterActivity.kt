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

class RegisterActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        dbHelper = DBHelper(this)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        // "Login" en violet et gras
        val fullText = "Already have an account?  Login"
        val start = fullText.indexOf("Login")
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
        tvLogin.text = spannable

        btnRegister.setOnClickListener { attemptRegister() }

        // Touche "OK" du clavier = créer le compte
        etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister()
                true
            } else {
                false
            }
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun attemptRegister() {

        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        when {
            name.isEmpty() -> {
                etName.error = "Enter your name"
            }

            email.isEmpty() -> {
                etEmail.error = "Enter your email"
            }

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                etEmail.error = "Invalid email address"
            }

            password.length < 6 -> {
                etPassword.error =
                    "Password must contain at least 6 characters"
            }

            password != confirmPassword -> {
                etConfirmPassword.error = "Passwords do not match"
            }

            else -> {

                val success = dbHelper.registerUser(
                    name,
                    email,
                    password
                )

                if (success) {

                    Toast.makeText(
                        this,
                        "Account created successfully!",
                        Toast.LENGTH_LONG
                    ).show()

                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("registered_email", email)
                    // Évite d'avoir deux écrans Login empilés
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                    finish()

                } else {

                    Toast.makeText(
                        this,
                        "This email is already registered.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}