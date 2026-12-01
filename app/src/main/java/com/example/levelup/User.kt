package com.example.levelup

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val xp: Int = 0,
    val level: Int = 1
)
