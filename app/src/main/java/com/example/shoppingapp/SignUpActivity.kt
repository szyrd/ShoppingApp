package com.example.shoppingapp.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.shoppingapp.R
import com.example.shoppingapp.data.User
import com.example.shoppingapp.data.UserRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class SignUpActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        supportActionBar?.hide()

        // Load existing users so duplicate checks work
        UserRepository.loadUsersFromJson(this)

        val etUsername = findViewById<TextInputEditText>(R.id.etNewUsername)
        val etEmail    = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etNewPassword)
        val btnCreate  = findViewById<MaterialButton>(R.id.btnCreateAccount)
        val btnBack    = findViewById<MaterialButton>(R.id.btnBackToLogin)
        val btnLogin   = findViewById<MaterialButton>(R.id.btnGoToLogin)

        btnCreate.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val email    = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                username.isEmpty() || email.isEmpty() || password.isEmpty() ->
                    Toast.makeText(this, getString(R.string.error_fill_all_fields), Toast.LENGTH_SHORT).show()
                password.length < 4 ->
                    Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show()
                UserRepository.userExists(username, email) ->
                    Toast.makeText(this, getString(R.string.error_username_exists), Toast.LENGTH_SHORT).show()
                else -> {
                    val newId   = (UserRepository.findUser(username)?.userId ?: 0) + (System.currentTimeMillis() % 10000).toInt()
                    val newUser = User(
                        userId       = newId,
                        username     = username,
                        email        = email,
                        passwordHash = password.reversed()
                    )
                    UserRepository.addUser(newUser)
                    Toast.makeText(this, getString(R.string.success_account_created), Toast.LENGTH_LONG).show()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
            }
        }

        btnBack.setOnClickListener { finish() }
        btnLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
