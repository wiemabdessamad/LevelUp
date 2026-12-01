package com.example.levelup

data class Mission(
    val id: Int,
    val userId: Int,
    val title: String,
    val description: String,
    val difficulty: String,
    val xpReward: Int,
    val completed: Boolean
)
