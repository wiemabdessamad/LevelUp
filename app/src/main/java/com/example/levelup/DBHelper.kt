package com.example.levelup

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DBHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "levelup.db"
        private const val DATABASE_VERSION = 2
        private const val ITERATIONS = 120000
        private const val KEY_LENGTH = 256
    }

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                xp INTEGER DEFAULT 0,
                level INTEGER DEFAULT 1
            )
        """)

        db.execSQL("""
            CREATE TABLE missions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                difficulty TEXT,
                xp_reward INTEGER DEFAULT 10,
                completed INTEGER DEFAULT 0,
                FOREIGN KEY(user_id) REFERENCES users(id)
            )
        """)

        db.execSQL("""
            CREATE TABLE achievements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                unlocked INTEGER DEFAULT 0,
                FOREIGN KEY(user_id) REFERENCES users(id)
            )
        """)

        db.execSQL("""
            CREATE TABLE user_streaks (
                user_id INTEGER PRIMARY KEY,
                current_streak INTEGER DEFAULT 0,
                last_completed_date TEXT,
                FOREIGN KEY(user_id) REFERENCES users(id)
            )
        """)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            db.execSQL("""
                CREATE TABLE user_streaks (
                    user_id INTEGER PRIMARY KEY,
                    current_streak INTEGER DEFAULT 0,
                    last_completed_date TEXT,
                    FOREIGN KEY(user_id) REFERENCES users(id)
                )
            """)
        }
    }

    private fun hashPassword(password: String): String {

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        val hash = SecretKeyFactory
            .getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(spec)
            .encoded

        spec.clearPassword()

        return Base64.encodeToString(salt, Base64.NO_WRAP) +
                ":" +
                Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun verifyPassword(
        password: String,
        storedHash: String
    ): Boolean {

        return try {
            val parts = storedHash.split(":")
            if (parts.size != 2) return false

            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)

            val spec = PBEKeySpec(
                password.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
            )

            val actualHash = SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA1")
                .generateSecret(spec)
                .encoded

            spec.clearPassword()

            MessageDigest.isEqual(expectedHash, actualHash)

        } catch (e: Exception) {
            false
        }
    }

    fun registerUser(
        name: String,
        email: String,
        password: String
    ): Boolean {

        val db = writableDatabase

        val values = ContentValues().apply {
            put("name", name)
            put("email", email.lowercase())
            put("password_hash", hashPassword(password))
            put("xp", 0)
            put("level", 1)
        }

        return try {
            db.insertOrThrow("users", null, values)
            true
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            false
        }
    }

    fun loginUser(
        email: String,
        password: String
    ): User? {

        val db = readableDatabase

        val cursor = db.query(
            "users",
            arrayOf("id", "name", "email", "password_hash", "xp", "level"),
            "email = ?",
            arrayOf(email.lowercase()),
            null,
            null,
            null
        )

        cursor.use {
            if (!it.moveToFirst()) return null

            val storedHash = it.getString(3)

            if (!verifyPassword(password, storedHash)) {
                return null
            }

            return User(
                id = it.getInt(0),
                name = it.getString(1),
                email = it.getString(2),
                xp = it.getInt(4),
                level = it.getInt(5)
            )
        }
    }

    fun getUserById(userId: Int): User? {

        val db = readableDatabase

        val cursor = db.query(
            "users",
            arrayOf("id", "name", "email", "xp", "level"),
            "id = ?",
            arrayOf(userId.toString()),
            null,
            null,
            null
        )

        cursor.use {
            if (!it.moveToFirst()) return null

            return User(
                id = it.getInt(0),
                name = it.getString(1),
                email = it.getString(2),
                xp = it.getInt(3),
                level = it.getInt(4)
            )
        }
    }

    fun addMission(
        userId: Int,
        title: String,
        description: String,
        difficulty: String,
        xpReward: Int
    ): Boolean {

        val values = ContentValues().apply {
            put("user_id", userId)
            put("title", title)
            put("description", description)
            put("difficulty", difficulty)
            put("xp_reward", xpReward)
            put("completed", 0)
        }

        val result = writableDatabase.insert("missions", null, values)
        return result != -1L
    }

    fun getMissions(userId: Int): ArrayList<Mission> {

        val missions = ArrayList<Mission>()

        val cursor = readableDatabase.query(
            "missions",
            null,
            "user_id = ?",
            arrayOf(userId.toString()),
            null,
            null,
            "id DESC"
        )

        cursor.use {
            while (it.moveToNext()) {
                missions.add(
                    Mission(
                        id = it.getInt(it.getColumnIndexOrThrow("id")),
                        userId = it.getInt(it.getColumnIndexOrThrow("user_id")),
                        title = it.getString(it.getColumnIndexOrThrow("title")),
                        description = it.getString(it.getColumnIndexOrThrow("description")) ?: "",
                        difficulty = it.getString(it.getColumnIndexOrThrow("difficulty")) ?: "Easy",
                        xpReward = it.getInt(it.getColumnIndexOrThrow("xp_reward")),
                        completed = it.getInt(it.getColumnIndexOrThrow("completed")) == 1
                    )
                )
            }
        }

        return missions
    }

    fun updateMission(
        missionId: Int,
        title: String,
        description: String,
        difficulty: String,
        xpReward: Int
    ): Boolean {

        val values = ContentValues().apply {
            put("title", title)
            put("description", description)
            put("difficulty", difficulty)
            put("xp_reward", xpReward)
        }

        return writableDatabase.update(
            "missions",
            values,
            "id = ? AND completed = 0",
            arrayOf(missionId.toString())
        ) > 0
    }

    fun deleteMission(missionId: Int): Boolean {

        return writableDatabase.delete(
            "missions",
            "id = ?",
            arrayOf(missionId.toString())
        ) > 0
    }

    fun completeMission(missionId: Int, userId: Int): Boolean {

        val db = writableDatabase

        db.beginTransaction()

        try {
            val cursor = db.query(
                "missions",
                arrayOf("xp_reward", "completed"),
                "id = ? AND user_id = ?",
                arrayOf(missionId.toString(), userId.toString()),
                null,
                null,
                null
            )

            val xpReward: Int

            cursor.use {
                if (!it.moveToFirst()) return false
                if (it.getInt(1) == 1) return false
                xpReward = it.getInt(0)
            }

            val missionValues = ContentValues().apply {
                put("completed", 1)
            }

            val updated = db.update(
                "missions",
                missionValues,
                "id = ? AND user_id = ? AND completed = 0",
                arrayOf(missionId.toString(), userId.toString())
            )

            if (updated == 0) return false

            db.execSQL(
                """
                UPDATE users
                SET xp = xp + ?,
                    level = ((xp + ?) / 100) + 1
                WHERE id = ?
                """.trimIndent(),
                arrayOf(xpReward, xpReward, userId)
            )

            // Mise à jour du Streak
            updateStreak(db, userId)

            db.setTransactionSuccessful()
            return true

        } finally {
            db.endTransaction()
        }
    }

    fun initializeAchievements(userId: Int) {

        val db = writableDatabase

        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM achievements WHERE user_id = ?",
            arrayOf(userId.toString())
        )

        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }

        if (count == 0) {
            val defaults = listOf(
                Triple("First Step", "Complete your first mission", 0),
                Triple("Getting Serious", "Complete 5 missions", 0),
                Triple("Mission Master", "Complete 10 missions", 0),
                Triple("XP Hunter", "Earn 100 XP", 0),
                Triple("Level Up!", "Reach level 2", 0)
            )

            for (item in defaults) {
                val values = ContentValues().apply {
                    put("user_id", userId)
                    put("title", item.first)
                    put("description", item.second)
                    put("unlocked", item.third)
                }
                db.insert("achievements", null, values)
            }
        }
    }

    fun updateAchievements(userId: Int) {

        val db = writableDatabase

        val completedCursor = db.rawQuery(
            "SELECT COUNT(*) FROM missions WHERE user_id = ? AND completed = 1",
            arrayOf(userId.toString())
        )

        var completed = 0
        completedCursor.use {
            if (it.moveToFirst()) completed = it.getInt(0)
        }

        val userCursor = db.rawQuery(
            "SELECT xp, level FROM users WHERE id = ?",
            arrayOf(userId.toString())
        )

        var xp = 0
        var level = 1

        userCursor.use {
            if (it.moveToFirst()) {
                xp = it.getInt(0)
                level = it.getInt(1)
            }
        }

        val unlocks = mapOf(
            "First Step" to (completed >= 1),
            "Getting Serious" to (completed >= 5),
            "Mission Master" to (completed >= 10),
            "XP Hunter" to (xp >= 100),
            "Level Up!" to (level >= 2)
        )

        for ((title, unlocked) in unlocks) {
            if (unlocked) {
                val values = ContentValues().apply {
                    put("unlocked", 1)
                }

                db.update(
                    "achievements",
                    values,
                    "user_id = ? AND title = ?",
                    arrayOf(userId.toString(), title)
                )
            }
        }
    }

    fun getAchievements(userId: Int): ArrayList<Achievement> {

        val achievements = ArrayList<Achievement>()

        val cursor = readableDatabase.query(
            "achievements",
            arrayOf("id", "title", "description", "unlocked"),
            "user_id = ?",
            arrayOf(userId.toString()),
            null,
            null,
            "id ASC"
        )

        cursor.use {
            while (it.moveToNext()) {
                achievements.add(
                    Achievement(
                        id = it.getInt(0),
                        title = it.getString(1),
                        description = it.getString(2) ?: "",
                        unlocked = it.getInt(3) == 1
                    )
                )
            }
        }

        return achievements
    }

    fun getMissionStatistics(userId: Int): IntArray {

        val cursor = readableDatabase.rawQuery(
            """
            SELECT
                COUNT(*),
                SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END)
            FROM missions
            WHERE user_id = ?
            """.trimIndent(),
            arrayOf(userId.toString())
        )

        cursor.use {
            if (it.moveToFirst()) {
                return intArrayOf(
                    it.getInt(0),
                    it.getInt(1)
                )
            }
        }

        return intArrayOf(0, 0)
    }

    fun updateUserName(userId: Int, newName: String): Boolean {

        val values = ContentValues().apply {
            put("name", newName)
        }

        return writableDatabase.update(
            "users",
            values,
            "id = ?",
            arrayOf(userId.toString())
        ) > 0
    }

    private fun updateStreak(db: SQLiteDatabase, userId: Int) {

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = dateFormat.format(Date())

        val yesterdayCalendar = Calendar.getInstance()
        yesterdayCalendar.add(Calendar.DAY_OF_YEAR, -1)

        val yesterday = dateFormat.format(yesterdayCalendar.time)

        val cursor = db.query(
            "user_streaks",
            arrayOf("current_streak", "last_completed_date"),
            "user_id = ?",
            arrayOf(userId.toString()),
            null,
            null,
            null
        )

        var currentStreak = 0
        var lastDate: String? = null

        cursor.use {
            if (it.moveToFirst()) {
                currentStreak = it.getInt(0)
                lastDate = it.getString(1)
            }
        }

        // Plusieurs missions le même jour ne comptent qu'une fois
        if (lastDate == today) {
            return
        }

        // Si la dernière mission date d'hier, on continue la série
        currentStreak = if (lastDate == yesterday) {
            currentStreak + 1
        } else {
            1
        }

        val values = ContentValues().apply {
            put("user_id", userId)
            put("current_streak", currentStreak)
            put("last_completed_date", today)
        }

        db.insertWithOnConflict(
            "user_streaks",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getCurrentStreak(userId: Int): Int {

        val cursor = readableDatabase.query(
            "user_streaks",
            arrayOf("current_streak", "last_completed_date"),
            "user_id = ?",
            arrayOf(userId.toString()),
            null,
            null,
            null
        )

        cursor.use {
            if (it.moveToFirst()) {
                val streak = it.getInt(0)
                val lastDate = it.getString(1)

                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val today = dateFormat.format(Date())

                val yesterdayCalendar = Calendar.getInstance()
                yesterdayCalendar.add(Calendar.DAY_OF_YEAR, -1)
                val yesterday = dateFormat.format(yesterdayCalendar.time)

                // La série est active seulement si la dernière mission
                // date d'aujourd'hui ou d'hier, sinon elle est cassée
                return if (lastDate == today || lastDate == yesterday) {
                    streak
                } else {
                    0
                }
            }
        }

        return 0
    }
}