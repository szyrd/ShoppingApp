package com.example.shoppingapp.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object UserRepository {

    private val users = mutableListOf<User>()
    private var loaded = false

    /** Currently signed-in username, set by LoginActivity. */
    var currentUsername: String = ""
    var currentUserId: Int = 1

    fun loadUsersFromJson(context: Context) {
        if (loaded) return
        val json = context.assets.open("users.json").bufferedReader().use { it.readText() }
        val loadedUsers = Json.decodeFromString<List<User>>(json)
        users.addAll(loadedUsers)
        // Hardcoded demo accounts: password = username (reversed hash = username.reversed())
        users.add(User(userId = 9901, username = "demo",  email = "demo@shopease.com",  passwordHash = "omed"))
        users.add(User(userId = 9902, username = "admin", email = "admin@shopease.com", passwordHash = "nimda"))
        loaded = true
    }

    /**
     * Validates login. For accounts created via sign-up (or demo/admin), the hash
     * is password.reversed(). Seed users from users.json carry bcrypt hashes and
     * cannot authenticate with this scheme — only demo/admin and newly signed-up
     * users can log in.
     */
    fun validateUser(username: String, password: String): Boolean {
        val hash = password.reversed()
        return users.any { it.username == username && it.passwordHash == hash }
    }

    fun addUser(user: User) {
        users.add(user)
    }

    fun userExists(username: String, email: String): Boolean {
        return users.any { it.username == username || it.email == email }
    }

    fun findUser(username: String): User? = users.find { it.username == username }
}
