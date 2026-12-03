package com.example.belltime

data class Lesson(
    val day: Int,
    val subject: String,
    val start: String,
    val end: String,
    val room: String = ""
)
