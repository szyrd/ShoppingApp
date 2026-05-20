package com.example.shoppingapp.ui

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.shoppingapp.OrderHistoryActivity
import com.example.shoppingapp.R
import com.example.shoppingapp.data.UserRepository
import com.google.android.material.button.MaterialButton

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.title_profile)
        }

        val username = UserRepository.currentUsername
        val user     = UserRepository.findUser(username)
        val email    = user?.email ?: ""

        // Avatar initial
        val initial = username.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        findViewById<TextView>(R.id.tvAvatarInitial).text         = initial
        findViewById<TextView>(R.id.tvProfileUsername).text       = username
        findViewById<TextView>(R.id.tvProfileEmail).text          = email
        findViewById<TextView>(R.id.tvProfileUsernameValue).text  = username
        findViewById<TextView>(R.id.tvProfileEmailValue).text     = email.ifEmpty { "—" }

        findViewById<MaterialButton>(R.id.btnOrderHistory).setOnClickListener {
            startActivity(Intent(this, OrderHistoryActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnSignOut).setOnClickListener {
            signOut()
        }
    }

    private fun signOut() {
        UserRepository.currentUsername = ""
        UserRepository.currentUserId   = 0
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { onBackPressedDispatcher.onBackPressed(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
